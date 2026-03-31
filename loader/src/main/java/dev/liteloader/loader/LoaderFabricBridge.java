package dev.liteloader.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class LoaderFabricBridge {
    private LoaderFabricBridge() {
    }

    static void addToClasspath(Path artifactPath) throws ReflectiveOperationException {
        Class<?> launcherBaseClass = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncherBase");
        Object launcher = launcherBaseClass.getMethod("getLauncher").invoke(null);
        Class<?> launcherClass = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncher");
        launcherClass.getMethod("addToClassPath", Path.class, String[].class)
                .invoke(launcher, artifactPath, new String[0]);
    }

    static void registerMixinConfigurations(LoaderPayloadMetadata metadata) throws ReflectiveOperationException {
        Class<?> mixinsClass = Class.forName("org.spongepowered.asm.mixin.Mixins");
        for (String config : metadata.normalizedMixinConfigs()) {
            if (config == null || config.isBlank()) {
                continue;
            }
            mixinsClass.getMethod("addConfiguration", String.class).invoke(null, config);
        }
    }

    static void applyAccessWidener(Path payloadPath, LoaderPayloadMetadata metadata) throws ReflectiveOperationException, IOException {
        String accessWidenerPath = metadata.normalizedAccessWidener();
        if (accessWidenerPath == null) {
            return;
        }

        byte[] bytes = readZipEntry(payloadPath, accessWidenerPath);
        if (bytes == null) {
            return;
        }

        Class<?> fabricLoaderImplClass = Class.forName("net.fabricmc.loader.impl.FabricLoaderImpl");
        Object fabricLoader = fabricLoaderImplClass.getField("INSTANCE").get(null);
        Object accessWidener = fabricLoaderImplClass.getMethod("getAccessWidener").invoke(fabricLoader);

        Class<?> readerClass = Class.forName("net.fabricmc.loader.impl.lib.accesswidener.AccessWidenerReader");
        Object reader = readerClass.getConstructor(Class.forName("net.fabricmc.loader.impl.lib.accesswidener.AccessWidenerVisitor"))
                .newInstance(accessWidener);

        readerClass.getMethod("read", byte[].class).invoke(reader, bytes);
    }

    private static byte[] readZipEntry(Path payloadPath, String entryName) throws IOException {
        try (ZipFile zipFile = new ZipFile(payloadPath.toFile())) {
            ZipEntry entry = zipFile.getEntry(entryName);
            if (entry == null || entry.isDirectory()) {
                return null;
            }

            try (InputStream inputStream = zipFile.getInputStream(entry)) {
                return inputStream.readAllBytes();
            }
        }
    }
}
