package com.github.lunatrius.schematica.update;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.zip.ZipFile;

public final class UpdateApplicatorMain {

    private static final long DEFAULT_TIMEOUT_MS = 60000L;
    private static final long POLL_INTERVAL_MS = 250L;
    private static final String TEMP_PREFIX = ".schematica_plus-update-";
    private static final String TEMP_SUFFIX = ".tmp";
    static final String ENV_OLD_JAR = "SCHEMATICA_PLUS_OLD_JAR";
    static final String ENV_STAGED_JAR = "SCHEMATICA_PLUS_STAGED_JAR";
    static final String ENV_TARGET_JAR = "SCHEMATICA_PLUS_TARGET_JAR";
    static final String ENV_LOG_FILE = "SCHEMATICA_PLUS_LOG_FILE";
    static final String ENV_TIMEOUT_MS = "SCHEMATICA_PLUS_TIMEOUT_MS";

    private UpdateApplicatorMain() {}

    public static void main(String[] args) {
        String oldJarArg = System.getenv(ENV_OLD_JAR);
        String stagedJarArg = System.getenv(ENV_STAGED_JAR);
        String targetJarArg = System.getenv(ENV_TARGET_JAR);
        String logFileArg = System.getenv(ENV_LOG_FILE);
        String timeoutArg = System.getenv(ENV_TIMEOUT_MS);
        boolean hasEnvPaths = isNonEmpty(oldJarArg) && isNonEmpty(stagedJarArg)
            && isNonEmpty(targetJarArg) && isNonEmpty(logFileArg);
        if (!hasEnvPaths) {
            if (args.length < 4) {
                System.exit(2);
                return;
            }
            oldJarArg = args[0];
            stagedJarArg = args[1];
            targetJarArg = args[2];
            logFileArg = args[3];
            timeoutArg = args.length >= 5 ? args[4] : null;
        }
        Path oldJar = Paths.get(oldJarArg);
        Path stagedJar = Paths.get(stagedJarArg);
        Path targetJar = Paths.get(targetJarArg);
        Path logFile = Paths.get(logFileArg);
        long timeoutMs = DEFAULT_TIMEOUT_MS;
        if (isNonEmpty(timeoutArg)) {
            try {
                timeoutMs = Math.max(1000L, Long.parseLong(timeoutArg.trim()));
            } catch (NumberFormatException ignored) {
                timeoutMs = DEFAULT_TIMEOUT_MS;
            }
        }
        int exitCode = apply(oldJar, stagedJar, targetJar, logFile, timeoutMs);
        System.exit(exitCode);
    }

    private static boolean isNonEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }

    static int apply(Path oldJar, Path stagedJar, Path targetJar, Path logFile, long timeoutMs) {
        if (!isValidArchive(stagedJar)) {
            writeLog(logFile, "Aborted update: staged file is missing or not a valid JAR archive: " + stagedJar);
            return 1;
        }
        Path targetParent = targetJar.toAbsolutePath().getParent();
        Path tempTarget = null;
        try {
            if (targetParent != null) Files.createDirectories(targetParent);
            tempTarget = targetParent != null
                ? Files.createTempFile(targetParent, TEMP_PREFIX, TEMP_SUFFIX)
                : Files.createTempFile(TEMP_PREFIX, TEMP_SUFFIX);
            Files.copy(stagedJar, tempTarget, StandardCopyOption.REPLACE_EXISTING);
            if (!isValidArchive(tempTarget)) {
                deleteQuietly(tempTarget);
                writeLog(logFile, "Aborted update: copied temporary JAR failed archive verification: " + tempTarget);
                return 1;
            }
        } catch (IOException error) {
            deleteQuietly(tempTarget);
            writeLog(logFile, "Failed to prepare staged update in mods directory: " + error.getMessage());
            return 1;
        }
        long deadline = System.nanoTime() + timeoutMs * 1000000L;
        boolean replacesInPlace = isSamePath(oldJar, targetJar);
        long moveDeadline = replacesInPlace ? Math.max(deadline, System.nanoTime() + 5000L * 1000000L)
            : System.nanoTime() + Math.min(timeoutMs, 5000L) * 1000000L;
        String moveFailure = moveWithRetry(tempTarget, targetJar, moveDeadline);
        if (moveFailure != null) {
            deleteQuietly(tempTarget);
            writeLog(logFile, "Failed to move staged update into mods directory: " + moveFailure);
            return 1;
        }
        if (!replacesInPlace) {
            IOException lastDeleteError = null;
            while (true) {
                try {
                    Files.deleteIfExists(oldJar);
                    if (!Files.exists(oldJar)) break;
                } catch (IOException error) {
                    lastDeleteError = error;
                }
                if (System.nanoTime() >= deadline || Thread.currentThread().isInterrupted()) {
                    deleteQuietly(targetJar);
                    String reason = lastDeleteError == null ? "file still exists" : lastDeleteError.getMessage();
                    writeLog(logFile, "Timed out waiting to delete old mod JAR (" + oldJar + "); kept the old version: " + reason);
                    return 1;
                }
                try {
                    Thread.sleep(POLL_INTERVAL_MS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        if (!isSamePath(stagedJar, targetJar)) {
            deleteQuietly(stagedJar);
        }
        writeLog(logFile, "Applied Schematica Plus update: removed " + oldJar.getFileName() + " and installed " + targetJar.getFileName());
        return 0;
    }

    private static String moveWithRetry(Path source, Path target, long deadline) {
        IOException lastError = null;
        while (true) {
            try {
                moveAtomically(source, target);
                return null;
            } catch (IOException error) {
                lastError = error;
            }
            if (System.nanoTime() >= deadline) {
                return lastError.getMessage() == null ? lastError.getClass().getSimpleName() : lastError.getMessage();
            }
            try {
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return "interrupted";
            }
        }
    }

    private static void moveAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static boolean isSamePath(Path first, Path second) {
        if (first == null || second == null) return false;
        try {
            return Files.isSameFile(first, second);
        } catch (IOException ignored) {
            return first.toAbsolutePath().normalize().equals(second.toAbsolutePath().normalize());
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null) return;
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private static boolean isValidArchive(Path file) {
        if (file == null || !Files.isRegularFile(file)) return false;
        try (ZipFile zip = new ZipFile(file.toFile())) {
            return zip.size() > 0;
        } catch (IOException error) {
            return false;
        }
    }

    private static void writeLog(Path logFile, String message) {
        if (logFile == null) return;
        try {
            Path parent = logFile.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            String line = message + System.lineSeparator();
            Files.write(logFile, line.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
