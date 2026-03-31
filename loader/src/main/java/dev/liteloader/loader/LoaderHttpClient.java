package dev.liteloader.loader;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class LoaderHttpClient {
    private static final Gson GSON = new Gson();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    LoaderManifest fetchManifest(String manifestUrl) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(manifestUrl))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Failed to fetch manifest: HTTP " + response.statusCode());
        }

        LoaderManifest manifest = GSON.fromJson(response.body(), LoaderManifest.class);
        if (manifest == null || manifest.artifact() == null || manifest.artifact().url() == null || manifest.artifact().sha256() == null) {
            throw new IOException("Invalid manifest response.");
        }
        return manifest;
    }

    byte[] downloadArtifact(String artifactUrl) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(artifactUrl))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();

        HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Failed to download artifact: HTTP " + response.statusCode());
        }
        return response.body();
    }
}
