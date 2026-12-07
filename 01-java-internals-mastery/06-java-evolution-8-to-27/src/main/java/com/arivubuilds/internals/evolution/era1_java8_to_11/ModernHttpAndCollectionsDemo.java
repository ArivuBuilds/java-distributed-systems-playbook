package com.arivubuilds.internals.evolution.era1_java8_to_11;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class ModernHttpAndCollectionsDemo {

    public List<String> getSupportedCarriers() {
        return List.of("ZINNIA", "SUNLIFE", "BMO", "IFBI");
    }

    public String normalizePayload(String rawPayload) {
        return rawPayload.strip();
    }

    public HttpRequest buildHttp2RateRequest(String endpointUri) {
        var defaultHeaders = Map.of("Accept", "application/json", "X-Channel", "API-GATEWAY");
        var builder = HttpRequest.newBuilder()
                .uri(URI.create(endpointUri))
                .timeout(Duration.ofSeconds(3))
                .GET();
        defaultHeaders.forEach(builder::header);
        return builder.build();
    }

    public HttpClient createHttp2Client() {
        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }
}