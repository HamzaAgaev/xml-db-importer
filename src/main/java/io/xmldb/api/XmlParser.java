package io.xmldb.api;

import java.util.List;
import java.util.Map;

public interface XmlParser {
    Object parse() throws Exception;
    List<String> getTableNames() throws Exception;
    Map<String, String> getColumns(String tableName) throws Exception;
    List<Map<String, String>> getRows(String tableName) throws Exception;
}
