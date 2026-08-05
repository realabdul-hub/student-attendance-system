package com.example.demo1.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CsvUtil {

    private CsvUtil() {
    }

    public static File writeCsv(File out, String[] headers, List<String[]> rows) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            w.write(toCsvLine(headers));
            for (String[] row : rows) {
                w.write(toCsvLine(row));
            }
        }
        return out;
    }

    private static String toCsvLine(String[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(quote(values[i]));
        }
        sb.append("\r\n");
        return sb.toString();
    }

    private static String quote(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
