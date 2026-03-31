package dev.liteloader.loader;

import java.util.List;

public record LoaderPayloadMetadata(
        String modId,
        String accessWidener,
        List<String> mixinConfigs,
        List<LoaderEntrypointSpec> preLaunchEntrypoints,
        List<LoaderEntrypointSpec> mainEntrypoints,
        List<LoaderEntrypointSpec> clientEntrypoints
) {
    public String normalizedAccessWidener() {
        return accessWidener == null || accessWidener.isBlank() ? null : accessWidener;
    }

    public List<String> normalizedMixinConfigs() {
        return mixinConfigs == null ? List.of() : mixinConfigs;
    }

    public List<LoaderEntrypointSpec> normalizedPreLaunchEntrypoints() {
        return preLaunchEntrypoints == null ? List.of() : preLaunchEntrypoints;
    }

    public List<LoaderEntrypointSpec> normalizedMainEntrypoints() {
        return mainEntrypoints == null ? List.of() : mainEntrypoints;
    }

    public List<LoaderEntrypointSpec> normalizedClientEntrypoints() {
        return clientEntrypoints == null ? List.of() : clientEntrypoints;
    }
}
