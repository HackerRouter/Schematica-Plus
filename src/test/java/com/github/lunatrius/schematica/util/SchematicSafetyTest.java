package com.github.lunatrius.schematica.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class SchematicSafetyTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test public void rejectsEscapingNamesAndAcceptsUnicode() throws IOException {
        File directory = temporary.newFolder();
        for (String name : new String[] {"../other.schematic", "..\\other.schematic", "/absolute", "C:stream", "",
            "LoadedSchematics.json", "name.schematic.json"}) {
            assertThrows(IOException.class, () -> FileUtils.resolveSchematicFile(directory, name));
        }
        assertEquals(new File(directory, "建筑.schematic").getCanonicalFile(),
            FileUtils.resolveSchematicFile(directory, "建筑.schematic"));
        assertEquals(new File(directory, "建筑.SCHEMPLUS").getCanonicalFile(),
            FileUtils.resolveSchematicFile(directory, "建筑.SCHEMPLUS"));
    }

    @Test public void checksDimensionsBeforeNarrowingOrAllocating() {
        assertEquals(4096, SchematicLimits.volume(16, 16, 16));
        assertThrows(IllegalArgumentException.class, () -> SchematicLimits.dimension(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> SchematicLimits.volume(1024, 256, 1024));
        assertThrows(IllegalArgumentException.class, () -> SchematicLimits.volume(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> SchematicLimits.worldBounds(0, 255, 0, 1, 256, 1));
        SchematicLimits.worldBounds(-1, 0, -1, 0, 255, 0);
    }

    @Test public void displayPathsOutsideTheGameDirectoryStayAbsolute() throws IOException {
        File game = temporary.newFolder("game"), outside = temporary.newFolder("blueprints");
        assertEquals("schematics/a.schemplus", FileUtils.displayPath(game.toPath(), new File(game, "schematics/a.schemplus").toPath()));
        File elsewhere = new File(outside, "a.schemplus");
        assertEquals(elsewhere.getAbsolutePath().replace('\\', '/'), FileUtils.displayPath(game.toPath(), elsewhere.toPath()));
    }

    @Test public void findsEitherFormatAndHonorsExplicitDownloadNames() throws IOException {
        File directory = temporary.newFolder();
        File extended = new File(directory, "建筑.schemplus");
        Files.createFile(extended.toPath());
        assertEquals(extended.getCanonicalFile(), FileUtils.findSchematicFile(directory, "建筑", false));
        File standard = new File(directory, "建筑.schematic");
        Files.createFile(standard.toPath());
        assertEquals(standard.getCanonicalFile(), FileUtils.findSchematicFile(directory, "建筑", false));
        assertEquals(extended.getCanonicalFile(), FileUtils.findSchematicFile(directory, "建筑", true));
        File sponge = new File(directory, "Tower.schem");
        Files.createFile(sponge.toPath());
        assertEquals(sponge.getCanonicalFile(), FileUtils.findSchematicFile(directory, "Tower.schem", false));
        assertEquals(extended.getCanonicalFile(), FileUtils.findSchematicFile(directory, "建筑.schemplus", false));
        assertEquals(standard.getCanonicalFile(), FileUtils.findSchematicFile(directory, "建筑.schematic", true));
        for (String extension : new String[] {".litematic", ".nbt"}) {
            File file = new File(directory, "建筑" + extension);
            Files.createFile(file.toPath());
            assertEquals(file.getCanonicalFile(), FileUtils.findSchematicFile(directory, file.getName(), false));
            assertEquals(file.getCanonicalFile(), FileUtils.findSchematicFile(directory, file.getName(), true));
        }
        File onlyStandard = new File(directory, "other.schematic");
        Files.createFile(onlyStandard.toPath());
        assertEquals(onlyStandard.getCanonicalFile(), FileUtils.findSchematicFile(directory, "other", true));
    }

    @Test public void downloadFormatFallbackCannotEscapeItsDirectory() throws IOException {
        File directory = temporary.newFolder();
        for (String name : new String[] {"../outside", "..\\outside.schemplus", "C:outside", "/absolute.schematic"}) {
            assertThrows(IOException.class, () -> FileUtils.findSchematicFile(directory, name, false));
        }
    }

    @Test public void containsHandlesFilesystemRootsAndRejectsRootSelf() throws IOException {
        File directory = temporary.newFolder("contains_root");
        File child = new File(directory, "child.schematic");
        assertTrue(FileUtils.contains(directory, child));
        assertFalse(FileUtils.contains(directory, directory));
        assertFalse(FileUtils.contains(null, child));
        assertFalse(FileUtils.contains(directory, (File) null));

        File root = directory.getCanonicalFile();
        while (root.getParentFile() != null) root = root.getParentFile();
        assertTrue(FileUtils.contains(root, directory));
        assertFalse(FileUtils.contains(root, root));
    }

    @Test public void writeUtf8AtomicallyCreatesMissingParentDirectories() throws IOException {
        File nested = new File(new File(temporary.getRoot(), "fresh_dir/sub"), "state.json");
        FileUtils.writeUtf8Atomically(nested, "{\"ok\":true}");
        assertEquals("{\"ok\":true}", new String(Files.readAllBytes(nested.toPath()), java.nio.charset.StandardCharsets.UTF_8));
    }
}
