package dev.liteloader.loader;

import java.util.List;

public record LoaderManifest(String version, LoaderArtifact artifact, List<LoaderArtifact> dependencies, boolean forceUpdate) {
    public String normalizedVersion() {
        return version == null || version.isBlank() ? "dev" : version;
    }

    public List<LoaderArtifact> normalizedDependencies() {
        return dependencies == null ? List.of() : dependencies;
    }
}
