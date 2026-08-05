package com.example.demo1.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvUtilTest {

    @Test
    void writesHeadersAndRows() throws Exception {
        Path dir = Files.createTempDirectory("csv-test");
        Path file = dir.resolve("out.csv");
        String[] headers = {"Name", "Course", "Status"};
        List<String[]> rows = List.of(
                new String[]{"Alice", "Computer Science", "PRESENT"},
                new String[]{"Bob", "IT", "ABSENT"}
        );
        CsvUtil.writeCsv(file.toFile(), headers, rows);
        String content = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(content.contains("Name,Course,Status"));
        assertTrue(content.contains("Alice,Computer Science,PRESENT"));
    }

    @Test
    void quotesFieldsWithCommas() throws Exception {
        Path dir = Files.createTempDirectory("csv-test");
        Path file = dir.resolve("out2.csv");
        CsvUtil.writeCsv(file.toFile(), new String[]{"A"},
                java.util.Collections.singletonList(new String[]{"has, comma"}));
        String content = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(content.contains("\"has, comma\""));
        assertTrue(Files.size(file) > 0);
    }
}
