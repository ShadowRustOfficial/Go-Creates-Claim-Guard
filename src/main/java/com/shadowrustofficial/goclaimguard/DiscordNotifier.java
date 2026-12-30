package com.shadowrustofficial.goclaimguard;

import com.hypherionmc.craterlib.api.game.authlib.CraterGameProfile;
import com.hypherionmc.sdlink.api.accounts.MinecraftAccount;
import com.hypherionmc.sdlink.core.discord.BotController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class DiscordNotifier {
    private static final HttpClient HTTP = HttpClient.newBuilder().build();

    public void sendOwnerDm(UUID ownerId, String ownerName, ClaimAlert alert) {
        try {
            if (!BotController.INSTANCE.isBotReady()) {
                GoClaimGuard.LOGGER.warn("SDLink bot is not ready; cannot DM claim owner {}.", ownerId);
                return;
            }

            var profile = CraterGameProfile.fromGame(ownerName, ownerId);
            var account = MinecraftAccount.of(profile).getStoredAccount();
            String discordUserId = account.getDiscordID();
            if (discordUserId == null || discordUserId.isBlank()) {
                GoClaimGuard.LOGGER.debug("Claim owner {} has not linked Discord through SDLink.", ownerId);
                return;
            }

            BotController.INSTANCE.getJDA().retrieveUserById(discordUserId).queue(user ->
                    user.openPrivateChannel().queue(channel ->
                            channel.sendMessage(format(alert)).queue(
                                    success -> GoClaimGuard.LOGGER.debug("Sent Claim Guard DM to linked claim owner {}.", ownerId),
                                    failure -> GoClaimGuard.LOGGER.warn("Could not deliver Claim Guard DM to claim owner {}: {}",
                                            ownerId, failure.getMessage())),
                            failure -> GoClaimGuard.LOGGER.warn("Could not open a Discord DM with claim owner {}: {}",
                                    ownerId, failure.getMessage())),
                    failure -> GoClaimGuard.LOGGER.warn("SDLink could not resolve Discord user for claim owner {}: {}",
                            ownerId, failure.getMessage()));
        } catch (Throwable error) {
            GoClaimGuard.LOGGER.error("SDLink account lookup or DM delivery failed for claim owner {}.", ownerId, error);
        }
    }

    public void sendStaffWebhook(ClaimAlert alert) {
        String url = ClaimGuardConfig.STAFF_WEBHOOK_URL.get();
        if (url == null || url.isBlank()) return;
        try {
            String body = "{\"content\":\"" + escape("**Go Create's Claim Guard**\\n" + format(alert)) + "\"}";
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
        return "**A player attempted to " + a.action().label() + " a block in your claimed land.**\\n"
                + "Claim owner: " + a.ownerName() + " (" + a.ownerId() + ")\\n"
                + "Attacker: " + a.attackerName() + " (" + a.attackerId() + ")\\n"
                + "Block: \`" + a.blockId() + "\`\\n"
                + "Location: " + a.dimension() + " (" + a.x() + ", " + a.y() + ", " + a.z() + ")\\n"
                + "Time: " + a.occurredAt() + "\\n"
                + "Open Parties and Claims denied the interaction.";
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
    }
}
