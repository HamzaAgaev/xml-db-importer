package io.xmldb.util;

import java.util.*;
import java.util.stream.Collectors;

public class SqlQueryBuilder {
    private static final String IDENTIFIER_PATTERN = "^[a-zA-Z_][a-zA-Z0-9_]*$";

    public static void validateIdentifier(String identifier) {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new IllegalArgumentException("Identifier cannot be empty");
        }
        if (!identifier.matches(IDENTIFIER_PATTERN)) {
            throw new IllegalArgumentException("Invalid identifier: " + identifier +
                    ". Only alphanumeric and underscore allowed, must start with letter or underscore");
        }
    }

    public static InsertBuilder insert(String tableName) {
        validateIdentifier(tableName);
        return new InsertBuilder(tableName);
    }

    public static UpdateBuilder update(String tableName) {
        validateIdentifier(tableName);
        return new UpdateBuilder(tableName);
    }

    public static SelectBuilder select(String... columns) {
        return new SelectBuilder(columns);
    }

    public static class InsertBuilder {
        private final String tableName;
        private final List<String> columns = new ArrayList<>();
        private final List<String> placeholders = new ArrayList<>();

        InsertBuilder(String tableName) {
            this.tableName = tableName;
        }

        public InsertBuilder column(String columnName) {
            validateIdentifier(columnName);
            columns.add(columnName);
            placeholders.add("?");
            return this;
        }

        public InsertBuilder columns(Collection<String> columnNames) {
            columnNames.forEach(this::column);
            return this;
        }

        public String build() {
            if (columns.isEmpty()) {
                throw new IllegalStateException("No columns specified for INSERT");
            }
            return "INSERT INTO " + tableName + " (" +
                    String.join(", ", columns) +
                    ") VALUES (" +
                    String.join(", ", placeholders) + ")";
        }

        public List<String> getColumns() {
            return new ArrayList<>(columns);
        }
    }

    public static class UpdateBuilder {
        private final String tableName;
        private final List<String> setClauses = new ArrayList<>();
        private String whereClause;

        UpdateBuilder(String tableName) {
            this.tableName = tableName;
        }

        public UpdateBuilder set(String columnName) {
            validateIdentifier(columnName);
            setClauses.add(columnName + " = ?");
            return this;
        }

        public UpdateBuilder set(Collection<String> columnNames) {
            columnNames.forEach(this::set);
            return this;
        }

        public UpdateBuilder where(String columnName, String operator) {
            validateIdentifier(columnName);
            this.whereClause = columnName + " " + operator + " ?";
            return this;
        }

        public String build() {
            if (setClauses.isEmpty()) {
                throw new IllegalStateException("No SET clauses specified for UPDATE");
            }
            if (whereClause == null || whereClause.isEmpty()) {
                throw new IllegalStateException("WHERE clause is required for UPDATE");
            }
            return "UPDATE " + tableName + " SET " +
                    String.join(", ", setClauses) +
                    " WHERE " + whereClause;
        }

        public List<String> getSetColumns() {
            return setClauses.stream()
                    .map(s -> s.substring(0, s.indexOf(' ')))
                    .collect(Collectors.toList());
        }
    }

    public static class SelectBuilder {
        private final List<String> columns = new ArrayList<>();
        private String fromClause;
        private String whereClause;
        private String limit;

        SelectBuilder(String... columnNames) {
            if (columnNames.length == 0) {
                columns.add("*");
            } else {
                for (String col : columnNames) {
                    columns.add(processColumnName(col));
                }
            }
        }

        private String processColumnName(String col) {
            if (col.equals("*") || col.equals("1") || col.contains("(")) {
                return col;
            }
            validateIdentifier(col);
            return col;
        }

        public SelectBuilder from(String tableName) {
            validateIdentifier(tableName);
            this.fromClause = "FROM " + tableName;
            return this;
        }

        public SelectBuilder where(String columnName, String operator) {
            validateIdentifier(columnName);
            this.whereClause = "WHERE " + columnName + " " + operator + " ?";
            return this;
        }

        public SelectBuilder limit(int count) {
            if (count <= 0) {
                throw new IllegalArgumentException("LIMIT must be positive");
            }
            this.limit = "LIMIT " + count;
            return this;
        }

        public String build() {
            StringBuilder sql = new StringBuilder("SELECT ")
                    .append(String.join(", ", columns))
                    .append(" ").append(fromClause);

            if (whereClause != null) {
                sql.append(" ").append(whereClause);
            }
            if (limit != null) {
                sql.append(" ").append(limit);
            }

            return sql.toString();
        }
    }
}
