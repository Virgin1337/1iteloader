package dev.liteloader.loader;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.nio.file.Path;

public final class LoaderPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        LoaderHttpClient httpClient = new LoaderHttpClient();

        try {
            LoaderManifest manifest = httpClient.fetchManifest(LoaderConfig.manifestUrl());
            PreparedPayload prepared = LoaderCache.prepare(manifest, httpClient);

            LoaderFabricBridge.applyAccessWidener(prepared.artifactPath(), prepared.metadata());

            for (Path dependencyPath : prepared.dependencyPaths()) {
                LoaderFabricBridge.addToClasspath(dependencyPath);
            }

            System.setProperty(LoaderConfig.PAYLOAD_PATH_PROPERTY, prepared.artifactPath().toAbsolutePath().toString());
            LoaderFabricBridge.addToClasspath(prepared.artifactPath());
            LoaderFabricBridge.registerMixinConfigurations(prepared.metadata());
            LoaderEntrypointInvoker.invokePreLaunch(prepared.metadata());
            LoaderRuntime.storePrepared(prepared);
        } catch (Throwable throwable) {
            LoaderRuntime.storeError(throwable);
        }
    }
}
