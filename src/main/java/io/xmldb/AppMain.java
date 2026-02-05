package io.xmldb;

import io.xmldb.api.XmlParser;
import io.xmldb.api.DbService;
import io.xmldb.impl.XmlSlurperParser;
import io.xmldb.impl.PostgresDbService;
import io.xmldb.processor.XmlDbProcessor;
import java.util.List;

public class AppMain {
    private static final String XML_URL = "https://expro.ru/bitrix/catalog_export/export_Sai.xml";

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            printUsage();
            return;
        }

        var jdbcUrl = args[0];
        var dbUser = args[1];
        var dbPass = args[2];
        var tableFilter = args.length >= 4 ? args[3] : null;

        validateInputs(jdbcUrl, dbUser, dbPass, tableFilter);

        var xmlParser = new XmlSlurperParser(XML_URL);
        try (var dbService = new PostgresDbService(jdbcUrl, dbUser, dbPass)) {
            var processor = new XmlDbProcessor(xmlParser, dbService);
            performSync(processor, tableFilter);
            System.out.println("Синхронизация завершена.");
        } catch (Exception e) {
            System.err.println("Ошибка: " + e.getMessage());
            throw e;
        }
    }

    private static void validateInputs(String jdbcUrl, String dbUser, String dbPass, String tableFilter) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new IllegalArgumentException("JDBC URL не может быть пустым");
        }
        if (dbUser == null || dbUser.isBlank()) {
            throw new IllegalArgumentException("Пользователь БД не может быть пустым");
        }
        if (dbPass == null) {
            throw new IllegalArgumentException("Пароль БД не может быть null");
        }
    }

    private static void performSync(XmlDbProcessor processor, String tableFilter) throws Exception {
        var tables = tableFilter != null ? List.of(tableFilter) : processor.getTableNames();
        
        if (tables.isEmpty()) {
            System.err.println("Предупреждение: не найдено таблиц для синхронизации");
            System.err.println("Это может указывать на проблему с парсингом XML источника");
            return;
        }
        
        System.out.println("Обновление таблиц: " + tables);

        for (var table : tables) {
            System.out.println("\nОбновление таблицы: " + table);
            try {
                processor.update(table);
                System.out.println("Таблица " + table + " обновлена успешно.");
            } catch (Exception e) {
                System.err.println("Ошибка при обновлении " + table + ": " + e.getMessage());
                throw e;
            }
        }
    }

    private static void printUsage() {
        System.out.println("Синхронизация XML в PostgreSQL");
        System.out.println("\nИспользование:");
        System.out.println("\tjava AppMain <jdbc-url> <user> <password> [table]");
        System.out.println("\nПримеры:");
        System.out.println("\tjava AppMain jdbc:postgresql://localhost:5432/mydb admin password");
        System.out.println("\tjava AppMain jdbc:postgresql://localhost:5432/mydb admin password offer");
    }
}
