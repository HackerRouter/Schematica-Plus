package com.github.lunatrius.schematica.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

import com.github.lunatrius.schematica.reference.Reference;

public class FileUtils {

    public static void writeUtf8Atomically(File file, String text) throws IOException {
        Path target = file.toPath().toAbsolutePath();
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = Files.createTempFile(parent, ".schematica-", ".tmp");
        try {
            Files.write(temporary, text.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** A path relative to base when it lies inside, else the absolute path, such as on another Windows drive. */
    public static String displayPath(Path base, Path target) {
        Path from = base.toAbsolutePath(), to = target.toAbsolutePath();
        return (to.startsWith(from) ? from.relativize(to) : to).toString().replace('\\', '/');
    }

    public static boolean isReservedName(String name) {
        return name.split("\\.", 2)[0].toUpperCase(Locale.ROOT).matches("CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³]");
    }

    public static File resolveSchematicFile(File directory, String filename) throws IOException {
        return resolve(directory, filename);
    }

    private static File resolve(File directory, String filename) throws IOException {
        if (directory == null || filename == null || filename.isEmpty() || filename.equals(".")
            || filename.equals("..") || filename.indexOf('/') >= 0 || filename.indexOf('\\') >= 0
            || filename.indexOf(':') >= 0 || filename.indexOf('\0') >= 0 || isReservedName(filename)) {
            throw new IOException("Invalid schematic filename");
        }
        String lowerName = filename.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".schematic") && !lowerName.endsWith(".schemplus") && !lowerName.endsWith(".litematic")
            && !lowerName.endsWith(".nbt") && !lowerName.endsWith(".schem")) {
            throw new IOException("Unsupported schematic output extension");
        }
        File file = new File(directory, filename).getCanonicalFile();
        if (!contains(directory, file)) {
            throw new IOException("Schematic path leaves its directory");
        }
        return file;
    }

    public static File findSchematicFile(File directory, String name, boolean preferExtended) throws IOException {
        if (name == null) throw new IOException("Invalid schematic filename");
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".schematic") || lower.endsWith(".schemplus") || lower.endsWith(".litematic") || lower.endsWith(".nbt")
            || lower.endsWith(".schem")) {
            return resolve(directory, name);
        }
        File preferred = resolveSchematicFile(directory, name + (preferExtended ? ".schemplus" : ".schematic"));
        if (preferred.isFile()) return preferred;
        File alternate = resolveSchematicFile(directory, name + (preferExtended ? ".schematic" : ".schemplus"));
        return alternate.isFile() ? alternate : preferred;
    }

    // http://stackoverflow.com/a/3758880/1166946
    public static String humanReadableByteCount(final long bytes) {
        final int unit = 1024;
        if (bytes < unit) {
            return bytes + " B";
        }

        int exp = (int) (Math.log(bytes) / Math.log(unit));
        final String pre = "KMGTPE".charAt(exp - 1) + "i";

        return String.format("%3.0f %sB", bytes / Math.pow(unit, exp), pre);
    }

    public static boolean contains(final File root, final String filename) {
        return contains(root, new File(root, filename));
    }

    public static boolean contains(final File root, final File file) {
        if (root == null || file == null) {
            return false;
        }
        try {
            String rootCanonical = root.getCanonicalPath();
            String fileCanonical = file.getCanonicalPath();
            if (fileCanonical.equals(rootCanonical)) {
                return false;
            }
            String prefix = rootCanonical.endsWith(File.separator) ? rootCanonical : rootCanonical + File.separator;
            return fileCanonical.startsWith(prefix);
        } catch (IOException e) {
            Reference.logger.error("", e);
        }

        return false;
    }
}
