package dev.liteloader.loader;

final class LoaderRuntime {
    private static PreparedPayload preparedPayload;
    private static Throwable error;

    private LoaderRuntime() {
    }

    static void storePrepared(PreparedPayload payload) {
        preparedPayload = payload;
        error = null;
    }

    static void storeError(Throwable throwable) {
        error = throwable;
        preparedPayload = null;
    }

    static boolean isPrepared() {
        return preparedPayload != null;
    }

    static PreparedPayload preparedPayload() {
        return preparedPayload;
    }

    static Throwable error() {
        return error;
    }
}
