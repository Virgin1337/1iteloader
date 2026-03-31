package dev.liteloader.loader;

public record LoaderArtifact(String path, String url, String sha256) {
    public String normalizedPath() {
        if (path == null || path.isBlank()) {
            return null;
        }
        return path.replace('\\', '/');
    }
}
