package io.xmldb.api;

import java.util.List;
import java.util.Map;

public interface DbService {
    boolean tableExists(String tableName) throws Exception;
    Map<String, String> getTableColumns(String tableName) throws Exception;
    void executeUpdate(String sql) throws Exception;
    void upsert(String tableName, String idColumn, Map<String, String> row) throws Exception;
    void commit() throws Exception;
}
