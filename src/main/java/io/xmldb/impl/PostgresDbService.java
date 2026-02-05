package io.xmldb.impl;

import io.xmldb.api.DbService;
import io.xmldb.util.SqlQueryBuilder;
import java.sql.*;
import java.util.*;

public class PostgresDbService implements DbService, AutoCloseable {
    private final Connection conn;

    public PostgresDbService(String url, String user, String password) throws SQLException {
        this.conn = DriverManager.getConnection(url, user, password);
        this.conn.setAutoCommit(false);
    }

    @Override
    public boolean tableExists(String tableName) throws Exception {
        SqlQueryBuilder.validateIdentifier(tableName);
        try (var rs = conn.getMetaData().getTables(null, null, tableName, null)) {
            return rs.next();
        }
    }

    @Override
    public Map<String, String> getTableColumns(String tableName) throws Exception {
        SqlQueryBuilder.validateIdentifier(tableName);
        var cols = new LinkedHashMap<String, String>();
        try (var rs = conn.getMetaData().getColumns(null, null, tableName, null)) {
            while (rs.next()) {
                var name = rs.getString("COLUMN_NAME");
                var type = rs.getString("TYPE_NAME");
                cols.put(name, type);
            }
        }
        return cols;
    }

    @Override
    public void executeUpdate(String sql) throws Exception {
        Objects.requireNonNull(sql, "SQL cannot be null");
        try (var st = conn.createStatement()) {
            st.execute(sql);
        }
        conn.commit();
    }

    @Override
    public void upsert(String tableName, String idColumn, Map<String, String> row) throws Exception {
        Objects.requireNonNull(row, "Row cannot be null");
        SqlQueryBuilder.validateIdentifier(tableName);
        SqlQueryBuilder.validateIdentifier(idColumn);

        var idValue = row.get(idColumn);
        if (idValue == null || idValue.trim().isEmpty()) {
            return;
        }

        if (existsById(tableName, idColumn, idValue)) {
            updateRow(tableName, idColumn, idValue, row);
        } else {
            insertRow(tableName, row);
        }
    }

    @Override
    public void commit() throws Exception {
        conn.commit();
    }

    @Override
    public void close() throws SQLException {
        conn.close();
    }

    private boolean existsById(String table, String idCol, String idValue) throws Exception {
        var sql = SqlQueryBuilder.select("1")
                .from(table)
                .where(idCol, "=")
                .limit(1)
                .build();

        try (var ps = conn.prepareStatement(sql)) {
            ps.setString(1, idValue);
            try (var rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void updateRow(String table, String idCol, String idValue, Map<String, String> row) throws Exception {
        var updateColumns = row.keySet().stream()
                .filter(col -> !col.equals(idCol))
                .toList();

        if (updateColumns.isEmpty()) {
            return;
        }

        var builder = SqlQueryBuilder.update(table);
        updateColumns.forEach(builder::set);
        var sql = builder.where(idCol, "=").build();

        try (var ps = conn.prepareStatement(sql)) {
            int paramIndex = 1;
            for (var col : updateColumns) {
                ps.setString(paramIndex++, row.get(col));
            }
            ps.setString(paramIndex, idValue);
            ps.executeUpdate();
        }
    }

    private void insertRow(String table, Map<String, String> row) throws Exception {
        var columns = new ArrayList<>(row.keySet());
        if (columns.isEmpty()) {
            return;
        }

        var sql = SqlQueryBuilder.insert(table)
                .columns(columns)
                .build();

        try (var ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < columns.size(); i++) {
                ps.setString(i + 1, row.get(columns.get(i)));
            }
            ps.executeUpdate();
        }
    }
}
