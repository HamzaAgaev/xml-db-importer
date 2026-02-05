# XML -> PostgreSQL Importer

Приложение для синхронизации каталога товаров из XML в PostgreSQL.

## Быстрый старт

### 1. Запустить PostgreSQL

```bash
docker-compose up -d
```

### 2. Собрать проект

```bash
gradle clean fatJar
```

### 3. Запустить приложение

```bash
java -jar build/libs/xml-db-importer-1.0-SNAPSHOT-all.jar \
  jdbc:postgresql://localhost:5432/xml_catalog admin password123
```

Дополнительно можно указать таблицу для обновления:

```bash
java -jar build/libs/xml-db-importer-1.0-SNAPSHOT-all.jar \
  jdbc:postgresql://localhost:5432/xml_catalog admin password123 offer
```
