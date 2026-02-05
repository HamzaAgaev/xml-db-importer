package io.xmldb.impl;

import io.xmldb.api.XmlParser;
import io.xmldb.util.GroovyXmlAccessor;
import groovy.xml.XmlSlurper;
import javax.xml.parsers.SAXParserFactory;
import java.net.URI;
import java.util.*;

public class XmlSlurperParser implements XmlParser {
    private final String xmlUrl;
    private Object cachedRoot;
    private GroovyXmlAccessor cachedShop;

    public XmlSlurperParser(String xmlUrl) {
        this.xmlUrl = Objects.requireNonNull(xmlUrl, "XML URL cannot be null");
    }

    @Override
    public Object parse() throws Exception {
        if (cachedRoot == null) {
            var stream = URI.create(xmlUrl).toURL().openStream();
            var spf = configureSAXParserFactory();
            var slurper = new XmlSlurper(spf.newSAXParser());
            cachedRoot = slurper.parse(stream);
        }
        return cachedRoot;
    }

    @Override
    public List<String> getTableNames() throws Exception {
        var shop = getShop();
        var tables = new ArrayList<String>();

        if (hasElements(shop, "currencies")) tables.add("currency");
        if (hasElements(shop, "categories")) tables.add("category");
        if (hasElements(shop, "offers")) tables.add("offer");

        return tables;
    }

    @Override
    public Map<String, String> getColumns(String tableName) throws Exception {
        return extractColumns(getShop(), tableName);
    }

    @Override
    public List<Map<String, String>> getRows(String tableName) throws Exception {
        return extractRows(getShop(), tableName);
    }

    private GroovyXmlAccessor getShop() throws Exception {
        if (cachedShop == null) {
            var root = new GroovyXmlAccessor(parse());
            cachedShop = root.getProperty("shop");
            if (cachedShop == null) {
                throw new RuntimeException("Элемент 'shop' не найден в XML");
            }
        }
        return cachedShop;
    }

    private boolean hasElements(GroovyXmlAccessor shop, String path) {
        if (shop == null) return false;
        var element = shop.getProperty(path);
        return element != null && element.hasElements();
    }

    private Map<String, String> extractColumns(GroovyXmlAccessor shop, String tableName) {
        var cols = new LinkedHashMap<String, String>();
        try {
            var items = getItemsList(shop, tableName);
            if (items == null || items.isEmpty()) {
                return cols;
            }

            items.forEach(item -> extractColumnNamesFromItem(item, cols));
            cols.put("raw_xml", "text");
        } catch (Exception e) {
            throw new RuntimeException("Ошибка извлечения структуры для " + tableName + ": " + e.getMessage(), e);
        }
        return cols;
    }

    private void extractColumnNamesFromItem(Object item, Map<String, String> cols) {
        var accessor = new GroovyXmlAccessor(item);
        var attrs = accessor.getAttributes();
        attrs.keySet().forEach(key -> {
            String keyStr = key.toString();
            if (isValidColumnName(keyStr)) {
                cols.putIfAbsent(keyStr, "text");
            }
        });

        var children = accessor.getChildren();
        children.forEach(child -> {
            var childAccessor = new GroovyXmlAccessor(child);
            String name = childAccessor.getName();
            if (isValidColumnName(name)) {
                cols.putIfAbsent(name, "text");
            }
        });
    }

    private List<Map<String, String>> extractRows(GroovyXmlAccessor shop, String tableName) {
        var rows = new ArrayList<Map<String, String>>();
        try {
            var items = getItemsList(shop, tableName);
            if (items == null || items.isEmpty()) {
                return rows;
            }

            items.forEach(item -> {
                try {
                    rows.add(nodeToMap(item));
                } catch (Exception e) {
                    throw new RuntimeException("Ошибка преобразования узла: " + e.getMessage(), e);
                }
            });
        } catch (Exception e) {
            throw new RuntimeException("Ошибка извлечения данных для " + tableName + ": " + e.getMessage(), e);
        }
        return rows;
    }

    private List<?> getItemsList(GroovyXmlAccessor shop, String tableName) {
        var parent = switch (tableName) {
            case "currency" -> shop.getProperty("currencies");
            case "category" -> shop.getProperty("categories");
            case "offer" -> shop.getProperty("offers");
            default -> null;
        };

        if (parent == null) return null;

        var items = parent.getProperty(tableName);
        if (items == null) return null;

        return items.getChildren();
    }

    private Map<String, String> nodeToMap(Object node) {
        var map = new LinkedHashMap<String, String>();
        var accessor = new GroovyXmlAccessor(node);

        var attrs = accessor.getAttributes();
        attrs.forEach((key, value) -> {
            String keyStr = key.toString();
            if (isValidColumnName(keyStr)) {
                map.put(keyStr, value.toString());
            }
        });

        var children = accessor.getChildren();
        children.forEach(child -> {
            var childAccessor = new GroovyXmlAccessor(child);
            String name = childAccessor.getName();
            if (isValidColumnName(name)) {
                map.put(name, childAccessor.getText());
            }
        });

        map.put("raw_xml", accessor.toString());
        return map;
    }

    private boolean isValidColumnName(String name) {
        return !name.isEmpty() && Character.isLetter(name.charAt(0));
    }

    private SAXParserFactory configureSAXParserFactory() throws Exception {
        var spf = SAXParserFactory.newInstance();
        spf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
        spf.setFeature("http://xml.org/sax/features/external-general-entities", false);
        spf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        spf.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        spf.setXIncludeAware(false);
        spf.setNamespaceAware(true);
        return spf;
    }
}
