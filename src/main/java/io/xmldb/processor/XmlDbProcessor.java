package io.xmldb.processor;

import io.xmldb.api.XmlParser;
import io.xmldb.api.DbService;
import io.xmldb.util.TableMetadataResolver;
import java.util.*;

public class XmlDbProcessor {
    private final XmlParser xmlParser;
    private final DbService dbService;

    public XmlDbProcessor(XmlParser xmlParser, DbService dbService) {
        this.xmlParser = Objects.requireNonNull(xmlParser, "xmlParser cannot be null");
        this.dbService = Objects.requireNonNull(dbService, "dbService cannot be null");
    }

    /**
     * Возвращает названия таблиц из XML (currency, categories, offers)
     * @return ArrayList
     */
    public List<String> getTableNames() throws Exception {
        return xmlParser.getTableNames();
    }

    /**
     * обновляет данные в таблицах бд
     * на основе Id
     * если поменялась структура выдает exception
     **/
    public void update() throws Exception {
        var tables = getTableNames();
        for (var table : tables) {
            update(table);
        }
    }

    /**
     * обновляет данные в таблицах бд
     * если поменялась структура выдает exception
     * @param String tableName
     **/
    public void update(String tableName) throws Exception {
        Objects.requireNonNull(tableName, "tableName cannot be null");

        var xmlCols = xmlParser.getColumns(tableName);
        if (xmlCols.isEmpty()) {
            throw new IllegalArgumentException("Таблица не найдена в XML: " + tableName);
        }

        if (!dbService.tableExists(tableName)) {
            var ddl = buildCreateTableDDL(tableName, xmlCols);
            dbService.executeUpdate(ddl);
        }

        syncTableData(tableName, xmlCols);
    }

    /**
     * наименование столбцов таблицы (динамически)
     * @return ArrayList
     */
    public List<String> getColumnNames(String tableName) throws Exception {
        return new ArrayList<>(xmlParser.getColumns(tableName).keySet());
    }

    /**
     * true если столбец не имеет повторяющихся значений
     */
    public boolean isColumnId(String tableName, String columnName) throws Exception {
        return TableMetadataResolver.isIdColumn(tableName, columnName);
    }

    /**
     * изменения таблицы, допустимо только добавление новых столбцов
     * @return String
     */
    public String getDDLChange(String tableName) throws Exception {
        Objects.requireNonNull(tableName, "tableName cannot be null");

        if (!dbService.tableExists(tableName)) {
            return "";
        }

        var xmlCols = xmlParser.getColumns(tableName);
        var dbCols = dbService.getTableColumns(tableName);

        var newCols = new ArrayList<String>();
        xmlCols.forEach((col, type) -> {
            if (!dbCols.containsKey(col)) {
                newCols.add(col + " text");
            }
        });

        if (newCols.isEmpty()) {
            return "";
        }

        return "ALTER TABLE " + tableName + " ADD COLUMN " +
                String.join(", ADD COLUMN ", newCols) + ";";
    }

    private void syncTableData(String tableName, Map<String, String> xmlCols) throws Exception {
        var idCol = TableMetadataResolver.determineIdColumn(tableName, xmlCols);
        var rows = xmlParser.getRows(tableName);

        for (var row : rows) {
            dbService.upsert(tableName, idCol, row);
        }
        dbService.commit();
    }

    private String buildCreateTableDDL(String tableName, Map<String, String> cols) {
        if (cols.isEmpty()) {
            throw new IllegalStateException("Cannot create table with no columns: " + tableName);
        }

        var colDefs = new ArrayList<String>();
        cols.forEach((col, type) -> colDefs.add("  " + col + " text"));

        var idCol = TableMetadataResolver.determineIdColumn(tableName, cols);
        var primaryKeyClause = ",\n  PRIMARY KEY (" + idCol + ")";

        return "CREATE TABLE IF NOT EXISTS " + tableName + " (\n" +
                String.join(",\n", colDefs) +
                primaryKeyClause +
                "\n);";
    }

    /**
     * Создает sql для создания таблиц динамически из XML
     * @param String tableName
     * @return String
     */
    public String getTableDDL(String tableName) throws Exception {
        Objects.requireNonNull(tableName, "tableName cannot be null");

        var cols = xmlParser.getColumns(tableName);
        if (cols.isEmpty()) {
            throw new IllegalArgumentException("Таблица не найдена: " + tableName);
        }
        return buildCreateTableDDL(tableName, cols);
    }
}
