package com.shadowrustofficial.goclaimguard;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

public final class DiscordNotifier {
    private static final HttpClient HTTP = HttpClient.newBuilder().build();

    public void sendOwnerDm(String discordUserId, ClaimAlert alert) {
        String token = ClaimGuardConfig.BOT_TOKEN.get();
        if (token == null || token.isBlank() || discordUserId == null) return;
        String payload = "{\"recipient_id\":\"" + escape(discordUserId) + "\"}";
        HttpRequest createDm = HttpRequest.newBuilder(URI.create("https://discord.com/api/v10/users/@me/channels"))
                .header("Authorization", "Bot " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        HTTP.sendAsync(createDm, HttpResponse.BodyHandlers.ofString())
                .thenCompose(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        GoClaimGuard.LOGGER.warn("Discord DM channel creation failed (HTTP {}).", response.statusCode());
                        return CompletableFuture.completedFuture(null);
                    }
                    String channelId = jsonString(response.body(), "id");
                    if (channelId == null) return CompletableFuture.completedFuture(null);
                    String message = "{\"content\":\"" + escape(format(alert)) + "\"}";
                    HttpRequest send = HttpRequest.newBuilder(URI.create("https://discord.com/api/v10/channels/" + channelId + "/messages"))
                            .header("Authorization", "Bot " + token)
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(message, StandardCharsets.UTF_8))
                            .build();
                    return HTTP.sendAsync(send, HttpResponse.BodyHandlers.ofString())
                            .thenAccept(sent -> {
                                if (sent.statusCode() < 200 || sent.statusCode() >= 300)
                                    GoClaimGuard.LOGGER.warn("Discord claim alert DM failed (HTTP {}).", sent.statusCode());
                            });
                }).exceptionally(error -> {
                    GoClaimGuard.LOGGER.error("Discord DM delivery failed.", error);
                    return null;
                });
    }

    public void sendStaffWebhook(ClaimAlert alert) {
        String url = ClaimGuardConfig.STAFF_WEBHOOK_URL.get();
        if (url == null || url.isBlank()) return;
        String body = "{\"content\":\"" + escape("**Claim Guard**\n" + format(alert)) + "\"}";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                .thenAccept(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300)
                        GoClaimGuard.LOGGER.warn("Staff webhook delivery failed (HTTP {}).", response.statusCode());
                }).exceptionally(error -> {
                    GoClaimGuard.LOGGER.error("Staff webhook delivery failed.", error);
                    return null;
                });
    }

    private static String format(ClaimAlert a) {
        return "A player attempted " + a.action().label() + " a block in your claimed land.\n"
                + "Attacker: " + a.attackerName() + "\n"
                + "Block: " + a.blockId() + "\n"
                + "Location: " + a.dimension() + " (" + a.x() + ", " + a.y() + ", " + a.z() + ")\n"
                + "Time: " + a.occurredAt() + "\n"
                + "The interaction was denied by Open Parties and Claims.";
    }

    private static String jsonString(String json, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
    }
}
