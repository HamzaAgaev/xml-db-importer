package io.xmldb.util;

import java.util.*;
import java.util.logging.Logger;

public class GroovyXmlAccessor {
    private static final Logger logger = Logger.getLogger(GroovyXmlAccessor.class.getName());

    private final Object xmlNode;

    public GroovyXmlAccessor(Object xmlNode) {
        this.xmlNode = xmlNode;
    }

    public GroovyXmlAccessor getProperty(String name) {
        if (xmlNode == null) {
            return null;
        }
        try {
            var value = xmlNode.getClass()
                    .getMethod("getProperty", String.class)
                    .invoke(xmlNode, name);
            return value != null ? new GroovyXmlAccessor(value) : null;
        } catch (Exception e) {
            logger.fine("Property '" + name + "' not found: " + e.getMessage());
            return null;
        }
    }

    public Map<?, ?> getAttributes() {
        if (xmlNode == null) {
            return new HashMap<>();
        }
        try {
            var attrs = xmlNode.getClass()
                    .getMethod("attributes")
                    .invoke(xmlNode);
            return attrs instanceof Map<?, ?> map ? map : new HashMap<>();
        } catch (Exception e) {
            logger.fine("Could not get attributes: " + e.getMessage());
            return new HashMap<>();
        }
    }

    public List<?> getChildren() {
        if (xmlNode == null) {
            return new ArrayList<>();
        }

        try {
            var children = xmlNode.getClass()
                    .getMethod("children")
                    .invoke(xmlNode);
            if (children instanceof List<?> list) {
                return list;
            }
        } catch (Exception e) {
            logger.fine("Could not get children via children(): " + e.getMessage());
        }

        try {
            var iterator = xmlNode.getClass()
                    .getMethod("iterator")
                    .invoke(xmlNode);
            if (iterator instanceof java.util.Iterator<?> it) {
                var list = new ArrayList<>();
                it.forEachRemaining(item -> {
                    if (item != null && !(item instanceof String) && !(item instanceof Number)) {
                        list.add(item);
                    }
                });
                return list;
            }
        } catch (Exception e) {
            logger.fine("Could not get children via iterator: " + e.getMessage());
        }

        return new ArrayList<>();
    }

    public String getName() {
        if (xmlNode == null) {
            return "";
        }
        try {
            var name = xmlNode.getClass()
                    .getMethod("name")
                    .invoke(xmlNode);
            return name != null ? name.toString() : "";
        } catch (Exception e) {
            logger.fine("Could not get name: " + e.getMessage());
            return "";
        }
    }

    public String getText() {
        if (xmlNode == null) {
            return "";
        }
        try {
            var text = xmlNode.getClass()
                    .getMethod("text")
                    .invoke(xmlNode);
            return text != null ? text.toString() : "";
        } catch (Exception e) {
            logger.fine("Could not get text: " + e.getMessage());
            return "";
        }
    }

    public boolean hasElements() {
        if (xmlNode == null) {
            return false;
        }
        try {
            var iterator = xmlNode.getClass()
                    .getMethod("iterator")
                    .invoke(xmlNode);
            if (iterator instanceof java.util.Iterator<?> it) {
                return it.hasNext();
            }
        } catch (Exception e) {
            logger.fine("Could not check iterator: " + e.getMessage());
        }

        var children = getChildren();
        return !children.isEmpty();
    }

    public Object getNode() {
        return xmlNode;
    }

    @Override
    public String toString() {
        return xmlNode != null ? xmlNode.toString() : "";
    }
}
