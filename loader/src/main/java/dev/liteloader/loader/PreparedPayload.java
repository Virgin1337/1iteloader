package dev.liteloader.loader;

import java.nio.file.Path;
import java.util.List;

public record PreparedPayload(LoaderManifest manifest, LoaderPayloadMetadata metadata, Path artifactPath, List<Path> dependencyPaths) {
}
