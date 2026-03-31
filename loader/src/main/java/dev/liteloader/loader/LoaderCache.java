package dev.liteloader.loader;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

final class LoaderCache {
    private LoaderCache() {
    }

    static PreparedPayload prepare(LoaderManifest manifest, LoaderHttpClient httpClient) throws IOException, InterruptedException {
        Path cacheDir = FabricLoader.getInstance().getGameDir().resolve(".1iteloader").resolve("cache");
        Files.createDirectories(cacheDir);

        Path payloadPath = prepareArtifact(cacheDir, manifest.artifact(), manifest.forceUpdate(), httpClient, manifest.normalizedVersion() + "-payload.jar");
        List<Path> dependencyPaths = new ArrayList<>();
        for (LoaderArtifact dependency : manifest.normalizedDependencies()) {
            dependencyPaths.add(prepareArtifact(cacheDir, dependency, manifest.forceUpdate(), httpClient, dependency.normalizedPath()));
        }

        LoaderPayloadMetadata metadata = LoaderMetadataReader.read(payloadPath);
        return new PreparedPayload(manifest, metadata, payloadPath, List.copyOf(dependencyPaths));
    }

    private static Path prepareArtifact(Path cacheDir, LoaderArtifact artifact, boolean forceUpdate, LoaderHttpClient httpClient, String fallbackName) throws IOException, InterruptedException {
        String fileName = safeFileName(artifact.normalizedPath(), fallbackName);
        Path artifactPath = cacheDir.resolve(fileName);
        if (!forceUpdate && Files.exists(artifactPath) && matchesSha256(artifactPath, artifact.sha256())) {
            return artifactPath;
        }

        byte[] payload = httpClient.downloadArtifact(artifact.url());
        String actualSha256 = sha256Hex(payload);
        if (!actualSha256.equalsIgnoreCase(artifact.sha256())) {
            throw new IOException("Artifact hash mismatch. expected=" + artifact.sha256() + " actual=" + actualSha256);
        }

        Files.createDirectories(artifactPath.getParent());
        Files.write(artifactPath, payload);
        return artifactPath;
    }

    private static String safeFileName(String rawPath, String fallbackName) {
        String selected = (rawPath == null || rawPath.isBlank()) ? fallbackName : rawPath;
        return selected.replace("..", "_").replace('\\', '/');
    }

    private static boolean matchesSha256(Path path, String expectedSha256) throws IOException {
        return sha256Hex(Files.readAllBytes(path)).equalsIgnoreCase(expectedSha256);
    }

    static String sha256Hex(byte[] data) throws IOException {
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
}
