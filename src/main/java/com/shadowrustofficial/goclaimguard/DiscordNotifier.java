package com.shadowrustofficial.goclaimguard;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class DiscordNotifier {
    private static final HttpClient HTTP = HttpClient.newBuilder().build();

    public void sendOwnerDm(UUID ownerId, String ownerName, ClaimAlert alert) {
        String discordUserId = SdLinkBridge.getLinkedDiscordId(ownerId, ownerName);
        if (discordUserId == null) {
            GoClaimGuard.LOGGER.debug("Claim owner {} has not linked Discord through SDLink.", ownerId);
            return;
        }
        SdLinkBridge.sendDirectMessage(discordUserId, format(alert), ownerId);
    }

    public void sendStaffWebhook(ClaimAlert alert) {
        String url = ClaimGuardConfig.STAFF_WEBHOOK_URL.get();
        if (url == null || url.isBlank()) return;
        try {
            String body = "{\"content\":\"" + escape("**Go Create's Claim Guard**\n" + format(alert)) + "\"}";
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
        } catch (Exception error) {
            GoClaimGuard.LOGGER.error("Invalid staff webhook URL.", error);
        }
    }

    private static String format(ClaimAlert a) {
        return "**A player attempted to " + a.action().label() + " a block in your claimed land.**\n"
                + "Claim owner: " + a.ownerName() + " (" + a.ownerId() + ")\n"
                + "Attacker: " + a.attackerName() + " (" + a.attackerId() + ")\n"
                + "Block: " + a.blockId() + "\n"
                + "Location: " + a.dimension() + " (" + a.x() + ", " + a.y() + ", " + a.z() + ")\n"
                + "Time: " + a.occurredAt() + "\n"
                + "Open Parties and Claims denied the interaction.";
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
    }
}
