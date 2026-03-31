package dev.liteloader.loader;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

final class LoaderEntrypointInvoker {
    private LoaderEntrypointInvoker() {
    }

    static void invokePreLaunch(LoaderPayloadMetadata metadata) throws ReflectiveOperationException {
        for (LoaderEntrypointSpec entrypoint : metadata.normalizedPreLaunchEntrypoints()) {
            Object instance = instantiate(entrypoint);
            if (instance instanceof PreLaunchEntrypoint preLaunchEntrypoint) {
                preLaunchEntrypoint.onPreLaunch();
            }
        }
    }

    static void invokeMain(LoaderPayloadMetadata metadata) throws ReflectiveOperationException {
        for (LoaderEntrypointSpec entrypoint : metadata.normalizedMainEntrypoints()) {
            Object instance = instantiate(entrypoint);
            if (instance instanceof ModInitializer initializer) {
                initializer.onInitialize();
            }
        }
    }

    static void invokeClient(LoaderPayloadMetadata metadata) throws ReflectiveOperationException {
        for (LoaderEntrypointSpec entrypoint : metadata.normalizedClientEntrypoints()) {
            Object instance = instantiate(entrypoint);
            if (instance instanceof ClientModInitializer initializer) {
                initializer.onInitializeClient();
            }
        }
    }

    private static Object instantiate(LoaderEntrypointSpec entrypoint) throws ReflectiveOperationException {
        String adapter = entrypoint.type();
        Class<?> entryClass = Class.forName(entrypoint.value(), true, LoaderEntrypointInvoker.class.getClassLoader());

        if (adapter == null || adapter.isBlank() || adapter.equals("default")) {
            return entryClass.getDeclaredConstructor().newInstance();
        }

        if (adapter.equals("kotlin")) {
            try {
                return entryClass.getField("INSTANCE").get(null);
            } catch (NoSuchFieldException ignored) {
                return entryClass.getDeclaredConstructor().newInstance();
            }
        }

        return entryClass.getDeclaredConstructor().newInstance();
    }
}
