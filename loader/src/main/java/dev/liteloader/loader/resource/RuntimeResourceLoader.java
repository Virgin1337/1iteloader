package dev.liteloader.loader.resource;

import dev.liteloader.loader.LoaderConfig;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class RuntimeResourceLoader {
    private static final Map<String, byte[]> RESOURCE_CACHE = new HashMap<>();
    private static boolean initialized;

    private RuntimeResourceLoader() {
    }

    public static synchronized boolean ensureInitialized() {
        if (initialized) {
            return true;
        }

        Path payloadPath = getPayloadPath();
        if (payloadPath == null || !Files.isRegularFile(payloadPath)) {
            return false;
        }

        try (ZipFile zipFile = new ZipFile(payloadPath.toFile())) {
            var entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }

                String name = entry.getName();
                if (!name.startsWith("assets/")) {
                    continue;
                }

                try (InputStream inputStream = zipFile.getInputStream(entry)) {
                    RESOURCE_CACHE.put(name, readAllBytes(inputStream));
                }
            }
            initialized = true;
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    public static byte[] getResource(String path) {
        if (!ensureInitialized()) {
            return null;
        }
        return RESOURCE_CACHE.get(path);
    }

    public static boolean hasResource(String path) {
        return ensureInitialized() && RESOURCE_CACHE.containsKey(path);
    }

    public static Set<String> getResourcePaths() {
        if (!ensureInitialized()) {
            return Set.of();
        }
        return new HashSet<>(RESOURCE_CACHE.keySet());
    }

    public static Set<String> getNamespaces() {
        if (!ensureInitialized()) {
            return Set.of();
        }

        Set<String> namespaces = new HashSet<>();
        for (String path : RESOURCE_CACHE.keySet()) {
            String[] parts = path.split("/", 4);
            if (parts.length >= 3) {
                namespaces.add(parts[1]);
            }
        }
        return namespaces;
    }

    private static Path getPayloadPath() {
        String rawPath = System.getProperty(LoaderConfig.PAYLOAD_PATH_PROPERTY, "");
        if (rawPath.isBlank()) {
            return null;
        }
        return Path.of(rawPath);
    }

    private static byte[] readAllBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, read);
        }
        return outputStream.toByteArray();
    }
}
