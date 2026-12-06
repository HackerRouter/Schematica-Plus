package com.github.lunatrius.schematica.update;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class UpdateManagerTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    private static final String RELEASE_JSON = "[{\"tag_name\":\"1.0.0-beta.6\",\"name\":\"1.0.0-beta.6\","
        + "\"body\":\"Fixes\",\"html_url\":\"https://example.invalid/r\",\"draft\":false,\"prerelease\":false,"
        + "\"assets\":[{\"name\":\"schematica_plus-1.0.0-beta.6.jar\",\"size\":128,\"browser_download_url\":\"https://example.invalid/b6.jar\"}]}]";

    @Test public void tracksPromptDismissIgnoreDownloadAndShutdownApply() throws Exception {
        File modsDir = temporary.newFolder("mods");
        File updatesDir = temporary.newFolder("updates");
        File currentJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        Files.write(currentJar.toPath(), new byte[] {1});

        AtomicReference<String> ignored = new AtomicReference<>("");
        AtomicBoolean shutdownCalled = new AtomicBoolean(false);
        AtomicReference<File[]> scheduled = new AtomicReference<>();

        UpdateManager.Transport transport = new UpdateManager.Transport() {
            @Override
            public String fetchReleasesJson() {
                return RELEASE_JSON;
            }

            @Override
            public void download(UpdateRelease release, File destination, AtomicBoolean cancelled,
                UpdateHttpClient.ProgressListener listener) throws IOException {
                Files.createDirectories(destination.toPath().getParent());
                Files.write(destination.toPath(), new byte[] {1, 2, 3});
                if (listener != null) listener.onProgress(3L, 3L, false);
            }
        };

        UpdateManager manager = new UpdateManager(
            transport,
            () -> currentJar,
            (dir, oldJar, stagedJar, targetJar) -> scheduled.set(new File[] {dir, oldJar, stagedJar, targetJar}),
            () -> "1.0.0-beta.5",
            () -> "auto",
            ignored::get,
            ignored::set,
            () -> updatesDir,
            () -> shutdownCalled.set(true),
            false);

        manager.checkForUpdates(false);
        waitUntil(() -> manager.state() == UpdateManager.State.UPDATE_AVAILABLE);
        assertTrue(manager.shouldAutoPrompt());
        assertTrue(manager.hasBadge());

        manager.dismissForSession();
        assertFalse(manager.shouldAutoPrompt());
        assertTrue(manager.hasBadge());

        manager.ignoreAvailableVersion();
        assertEquals("1.0.0-beta.6", ignored.get());
        assertFalse(manager.shouldAutoPrompt());
        assertFalse(manager.hasBadge());

        ignored.set("");
        assertTrue(manager.hasBadge());

        manager.startDownload();
        waitUntil(() -> manager.state() == UpdateManager.State.READY_TO_APPLY);
        assertTrue(manager.shouldAutoPrompt());
        assertTrue(manager.hasBadge());

        manager.deferApplyUntilExit();
        assertFalse(manager.shouldAutoPrompt());
        assertTrue(manager.hasBadge());

        manager.applyNowAndShutdown();
        assertTrue(shutdownCalled.get());

        manager.launchScheduledUpdateOnExit();
        File[] launched = scheduled.get();
        assertNotNull(launched);
        assertEquals(updatesDir, launched[0]);
        assertEquals(currentJar, launched[1]);
        assertEquals(new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar"), launched[2]);
        assertEquals(new File(modsDir, "schematica_plus-1.0.0-beta.6.jar"), launched[3]);
    }

    @Test public void failsGracefullyOutsidePackagedJar() throws Exception {
        File updatesDir = temporary.newFolder("updates");
        UpdateManager manager = new UpdateManager(
            new UpdateManager.Transport() {
                @Override public String fetchReleasesJson() { return RELEASE_JSON; }
                @Override public void download(UpdateRelease release, File destination, AtomicBoolean cancelled,
                    UpdateHttpClient.ProgressListener listener) {}
            },
            () -> null,
            (dir, oldJar, stagedJar, targetJar) -> {},
            () -> "1.0.0-beta.5",
            () -> "auto",
            () -> "",
            value -> {},
            () -> updatesDir,
            () -> {},
            false);

        manager.checkForUpdates(false);
        waitUntil(() -> manager.state() == UpdateManager.State.UPDATE_AVAILABLE);
        AtomicInteger callbackCount = new AtomicInteger();
        assertFalse(manager.startDownload(callbackCount::incrementAndGet));
        assertEquals(0, callbackCount.get());
        assertEquals(UpdateManager.State.FAILED, manager.state());
        assertTrue(manager.errorMessage().contains("packaged mod JAR"));
    }

    @Test public void tracksChannelChangesAndLaunchesApplicatorOnlyOnce() throws Exception {
        File modsDir = temporary.newFolder("mods_channel");
        File updatesDir = temporary.newFolder("updates_channel");
        File currentJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        Files.write(currentJar.toPath(), new byte[] {1});
        AtomicReference<String> channel = new AtomicReference<>("prerelease");
        AtomicInteger launchCount = new AtomicInteger();

        UpdateManager manager = new UpdateManager(
            new UpdateManager.Transport() {
                @Override public String fetchReleasesJson() { return RELEASE_JSON; }
                @Override public void download(UpdateRelease release, File destination, AtomicBoolean cancelled,
                    UpdateHttpClient.ProgressListener listener) throws IOException {
                    Files.createDirectories(destination.toPath().getParent());
                    Files.write(destination.toPath(), new byte[] {1, 2, 3});
                }
            },
            () -> currentJar,
            (dir, oldJar, stagedJar, targetJar) -> launchCount.incrementAndGet(),
            () -> "1.0.0-beta.5",
            channel::get,
            () -> "",
            value -> {},
            () -> updatesDir,
            () -> {},
            false);

        manager.checkForUpdates(false);
        waitUntil(() -> manager.state() == UpdateManager.State.UPDATE_AVAILABLE);
        assertFalse(manager.hasChannelChanged());

        channel.set("stable");
        assertTrue(manager.hasChannelChanged());
        assertTrue(manager.resetIfChannelChanged());
        assertEquals(UpdateManager.State.IDLE, manager.state());
        assertNull(manager.availableRelease());
        assertFalse(manager.hasChannelChanged());

        manager.checkForUpdates(false);
        waitUntil(() -> manager.state() == UpdateManager.State.UPDATE_AVAILABLE);
        assertTrue(manager.startDownload(null));
        waitUntil(() -> manager.state() == UpdateManager.State.READY_TO_APPLY);

        manager.launchScheduledUpdateOnExit();
        manager.launchScheduledUpdateOnExit();
        assertEquals(1, launchCount.get());
    }

    @Test public void cancellationDuringIoExceptionReturnsToUpdateAvailable() throws Exception {
        File modsDir = temporary.newFolder("mods_cancel");
        File updatesDir = temporary.newFolder("updates_cancel");
        File currentJar = new File(modsDir, "schematica_plus-1.0.0-beta.5.jar");
        Files.write(currentJar.toPath(), new byte[] {1});

        UpdateManager manager = new UpdateManager(
            new UpdateManager.Transport() {
                @Override public String fetchReleasesJson() { return RELEASE_JSON; }
                @Override public void download(UpdateRelease release, File destination, AtomicBoolean cancelled,
                    UpdateHttpClient.ProgressListener listener) throws IOException {
                    Files.createDirectories(destination.toPath().getParent());
                    Files.write(destination.toPath(), new byte[] {1});
                    cancelled.set(true);
                    throw new IOException("socket closed after cancel");
                }
            },
            () -> currentJar,
            (dir, oldJar, stagedJar, targetJar) -> {},
            () -> "1.0.0-beta.5",
            () -> "auto",
            () -> "",
            value -> {},
            () -> updatesDir,
            () -> {},
            false);

        manager.checkForUpdates(false);
        waitUntil(() -> manager.state() == UpdateManager.State.UPDATE_AVAILABLE);
        AtomicBoolean finished = new AtomicBoolean();
        assertTrue(manager.startDownload(() -> finished.set(true)));
        waitUntil(finished::get);
        assertEquals(UpdateManager.State.UPDATE_AVAILABLE, manager.state());
        assertNull(manager.errorMessage());
        assertFalse(new File(updatesDir, "schematica_plus-1.0.0-beta.6.jar").exists());
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + 5000000000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) throw new AssertionError("Timed out waiting for condition");
            Thread.sleep(20L);
        }
    }
}
