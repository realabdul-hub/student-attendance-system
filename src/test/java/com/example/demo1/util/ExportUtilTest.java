package com.example.demo1.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportUtilTest {

    private static final String[] HEADERS = {"ID", "Name", "Status"};
    private static final List<String[]> ROWS = List.of(
            new String[]{"1", "Alice", "Present"},
            new String[]{"2", "Bob", "Absent"}
    );

    @Test
    void writesValidPdf() throws Exception {
        Path dir = Files.createTempDirectory("pdf-test");
        File out = PDFUtil.generateReport(dir.resolve("r.pdf").toFile(), "Attendance", HEADERS, ROWS);
        assertTrue(out.exists());
        assertTrue(out.length() > 500);
        try (PDDocument doc = PDDocument.load(out)) {
            assertEquals(1, doc.getNumberOfPages());
        }
    }

    @Test
    void writesReadableXlsx() throws Exception {
        Path dir = Files.createTempDirectory("xlsx-test");
        File out = ExcelUtil.writeXlsx(dir.resolve("r.xlsx").toFile(), "Attendance", HEADERS, ROWS);
        assertTrue(out.exists());
        assertTrue(out.length() > 500);
        try (XSSFWorkbook wb = new XSSFWorkbook(Files.newInputStream(out.toPath()))) {
            assertEquals("Attendance", wb.getSheetName(0));
            assertEquals("ID", wb.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertEquals("Alice", wb.getSheetAt(0).getRow(1).getCell(1).getStringCellValue());
            assertEquals("Absent", wb.getSheetAt(0).getRow(2).getCell(2).getStringCellValue());
        }
    }

    @Test
    void pdfSurvivesManyRowsAcrossPages() throws Exception {
        Path dir = Files.createTempDirectory("pdf-pages");
        List<String[]> rows = java.util.stream.IntStream.range(0, 200)
                .mapToObj(i -> new String[]{String.valueOf(i), "Student " + i, "Present"})
                .toList();
        File out = PDFUtil.generateReport(dir.resolve("big.pdf").toFile(), "Big", HEADERS, rows);
        try (PDDocument doc = PDDocument.load(out)) {
            assertTrue(doc.getNumberOfPages() > 1, "expected multiple pages");
        }
        assertNotNull(out);
    }
}
