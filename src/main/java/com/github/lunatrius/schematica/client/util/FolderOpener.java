package com.github.lunatrius.schematica.client.util;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

import net.minecraft.util.Util;

import com.github.lunatrius.schematica.reference.Reference;

import org.lwjgl.Sys;

public final class FolderOpener {
    private FolderOpener() {}

    public static void open(File directory) {
        if (directory == null) return;
        Thread thread = new Thread(() -> openDirectory(directory), "Schematica Plus folder opener");
        thread.setDaemon(true);
        thread.start();
    }

    private static void openDirectory(File directory) {
        String path = directory.getAbsolutePath();
        Util.EnumOS os = Util.getOSType();
        if (launchSystemFileManager(os, path)) return;
        if (os != Util.EnumOS.OSX && openWithDesktop(directory, path)) return;
        try {
            Sys.openURL(directory.toURI().toString());
        } catch (RuntimeException error) {
            Reference.logger.error("Could not open {}", path, error);
        }
    }

    private static boolean launchSystemFileManager(Util.EnumOS os, String path) {
        String[] command;
        boolean ignoreExitCode = false;
        switch (os) {
            case OSX:
                command = new String[] {"/usr/bin/open", path};
                break;
            case WINDOWS:
                command = new String[] {"explorer.exe", path};
                ignoreExitCode = true;
                break;
            default:
                command = new String[] {"xdg-open", path};
                break;
        }
        try {
            File nullSink = os == Util.EnumOS.WINDOWS ? new File("NUL") : new File("/dev/null");
            Process process = new ProcessBuilder(command)
                .redirectInput(nullSink)
                .redirectOutput(nullSink)
                .redirectError(nullSink)
                .start();
            if (ignoreExitCode) return true;
            return !process.waitFor(5, TimeUnit.SECONDS) || process.exitValue() == 0;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException | RuntimeException error) {
            Reference.logger.debug("Could not open {} via {}", path, command[0], error);
            return false;
        }
    }

    private static boolean openWithDesktop(File directory, String path) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(directory);
                return true;
            }
        } catch (Exception error) {
            Reference.logger.debug("Could not open {} via Desktop", path, error);
        }
        return false;
    }
}
