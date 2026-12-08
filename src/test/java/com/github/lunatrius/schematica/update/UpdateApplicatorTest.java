package com.github.lunatrius.schematica.update;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class UpdateApplicatorTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    private static void writeValidJar(File target, String marker) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(target))) {
            out.putNextEntry(new ZipEntry("mcmod.info"));
            out.write(marker.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
    }

    @Test public void detachedSubprocessDeletesOldJarAndInstallsNewJar() throws Exception {
        File modsDir = temporary.newFolder("mods");
        File updatesDir = temporary.newFolder("updates");
        File oldJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File targetJar = new File(modsDir, "schematica_plus-1.0.0-beta.6.jar");
        writeValidJar(oldJar, "old");
        writeValidJar(stagedJar, "new-release-content");
        byte[] expectedBytes = Files.readAllBytes(stagedJar.toPath());

        Process process = UpdateApplicatorLauncher.launch(updatesDir, oldJar, stagedJar, targetJar, 10000L);
        assertTrue("applicator process should complete in time", process.waitFor(15, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue());
        assertFalse(oldJar.exists());
        assertFalse(stagedJar.exists());
        assertTrue(targetJar.isFile());
        assertArrayEquals(expectedBytes, Files.readAllBytes(targetJar.toPath()));

        File logFile = new File(updatesDir, "last_update.log");
        assertTrue(logFile.isFile());
        String log = new String(Files.readAllBytes(logFile.toPath()), StandardCharsets.UTF_8);
        assertTrue(log, log.contains("Applied Schematica Plus update"));
    }

    @Test public void preservesOldJarWhenStagedArchiveIsCorrupt() throws Exception {
        File modsDir = temporary.newFolder("mods");
        File updatesDir = temporary.newFolder("updates");
        File oldJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File targetJar = new File(modsDir, "schematica_plus-1.0.0-beta.6.jar");
        File logFile = new File(updatesDir, "last_update.log");
        writeValidJar(oldJar, "old");
        Files.write(stagedJar.toPath(), "not-a-zip".getBytes(StandardCharsets.UTF_8));

        int exit = UpdateApplicatorMain.apply(oldJar.toPath(), stagedJar.toPath(), targetJar.toPath(), logFile.toPath(), 1000L);
        assertEquals(1, exit);
        assertTrue(oldJar.isFile());
        assertFalse(targetJar.exists());
    }

    @Test public void keepsOldJarWhenNewJarCannotBeInstalled() throws Exception {
        File modsDir = temporary.newFolder("mods");
        File updatesDir = temporary.newFolder("updates");
        File oldJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File targetJar = new File(modsDir, "schematica_plus-1.0.0-beta.6.jar");
        File logFile = new File(updatesDir, "last_update.log");
        writeValidJar(oldJar, "old");
        writeValidJar(stagedJar, "new");
        assertTrue(targetJar.mkdir());
        Files.write(new File(targetJar, "blocker").toPath(), new byte[] {1});

        int exit = UpdateApplicatorMain.apply(oldJar.toPath(), stagedJar.toPath(), targetJar.toPath(), logFile.toPath(), 1000L);
        assertEquals(1, exit);
        assertTrue(oldJar.isFile());
        assertTrue(stagedJar.isFile());
        File[] leftovers = modsDir.listFiles((dir, name) -> name.endsWith(".tmp"));
        assertNotNull(leftovers);
        assertEquals(0, leftovers.length);
    }

    @Test public void replacesJarInPlaceWhenTargetMatchesOldJar() throws Exception {
        File modsDir = temporary.newFolder("mods");
        File updatesDir = temporary.newFolder("updates");
        File oldJar = new File(modsDir, "schematica_plus.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File logFile = new File(updatesDir, "last_update.log");
        writeValidJar(oldJar, "old");
        writeValidJar(stagedJar, "new-in-place");
        byte[] expectedBytes = Files.readAllBytes(stagedJar.toPath());

        int exit = UpdateApplicatorMain.apply(oldJar.toPath(), stagedJar.toPath(), oldJar.toPath(), logFile.toPath(), 1000L);
        assertEquals(0, exit);
        assertArrayEquals(expectedBytes, Files.readAllBytes(oldJar.toPath()));
        assertFalse(stagedJar.exists());
    }

    @Test public void cleansOnlyStaleHelperAndPartFiles() throws Exception {
        File updatesDir = temporary.newFolder("updates");
        File helper = new File(updatesDir, "applicator-12345.jar");
        File partial = new File(updatesDir, "schematica_plus-1.0.0.jar.part");
        File active = new File(updatesDir, "schematica_plus-1.0.0.jar");
        Files.write(helper.toPath(), new byte[] {1});
        Files.write(partial.toPath(), new byte[] {2});
        Files.write(active.toPath(), new byte[] {3});

        UpdateApplicatorLauncher.cleanupStaleFiles(updatesDir, active);
        assertFalse(helper.exists());
        assertFalse(partial.exists());
        assertTrue(active.isFile());
    }

    @Test public void appliesUpdateInlineOnUnixWithoutRaceCondition() throws Exception {
        if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) return;
        File modsDir = temporary.newFolder("mods_inline");
        File updatesDir = temporary.newFolder("updates_inline");
        File oldJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0.jar");
        File targetJar = new File(modsDir, "schematica_plus-1.0.0.jar");
        writeValidJar(oldJar, "old");
        writeValidJar(stagedJar, "inline-new");
        byte[] expectedBytes = Files.readAllBytes(stagedJar.toPath());

        UpdateApplicatorLauncher.applyOnExit(updatesDir, oldJar, stagedJar, targetJar, 5000L);
        assertFalse(oldJar.exists());
        assertFalse(stagedJar.exists());
        assertTrue(targetJar.isFile());
        assertArrayEquals(expectedBytes, Files.readAllBytes(targetJar.toPath()));
        assertNull(UpdateApplicatorLauncher.readLastFailureMessage(updatesDir));
    }

    @Test public void preservesOldJarWhenTargetDirectoryPreparationFails() throws Exception {
        File modsDir = temporary.newFolder("mods_fail");
        File updatesDir = temporary.newFolder("updates_fail");
        File oldJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File blockedParent = new File(temporary.getRoot(), "blocked_parent_file");
        Files.write(blockedParent.toPath(), new byte[] {1});
        File targetJar = new File(blockedParent, "schematica_plus-1.0.0-beta.6.jar");
        File logFile = new File(updatesDir, "last_update.log");
        writeValidJar(oldJar, "old-must-survive");
        writeValidJar(stagedJar, "new-content");
        byte[] oldBytes = Files.readAllBytes(oldJar.toPath());

        int exit = UpdateApplicatorMain.apply(oldJar.toPath(), stagedJar.toPath(), targetJar.toPath(), logFile.toPath(), 1000L);
        assertEquals(1, exit);
        assertTrue(oldJar.isFile());
        assertArrayEquals(oldBytes, Files.readAllBytes(oldJar.toPath()));
        assertTrue(stagedJar.isFile());
        String failure = UpdateApplicatorLauncher.readLastFailureMessage(updatesDir);
        assertNotNull(failure);
        assertTrue(failure, failure.contains("Failed to prepare staged update"));
    }

    @Test public void replacesJarInPlaceWhenOldAndTargetSharePath() throws Exception {
        File modsDir = temporary.newFolder("mods_same");
        File updatesDir = temporary.newFolder("updates_same");
        File jar = new File(modsDir, "schematica_plus-1.0.0.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0.jar");
        File logFile = new File(updatesDir, "last_update.log");
        writeValidJar(jar, "old");
        writeValidJar(stagedJar, "replacement-bytes");
        byte[] expectedBytes = Files.readAllBytes(stagedJar.toPath());

        int exit = UpdateApplicatorMain.apply(jar.toPath(), stagedJar.toPath(), jar.toPath(), logFile.toPath(), 2000L);
        assertEquals(0, exit);
        assertFalse(stagedJar.exists());
        assertTrue(jar.isFile());
        assertArrayEquals(expectedBytes, Files.readAllBytes(jar.toPath()));
    }

    @Test public void detachedSubprocessHandlesSpacesAndUnicodePaths() throws Exception {
        File modsDir = temporary.newFolder("mods with spaces \u00e9\u00fc");
        File updatesDir = temporary.newFolder("updates with spaces \u00e9\u00fc");
        File oldJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        File stagedJar = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File targetJar = new File(modsDir, "schematica_plus-1.0.0-beta.6.jar");
        writeValidJar(oldJar, "old");
        writeValidJar(stagedJar, "unicode-path-update");
        byte[] expectedBytes = Files.readAllBytes(stagedJar.toPath());

        Process process = UpdateApplicatorLauncher.launch(updatesDir, oldJar, stagedJar, targetJar, 10000L);
        assertTrue("applicator process should complete in time", process.waitFor(15, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue());
        assertFalse(oldJar.exists());
        assertFalse(stagedJar.exists());
        assertTrue(targetJar.isFile());
        assertArrayEquals(expectedBytes, Files.readAllBytes(targetJar.toPath()));
    }

    @Test public void cleansOrphanedStagedJarsTempTargetsAndPreservesActiveDownloadParts() throws Exception {
        File updatesDir = temporary.newFolder("updates_clean");
        File modsDir = temporary.newFolder("mods_clean");
        File active = new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar");
        File orphanStaged = new File(updatesDir, "schematica_plus-1.0.0-beta.4.jar");
        File part = new File(updatesDir, "schematica_plus-1.0.0-beta.7.jar.part");
        File helper = new File(updatesDir, "applicator-999.jar");
        File tmp = new File(updatesDir, "scratch.tmp");
        File staleModTemp = new File(modsDir, ".schematica_plus-update-123.tmp");
        File realModJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        Files.write(active.toPath(), new byte[] {1});
        Files.write(orphanStaged.toPath(), new byte[] {2});
        Files.write(part.toPath(), new byte[] {3});
        Files.write(helper.toPath(), new byte[] {4});
        Files.write(tmp.toPath(), new byte[] {5});
        Files.write(staleModTemp.toPath(), new byte[] {6});
        Files.write(realModJar.toPath(), new byte[] {7});

        UpdateApplicatorLauncher.cleanupStaleFiles(updatesDir, active, false);
        assertTrue(active.isFile());
        assertTrue(part.isFile());
        assertFalse(orphanStaged.exists());
        assertFalse(helper.exists());
        assertFalse(tmp.exists());

        UpdateApplicatorLauncher.cleanupStaleFiles(updatesDir, active, true);
        assertFalse(part.exists());

        UpdateApplicatorLauncher.cleanupStaleTempTargets(modsDir);
        assertFalse(staleModTemp.exists());
        assertTrue(realModJar.isFile());
    }

    @Test public void modJarLocatorValidatesAssetNamesAndCodeSourceUrls() throws Exception {
        File modsDir = temporary.newFolder("mods_locator");
        File currentJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        writeValidJar(currentJar, "jar");

        assertEquals(new File(modsDir, "schematica_plus-1.0.0.jar"),
            ModJarLocator.resolveTargetJar(currentJar, "schematica_plus-1.0.0.jar"));
        assertNull(ModJarLocator.resolveTargetJar(currentJar, "../evil.jar"));
        assertNull(ModJarLocator.resolveTargetJar(currentJar, "..\\evil.jar"));
        assertNull(ModJarLocator.resolveTargetJar(currentJar, "sub/evil.jar"));
        assertNull(ModJarLocator.resolveTargetJar(currentJar, "CON.jar"));
        assertNull(ModJarLocator.resolveTargetJar(currentJar, "bad:name.jar"));

        assertEquals(currentJar, ModJarLocator.resolveCodeSourceLocation(currentJar.toURI().toURL()));
        URL jarUrl = new URL("jar:" + currentJar.toURI().toURL() + "!/com/example/Test.class");
        assertEquals(currentJar, ModJarLocator.resolveCodeSourceLocation(jarUrl));
        assertNull(ModJarLocator.resolveCodeSourceLocation(new URL("file://server/share/mod.jar")));
    }
}
