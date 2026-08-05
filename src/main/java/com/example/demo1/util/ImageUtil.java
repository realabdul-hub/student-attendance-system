package com.example.demo1.util;

import com.example.demo1.AppPaths;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public final class ImageUtil {

    private ImageUtil() {
    }

    public static Path ensureDefaultAvatar() throws IOException {
        Path dir = AppPaths.photosDir();
        Path def = dir.resolve("default_avatar.png");
        if (Files.exists(def)) {
            return def;
        }
        BufferedImage img = new BufferedImage(160, 160, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x2F6BFF));
        g.fillRoundRect(0, 0, 160, 160, 80, 80);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 60));
        FontMetrics fm = g.getFontMetrics();
        String initial = "S";
        int x = (160 - fm.stringWidth(initial)) / 2;
        int y = (160 - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(initial, x, y);
        g.dispose();
        ImageIO.write(img, "png", def.toFile());
        return def;
    }

    public static String storePhoto(File source) throws IOException {
        String name = source.getName();
        String ext = "png";
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            ext = name.substring(dot + 1).toLowerCase();
        }
        if (!ext.matches("png|jpg|jpeg|gif|bmp")) {
            ext = "png";
        }
        String stored = "student_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
        Path target = AppPaths.photosDir().resolve(stored);
        Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return stored;
    }

    public static javafx.scene.image.Image loadStored(String photoPath) {
        if (photoPath == null || photoPath.isEmpty()) {
            return defaultAvatar();
        }
        Path p = AppPaths.photosDir().resolve(photoPath);
        if (!Files.exists(p)) {
            return defaultAvatar();
        }
        return new javafx.scene.image.Image(p.toUri().toString());
    }

    public static javafx.scene.image.Image loadFromFile(File file) {
        return new javafx.scene.image.Image(file.toURI().toString());
    }

    /** Converts an AWT BufferedImage (e.g. a generated QR code) to a JavaFX Image without extra modules. */
    public static javafx.scene.image.Image toFxImage(java.awt.image.BufferedImage buffered) {
        if (buffered == null) {
            return null;
        }
        javafx.scene.image.WritableImage fx = new javafx.scene.image.WritableImage(buffered.getWidth(), buffered.getHeight());
        javafx.scene.image.PixelWriter pw = fx.getPixelWriter();
        for (int y = 0; y < buffered.getHeight(); y++) {
            for (int x = 0; x < buffered.getWidth(); x++) {
                pw.setArgb(x, y, buffered.getRGB(x, y));
            }
        }
        return fx;
    }

    /** Simulated camera capture: creates an avatar with the person's initial and stores it in the photos dir. */
    public static String capturePhoto(String label) throws IOException {
        String initial = (label == null || label.isEmpty()) ? "?" : String.valueOf(label.trim().charAt(0)).toUpperCase();
        BufferedImage img = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x0EA5E9));
        g.fillOval(0, 0, 240, 240);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 96));
        FontMetrics fm = g.getFontMetrics();
        int x = (240 - fm.stringWidth(initial)) / 2;
        int y = (240 - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(initial, x, y);
        g.dispose();

        String stored = "capture_" + UUID.randomUUID().toString().substring(0, 8) + ".png";
        Path target = AppPaths.photosDir().resolve(stored);
        ImageIO.write(img, "png", target.toFile());
        return stored;
    }

    private static javafx.scene.image.Image defaultAvatar() {
        try {
            return new javafx.scene.image.Image(ensureDefaultAvatar().toUri().toString());
        } catch (IOException e) {
            return null;
        }
    }
}
