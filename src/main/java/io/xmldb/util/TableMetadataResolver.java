package io.xmldb.util;

import java.util.*;

public class TableMetadataResolver {
    private static final Map<String, String> PREFERRED_ID_COLUMNS = Map.of(
            "offer", "vendorCode",
            "currency", "id",
            "category", "id"
    );

    private static final String DEFAULT_ID_COLUMN = "id";

    public static String getPreferredIdColumn(String tableName) {
        return PREFERRED_ID_COLUMNS.getOrDefault(tableName, DEFAULT_ID_COLUMN);
    }

    public static String determineIdColumn(String tableName, Map<String, String> availableColumns) {
        Objects.requireNonNull(tableName, "Table name cannot be null");
        Objects.requireNonNull(availableColumns, "Available columns cannot be null");

        if (availableColumns.isEmpty()) {
            throw new IllegalArgumentException("No columns available for table: " + tableName);
        }

        var preferred = getPreferredIdColumn(tableName);
        if (availableColumns.containsKey(preferred)) {
            return preferred;
        }

        if (availableColumns.containsKey(DEFAULT_ID_COLUMN)) {
            return DEFAULT_ID_COLUMN;
        }

        return availableColumns.keySet().iterator().next();
    }

    public static boolean isIdColumn(String tableName, String columnName) {
        return getPreferredIdColumn(tableName).equals(columnName);
    }

    public static Map<String, String> getAllTableIdColumns() {
        return new HashMap<>(PREFERRED_ID_COLUMNS);
    }
}
