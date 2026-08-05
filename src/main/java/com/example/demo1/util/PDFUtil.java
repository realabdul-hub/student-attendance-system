package com.example.demo1.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PDFUtil {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private PDFUtil() {
    }

    public static File generateReport(File out, String title, String[] headers, List<String[]> rows) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = startPage(cs, title, headers);

            for (String[] row : rows) {
                if (y < 60) {
                    cs.close();
                    page = new PDPage(PDRectangle.A4);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    y = startPage(cs, title, headers);
                }
                writeRow(cs, headers, row, y);
                y -= 14;
            }
            cs.close();
            doc.save(out);
        }
        return out;
    }

    private static float startPage(PDPageContentStream cs, String title, String[] headers) throws IOException {
        float y = 800;
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA_BOLD, 16);
        cs.newLineAtOffset(50, y);
        cs.showText(truncate(title, 60));
        cs.endText();
        y -= 22;
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA, 9);
        cs.newLineAtOffset(50, y);
        cs.showText("Generated: " + LocalDateTime.now().format(STAMP));
        cs.endText();
        y -= 26;

        cs.setFont(PDType1Font.HELVETICA_BOLD, 9);
        for (int i = 0; i < headers.length; i++) {
            cs.beginText();
            cs.newLineAtOffset(colX(i, headers.length), y);
            cs.showText(truncate(headers[i], 20));
            cs.endText();
        }
        y -= 12;
        cs.setLineWidth(0.6f);
        cs.moveTo(50, y);
        cs.lineTo(545, y);
        cs.stroke();
        return y - 10;
    }

    private static void writeRow(PDPageContentStream cs, String[] headers, String[] row, float y) throws IOException {
        cs.setFont(PDType1Font.HELVETICA, 9);
        for (int i = 0; i < headers.length && i < row.length; i++) {
            cs.beginText();
            cs.newLineAtOffset(colX(i, headers.length), y);
            cs.showText(truncate(row[i] == null ? "" : row[i], 24));
            cs.endText();
        }
    }

    private static float colX(int i, int count) {
        return 50 + i * (495f / Math.max(1, count));
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        if (s.length() <= max) {
            return s;
        }
        return s.substring(0, max);
    }
}
