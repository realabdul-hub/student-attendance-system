package com.example.demo1.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QRUtilTest {

    @Test
    void payloadRoundTrips() {
        String payload = QRUtil.payloadFor("STU-001");
        assertEquals("STU-001", QRUtil.studentIdFromPayload(payload));
        assertEquals("STU-001", QRUtil.studentIdFromPayload("STU-001"));
    }

    @Test
    void generateAndDecodeRoundTrip() throws Exception {
        Path dir = Files.createTempDirectory("qr-test");
        Path file = dir.resolve("qr.png");
        String text = QRUtil.payloadFor("STU-042");
        QRUtil.savePng(file, text, 300);
        assertEquals(text, QRUtil.decode(file.toFile()));
    }
}
