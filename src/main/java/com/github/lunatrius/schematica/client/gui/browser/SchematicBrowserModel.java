package com.github.lunatrius.schematica.client.gui.browser;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.github.lunatrius.schematica.util.FileUtils;
import com.github.lunatrius.schematica.util.PlusDataFiles;

public final class SchematicBrowserModel {

    private final Path root;
    private final Predicate<String> filter;
    private final Supplier<File> sessionIndex;
    private Path directory;
    private List<Entry> entries = Collections.emptyList();
    /** The files listed instead of the directory (favorites, recent), or null. */
    private List<File> listed;

    public SchematicBrowserModel(File root) throws IOException {
        this(root, SchematicBrowserModel::supported);
    }

    /** A browser listing directories and the files whose names the filter accepts. */
    public SchematicBrowserModel(File root, Predicate<String> filter) throws IOException {
        this(root, filter, () -> PlusDataFiles.file("LoadedSchematics.json"));
    }

    SchematicBrowserModel(File root, Predicate<String> filter, Supplier<File> sessionIndex) throws IOException {
        this.filter = filter;
        this.sessionIndex = sessionIndex;
        this.root = root.getCanonicalFile().toPath();
        this.directory = this.root;
    }

    public File root() {
        return root.toFile();
    }

    public File directory() {
        return directory.toFile();
    }

    public String relativeDirectory() {
        return directory.equals(root) ? "/" : "/" + root.relativize(directory).toString().replace('\\', '/');
    }

    public boolean canGoUp() {
        return listed != null || !directory.equals(root);
    }

    public List<Entry> entries() {
        return entries;
    }

    public boolean listing() { return listed != null; }

    /** Lists these files, in this order, instead of a directory; missing files and files outside the root are left out. */
    public void list(List<File> files) {
        listed = new ArrayList<>(files);
        List<Entry> found = new ArrayList<>();
        for (File file : listed) {
            try {
                Path resolved = checked(file.toPath());
                BasicFileAttributes attributes = Files.readAttributes(resolved, BasicFileAttributes.class);
                if (attributes.isRegularFile() && filter.test(resolved.getFileName().toString())) found.add(new Entry(resolved.toFile(), attributes));
            } catch (IOException | RuntimeException ignored) {}
        }
        entries = Collections.unmodifiableList(found);
    }

    public void refresh() throws IOException {
        if (listed != null) {
            list(listed);
            return;
        }
        entries = Collections.emptyList();
        Path current = checked(directory);
        List<Entry> found = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(current)) {
            for (Path path : stream) {
                try {
                    Path resolved = checked(path);
                    BasicFileAttributes attributes = Files.readAttributes(resolved, BasicFileAttributes.class);
                    if (attributes.isDirectory() || attributes.isRegularFile() && filter.test(path.getFileName().toString())) {
                        found.add(new Entry(path.toFile(), attributes));
                    }
                } catch (IOException ignored) {}
            }
        }
        found.sort(Comparator.comparing((Entry entry) -> !entry.directory)
            .thenComparing(entry -> entry.name().toLowerCase(Locale.ROOT)).thenComparing(Entry::name));
        entries = Collections.unmodifiableList(found);
    }

    public void navigate(File target) throws IOException {
        Path next = checked(target.toPath());
        if (!Files.isDirectory(next)) throw new IOException("Not a directory: " + target);
        listed = null;
        directory = next;
        refresh();
    }

    /** Back to the directory from a list, else to the parent directory. */
    public void up() throws IOException {
        if (listed != null) navigate(directory.toFile());
        else if (canGoUp()) navigate(directory.getParent().toFile());
    }

    public File readableFile(Entry entry) throws IOException {
        if (entry == null || entry.directory || !entries.contains(entry)) throw new IOException("No file selected");
        Path target = checked(entry.file.toPath());
        if (!Files.isRegularFile(target) || !Files.isReadable(target) || !filter.test(entry.name())) {
            throw new IOException("File is not readable: " + entry.name());
        }
        return entry.file;
    }

    public File createDirectory(String name) throws IOException {
        validateName(name);
        Path target = checked(directory).resolve(name);
        requireAbsent(target);
        return Files.createDirectory(target).toFile();
    }

    public File rename(Entry entry, String name) throws IOException {
        Path source = currentFile(entry);
        Path target = destination(source, name);
        if (source.equals(target) && entry.name().equals(name)) return source.toFile();
        boolean caseOnlyRename = !entry.name().equals(name) && isSameExistingFile(source, target);
        if (!caseOnlyRename) requireAbsent(target);
        SchematicSourceIndex update = SchematicSourceIndex.prepare(sessionIndex.get(), root.toFile(), source.toFile(), target.toFile());
        moveForRename(source, target, caseOnlyRename);
        try {
            update.save();
        } catch (IOException e) {
            try {
                moveForRename(target, source, caseOnlyRename);
            } catch (IOException rollback) {
                e.addSuppressed(rollback);
            }
            throw e;
        }
        return target.toFile();
    }

    private static boolean isSameExistingFile(Path source, Path target) {
        if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) return false;
        try {
            return Files.isSameFile(source, target);
        } catch (IOException ignored) {
            return false;
        }
    }

    private static void moveForRename(Path source, Path target, boolean caseOnlyRename) throws IOException {
        if (!caseOnlyRename) {
            Files.move(source, target);
            return;
        }
        Path temporary = Files.createTempFile(source.getParent(), ".schematica-rename-", ".tmp");
        try {
            Files.move(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temporary, target);
            } catch (IOException error) {
                try {
                    Files.move(temporary, source);
                } catch (IOException rollback) {
                    error.addSuppressed(rollback);
                }
                throw error;
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public File copy(Entry entry, String name) throws IOException {
        Path source = currentFile(entry);
        Path target = destination(source, name);
        requireAbsent(target);
        Path temporary = Files.createTempFile(source.getParent(), ".schematica-copy-", ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            currentFile(entry);
            Files.move(temporary, target);
            return target.toFile();
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public void delete(Entry entry) throws IOException {
        Files.delete(currentFile(entry));
    }

    private Path currentFile(Entry entry) throws IOException {
        if (entry == null || entry.directory || !entries.contains(entry)) throw new FileOperationException("selection");
        Path source = entry.file.toPath().toAbsolutePath().normalize();
        if (!checked(source).equals(source)) throw new FileOperationException("link");
        BasicFileAttributes now = Files.readAttributes(source, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!now.isRegularFile() || now.size() != entry.size || !now.lastModifiedTime().equals(entry.modifiedTime)
            || !Objects.equals(now.fileKey(), entry.fileKey)) throw new FileOperationException("changed");
        return source;
    }

    private Path destination(Path source, String name) throws IOException {
        validateName(name);
        String extension = source.getFileName().toString().substring(source.getFileName().toString().lastIndexOf('.'));
        if (!name.toLowerCase(Locale.ROOT).endsWith(extension.toLowerCase(Locale.ROOT))) {
            throw new FileOperationException("extension");
        }
        return source.getParent().resolve(name);
    }

    private static void requireAbsent(Path target) throws IOException {
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(target.toString());
    }

    public static void validateName(String name) throws IOException {
        if (name == null || name.trim().isEmpty() || name.length() > 255 || name.endsWith(".") || name.endsWith(" ")
            || name.equals(".") || name.equals("..")) throw FileOperationException.name(name);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c < 32 || "<>:\"/\\|?*".indexOf(c) >= 0) throw FileOperationException.name(name);
        }
        if (FileUtils.isReservedName(name)) throw FileOperationException.name(name);
    }

    public static final class FileOperationException extends IOException {
        public final String translationKey;
        public final Object[] arguments;

        FileOperationException(String reason) {
            this(reason, "schematica.ui.files.error." + reason);
        }

        private FileOperationException(String reason, String translationKey, Object... arguments) {
            super(reason);
            this.translationKey = translationKey;
            this.arguments = arguments;
        }

        static FileOperationException name(String name) {
            return new FileOperationException("name", "malilib.message.error.illegal_characters_in_file_name", String.valueOf(name));
        }
    }

    private Path checked(Path path) throws IOException {
        Path real = path.toRealPath();
        if (!real.startsWith(root)) throw new IOException("Path leaves the schematic directory");
        return real;
    }

    public static boolean supported(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".schematic") || lower.endsWith(".schemplus") || lower.endsWith(".litematic") || lower.endsWith(".nbt") || lower.endsWith(".schem");
    }

    public static final class Entry {
        public final File file;
        public final boolean directory;
        public final long size;
        public final long modified;

        private final FileTime modifiedTime;
        private final Object fileKey;

        private Entry(File file, BasicFileAttributes attributes) {
            this.file = file;
            this.directory = attributes.isDirectory();
            this.size = attributes.size();
            this.modifiedTime = attributes.lastModifiedTime();
            this.modified = modifiedTime.toMillis();
            this.fileKey = attributes.fileKey();
        }

        public String name() {
            return file.getName();
        }

        public String label() {
            return directory ? "[+] " + name() + "/" : name();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Entry && file.equals(((Entry) other).file)
                && directory == ((Entry) other).directory;
        }

        @Override
        public int hashCode() {
            return file.hashCode() * 31 + Boolean.hashCode(directory);
        }
    }
}
