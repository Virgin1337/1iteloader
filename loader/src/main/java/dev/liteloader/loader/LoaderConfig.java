package dev.liteloader.loader;

public final class LoaderConfig {
    private static final String MANIFEST_URL_PROPERTY = "liteloader.manifestUrl";
    private static final String DEFAULT_MANIFEST_URL = "http://127.0.0.1:8000/api/loader/manifest";
    public static final String PAYLOAD_PATH_PROPERTY = "liteloader.payloadPath";

    private LoaderConfig() {
    }

    public static String manifestUrl() {
        return System.getProperty(MANIFEST_URL_PROPERTY, DEFAULT_MANIFEST_URL);
    }
}
