package com.example.demo1.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class QRUtil {

    public static final String PAYLOAD_PREFIX = "SAS:";

    private QRUtil() {
    }

    public static BufferedImage generate(String text, int size) throws Exception {
        BitMatrix matrix = new MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints());
        return MatrixToImageWriter.toBufferedImage(matrix);
    }

    public static void savePng(Path file, String text, int size) throws Exception {
        MatrixToImageWriter.writeToPath(
                new MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints()),
                "PNG", file);
    }

    public static String decode(File imageFile) throws Exception {
        BufferedImage image = ImageIO.read(imageFile);
        if (image == null) {
            throw new java.io.IOException("Image could not be read");
        }
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        Result result = new MultiFormatReader().decode(bitmap, hints);
        return result.getText();
    }

    public static String payloadFor(String studentId) {
        return PAYLOAD_PREFIX + studentId;
    }

    public static String studentIdFromPayload(String payload) {
        if (payload == null) {
            return null;
        }
        String p = payload.trim();
        if (p.startsWith(PAYLOAD_PREFIX)) {
            return p.substring(PAYLOAD_PREFIX.length()).trim();
        }
        return p;
    }

    private static Map<EncodeHintType, Object> hints() {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2);
        return hints;
    }
}
