package dev.liteloader.patcher;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class Main {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FABRIC_MOD_JSON = "fabric.mod.json";
    private static final String PAYLOAD_METADATA_JSON = "1iteloader.payload.json";

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        Arguments arguments = Arguments.parse(args);
        Path inputJar = arguments.input().toAbsolutePath().normalize();
        Path outputDir = arguments.outputDir().toAbsolutePath().normalize();
        String baseUrl = trimTrailingSlash(arguments.baseUrl());

        Files.createDirectories(outputDir);
        Files.createDirectories(outputDir.resolve("libs"));

        SourceMod sourceMod = readSourceMod(inputJar);
        Path payloadPath = outputDir.resolve("payload.jar");
        writePayloadJar(inputJar, payloadPath, sourceMod.payloadMetadata());

        List<BackendArtifact> dependencies = extractDependencies(inputJar, sourceMod.nestedJarPaths(), outputDir.resolve("libs"), baseUrl);
        BackendArtifact payload = new BackendArtifact(
                "payload.jar",
                baseUrl + "/payload.jar",
                sha256Hex(Files.readAllBytes(payloadPath))
        );

        BackendManifest manifest = new BackendManifest(
                sourceMod.version(),
                false,
                payload,
                dependencies
        );

        Files.writeString(outputDir.resolve("manifest.json"), GSON.toJson(manifest), StandardCharsets.UTF_8);
    }

    private static SourceMod readSourceMod(Path inputJar) throws IOException {
        try (ZipFile zipFile = new ZipFile(inputJar.toFile())) {
            ZipEntry fabricModEntry = zipFile.getEntry(FABRIC_MOD_JSON);
            if (fabricModEntry == null) {
                throw new IOException("Missing fabric.mod.json in " + inputJar);
            }

            JsonObject fabricMod;
            try (Reader reader = new InputStreamReader(zipFile.getInputStream(fabricModEntry), StandardCharsets.UTF_8)) {
                fabricMod = JsonParser.parseReader(reader).getAsJsonObject();
            }

            String modId = stringValue(fabricMod, "id", inputJar.getFileName().toString());
            String version = stringValue(fabricMod, "version", "dev");
            String accessWidener = stringValue(fabricMod, "accessWidener", null);
            List<String> mixinConfigs = extractMixins(fabricMod);
            List<PayloadEntrypoint> preLaunchEntrypoints = extractEntrypoints(fabricMod, "preLaunch");
            List<PayloadEntrypoint> mainEntrypoints = extractEntrypoints(fabricMod, "main");
            List<PayloadEntrypoint> clientEntrypoints = extractEntrypoints(fabricMod, "client");
            List<String> nestedJarPaths = extractNestedJarPaths(fabricMod);

            PayloadMetadata payloadMetadata = new PayloadMetadata(modId, accessWidener, mixinConfigs, preLaunchEntrypoints, mainEntrypoints, clientEntrypoints);
            return new SourceMod(version, payloadMetadata, nestedJarPaths);
        }
    }

    private static void writePayloadJar(Path inputJar, Path outputJar, PayloadMetadata payloadMetadata) throws IOException {
        byte[] metadataBytes = GSON.toJson(payloadMetadata).getBytes(StandardCharsets.UTF_8);

        try (ZipFile zipFile = new ZipFile(inputJar.toFile());
             ZipOutputStream outputStream = new ZipOutputStream(Files.newOutputStream(outputJar))) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            byte[] buffer = new byte[8192];

            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (skipEntry(entry.getName())) {
                    continue;
                }

                ZipEntry copiedEntry = new ZipEntry(entry.getName());
                copiedEntry.setTime(entry.getTime());
                outputStream.putNextEntry(copiedEntry);
                if (!entry.isDirectory()) {
                    try (var inputStream = zipFile.getInputStream(entry)) {
                        int read;
                        while ((read = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, read);
                        }
                    }
                }
                outputStream.closeEntry();
            }

            outputStream.putNextEntry(new ZipEntry(PAYLOAD_METADATA_JSON));
            outputStream.write(metadataBytes);
            outputStream.closeEntry();
        }
    }

    private static List<BackendArtifact> extractDependencies(Path inputJar, List<String> nestedJarPaths, Path libsDir, String baseUrl) throws IOException {
        List<BackendArtifact> dependencies = new ArrayList<>();
        if (nestedJarPaths.isEmpty()) {
            return dependencies;
        }

        try (ZipFile zipFile = new ZipFile(inputJar.toFile())) {
            Set<String> seenNames = new LinkedHashSet<>();
            byte[] buffer = new byte[8192];

            for (String nestedJarPath : nestedJarPaths) {
                ZipEntry entry = zipFile.getEntry(nestedJarPath);
                if (entry == null || entry.isDirectory()) {
                    continue;
                }

                String fileName = uniqueFileName(seenNames, Path.of(nestedJarPath).getFileName().toString());
                Path target = libsDir.resolve(fileName);
                try (var inputStream = zipFile.getInputStream(entry);
                     var outputStream = Files.newOutputStream(target)) {
                    int read;
                    while ((read = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, read);
                    }
                }

                dependencies.add(new BackendArtifact(
                        "libs/" + fileName,
                        baseUrl + "/libs/" + fileName,
                        sha256Hex(Files.readAllBytes(target))
                ));
            }
        }

        return dependencies;
    }

    private static List<String> extractMixins(JsonObject fabricMod) {
        LinkedHashSet<String> mixins = new LinkedHashSet<>();
        JsonElement mixinsElement = fabricMod.get("mixins");
        if (mixinsElement == null) {
            return List.of();
        }

        if (mixinsElement.isJsonArray()) {
            for (JsonElement element : mixinsElement.getAsJsonArray()) {
                collectMixinValue(mixins, element);
            }
        } else {
            collectMixinValue(mixins, mixinsElement);
        }

        return List.copyOf(mixins);
    }

    private static void collectMixinValue(Set<String> mixins, JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonPrimitive()) {
            mixins.add(element.getAsString());
            return;
        }
        if (element.isJsonObject()) {
            JsonElement config = element.getAsJsonObject().get("config");
            if (config != null && config.isJsonPrimitive()) {
                mixins.add(config.getAsString());
            }
        }
    }

    private static List<PayloadEntrypoint> extractEntrypoints(JsonObject fabricMod, String key) {
        JsonObject entrypoints = objectValue(fabricMod, "entrypoints");
        if (entrypoints == null) {
            return List.of();
        }

        JsonElement rawEntrypoint = entrypoints.get(key);
        if (rawEntrypoint == null) {
            return List.of();
        }

        List<PayloadEntrypoint> resolved = new ArrayList<>();
        if (rawEntrypoint.isJsonArray()) {
            for (JsonElement element : rawEntrypoint.getAsJsonArray()) {
                addEntrypoint(resolved, element);
            }
        } else {
            addEntrypoint(resolved, rawEntrypoint);
        }
        return List.copyOf(resolved);
    }

    private static void addEntrypoint(List<PayloadEntrypoint> resolved, JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonPrimitive()) {
            resolved.add(new PayloadEntrypoint("default", element.getAsString()));
            return;
        }
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            String adapter = stringValue(object, "adapter", "default");
            String value = stringValue(object, "value", null);
            if (value != null && !value.isBlank()) {
                resolved.add(new PayloadEntrypoint(adapter, value));
            }
        }
    }

    private static List<String> extractNestedJarPaths(JsonObject fabricMod) {
        JsonArray jars = arrayValue(fabricMod, "jars");
        if (jars == null) {
            return List.of();
        }

        List<String> paths = new ArrayList<>();
        for (JsonElement jarElement : jars) {
            if (!jarElement.isJsonObject()) {
                continue;
            }
            String file = stringValue(jarElement.getAsJsonObject(), "file", null);
            if (file != null && !file.isBlank()) {
                paths.add(file);
            }
        }
        return List.copyOf(paths);
    }

    private static boolean skipEntry(String name) {
        if (name.equals(PAYLOAD_METADATA_JSON)) {
            return true;
        }
        if (!name.startsWith("META-INF/")) {
            return false;
        }
        return name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA");
    }

    private static String uniqueFileName(Set<String> seenNames, String originalName) {
        if (seenNames.add(originalName)) {
            return originalName;
        }

        int dot = originalName.lastIndexOf('.');
        String base = dot == -1 ? originalName : originalName.substring(0, dot);
        String extension = dot == -1 ? "" : originalName.substring(dot);
        int index = 2;
        while (true) {
            String candidate = base + "-" + index + extension;
            if (seenNames.add(candidate)) {
                return candidate;
            }
            index++;
        }
    }

    private static String stringValue(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        return element.getAsString();
    }

    private static JsonObject objectValue(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static JsonArray arrayValue(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
    }

    private static String trimTrailingSlash(String value) {
        String result = value;
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String sha256Hex(byte[] data) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                builder.append(Character.forDigit((b >> 4) & 0xF, 16));
                builder.append(Character.forDigit(b & 0xF, 16));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IOException("SHA-256 is not available.", exception);
        }
    }

    private record Arguments(Path input, Path outputDir, String baseUrl) {
        static Arguments parse(String[] args) {
            Map<String, String> values = new LinkedHashMap<>();
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if (!arg.startsWith("--") || i + 1 >= args.length) {
                    continue;
                }
                values.put(arg.substring(2), args[++i]);
            }

            String input = values.get("input");
            String outputDir = values.get("output-dir");
            String baseUrl = values.getOrDefault("base-url", "http://127.0.0.1:8000/api/loader/artifact");

            if (input == null || outputDir == null) {
                throw new IllegalArgumentException("Usage: patcher --input <mod.jar> --output-dir <dir> [--base-url <url>]");
            }

            return new Arguments(Path.of(input), Path.of(outputDir), baseUrl);
        }
    }

    private record SourceMod(String version, PayloadMetadata payloadMetadata, List<String> nestedJarPaths) {
    }

    private record PayloadMetadata(
            String modId,
            String accessWidener,
            List<String> mixinConfigs,
            List<PayloadEntrypoint> preLaunchEntrypoints,
            List<PayloadEntrypoint> mainEntrypoints,
            List<PayloadEntrypoint> clientEntrypoints
    ) {
    }

    private record PayloadEntrypoint(String type, String value) {
    }

    private record BackendManifest(String version, boolean forceUpdate, BackendArtifact artifact, List<BackendArtifact> dependencies) {
    }

    private record BackendArtifact(String path, String url, String sha256) {
    }
}
