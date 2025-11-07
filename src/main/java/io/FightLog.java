package io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Проста утиліта для запису/читання текстового логу бою. */
public class FightLog {
    public static void save(Path path, String text) throws IOException {
        Files.writeString(path, text, StandardCharsets.UTF_8);
    }

    public static String load(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
