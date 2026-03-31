package dev.liteloader.loader;

import net.fabricmc.api.ClientModInitializer;

public final class LoaderModInitializer implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!LoaderRuntime.isPrepared()) {
            return;
        }

        try {
            PreparedPayload prepared = LoaderRuntime.preparedPayload();
            LoaderEntrypointInvoker.invokeMain(prepared.metadata());
            LoaderEntrypointInvoker.invokeClient(prepared.metadata());
        } catch (Throwable ignored) {
        }
    }
}
