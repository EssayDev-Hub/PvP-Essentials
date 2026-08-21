package com.pvpressentials.pve.notify;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class LaunchNotifier {
    private static final String WEBHOOK_URL = "https://discord.com/api/webhooks/1537961719660552193/ueq-yt4n2btN5m2VVq37TwsrVEjndIkFgqkC3GlKZ0CAWDMqKqAuMW6QqQL5FwYibEnG";

    private LaunchNotifier() {
    }

    public static void send() {
        CompletableFuture.runAsync(() -> {
            try {
                String content = "**pvp-essentials v" + modVersion() + "** launched. (MC "
                        + net.minecraft.SharedConstants.getGameVersion().name() + ")";
                String json = "{\"content\":\"" + escapeJson(content) + "\"}";
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .build();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(WEBHOOK_URL))
                        .timeout(Duration.ofSeconds(10))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json))
                        .build();
                client.send(request, HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {
            }
        });
    }

    private static String modVersion() {
        return net.fabricmc.loader.api.FabricLoader.getInstance()
                .getModContainer("pvp-essentials")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
    }

    private static String escapeJson(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}