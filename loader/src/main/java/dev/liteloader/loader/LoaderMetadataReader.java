package dev.liteloader.loader;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class LoaderMetadataReader {
    private static final Gson GSON = new Gson();
    private static final String METADATA_PATH = "1iteloader.payload.json";

    private LoaderMetadataReader() {
    }

    static LoaderPayloadMetadata read(Path payloadPath) throws IOException {
        try (ZipFile zipFile = new ZipFile(payloadPath.toFile())) {
            ZipEntry entry = zipFile.getEntry(METADATA_PATH);
            if (entry == null) {
                throw new IOException("Missing payload metadata: " + METADATA_PATH);
            }

            try (InputStreamReader reader = new InputStreamReader(zipFile.getInputStream(entry), StandardCharsets.UTF_8)) {
                LoaderPayloadMetadata metadata = GSON.fromJson(reader, LoaderPayloadMetadata.class);
                if (metadata == null) {
                    throw new IOException("Invalid payload metadata.");
                }
                return metadata;
            }
        }
    }
}
