package com.github.lunatrius.schematica.update;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.CodeSource;
import java.util.Locale;

import com.github.lunatrius.schematica.SchematicaPlus;
import com.github.lunatrius.schematica.reference.Reference;
import com.github.lunatrius.schematica.util.FileUtils;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;

public final class ModJarLocator {

    private ModJarLocator() {}

    public static File locateCurrentModJar() {
        try {
            Loader loader = Loader.instance();
            if (loader != null) {
                ModContainer container = loader.getIndexedModList().get(Reference.MODID);
                if (container != null && isPackagedJar(container.getSource())) {
                    return container.getSource();
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            CodeSource source = SchematicaPlus.class.getProtectionDomain().getCodeSource();
            URL location = source == null ? null : source.getLocation();
            File file = resolveCodeSourceLocation(location);
            if (isPackagedJar(file)) return file;
        } catch (SecurityException ignored) {
        }
        return null;
    }

    static File resolveCodeSourceLocation(URL location) {
        if (location == null) return null;
        try {
            String protocol = location.getProtocol();
            if ("file".equalsIgnoreCase(protocol)) {
                return new File(location.toURI());
            }
            if ("jar".equalsIgnoreCase(protocol)) {
                String spec = location.getPath();
                int separator = spec.indexOf("!/");
                if (separator > 0) {
                    URI inner = new URI(spec.substring(0, separator));
                    if ("file".equalsIgnoreCase(inner.getScheme())) {
                        return new File(inner);
                    }
                }
            }
        } catch (URISyntaxException | IllegalArgumentException ignored) {
        }
        return null;
    }

    public static boolean isPackagedJar(File file) {
        return file != null && file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".jar");
    }

    public static File resolveTargetJar(File currentJar, String assetName) {
        if (currentJar == null || currentJar.getParentFile() == null || assetName == null) return null;
        String safeName = assetName.trim();
        if (safeName.isEmpty() || safeName.equals(".") || safeName.equals("..")
            || safeName.indexOf('/') >= 0 || safeName.indexOf('\\') >= 0
            || safeName.indexOf(':') >= 0 || safeName.indexOf('\0') >= 0
            || FileUtils.isReservedName(safeName)
            || !safeName.toLowerCase(Locale.ROOT).endsWith(".jar")) {
            return null;
        }
        return new File(currentJar.getParentFile(), safeName);
    }
}
