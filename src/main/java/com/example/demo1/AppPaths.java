package com.example.demo1;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class AppPaths {

    private AppPaths() {
    }

    public static Path appDir() {
        return Paths.get(System.getProperty("user.home"), ".student-attendance");
    }

    public static Path photosDir() {
        Path dir = appDir().resolve("photos");
        ensure(dir);
        return dir;
    }

    public static Path exportsDir() {
        Path dir = appDir().resolve("exports");
        ensure(dir);
        return dir;
    }

    public static Path backupsDir() {
        Path dir = appDir().resolve("backups");
        ensure(dir);
        return dir;
    }

    private static void ensure(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
