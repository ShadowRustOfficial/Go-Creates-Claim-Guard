package com.shadowrustofficial.goclaimguard;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;

public final class SdLinkBridge {
    private static final String ACCOUNT_CLASS = "com.hypherionmc.sdlink.api.accounts.MinecraftAccount";
    private static final String BOT_CLASS = "com.hypherionmc.sdlink.core.discord.BotController";

    private SdLinkBridge() {}

    public static String getLinkedDiscordId(UUID minecraftId, String playerName) {
        try {
            Class<?> databaseType = Class.forName("com.hypherionmc.sdlink.core.managers.DatabaseManager");
            Object database = databaseType.getField("INSTANCE").get(null);
            Class<?> accountType = Class.forName("com.hypherionmc.sdlink.core.database.SDLinkAccount");
            Object account = databaseType.getMethod("findById", Object.class, Class.class)
                    .invoke(database, minecraftId.toString(), accountType);
            if (account == null) return null;
            Object discordId = accountType.getMethod("getDiscordID").invoke(account);
            return discordId instanceof String value && !value.isBlank() ? value : null;
        } catch (ClassNotFoundException error) {
            GoClaimGuard.LOGGER.warn("Simple Discord Link account database is unavailable.", error);
        } catch (Throwable error) {
            GoClaimGuard.LOGGER.error("Could not read the linked Discord account from Simple Discord Link.", error);
        }
        return null;
    }

    public static void sendDirectMessage(String discordUserId, String message, UUID ownerId) {
        try {
            Class<?> botType = Class.forName(BOT_CLASS);
            Object bot = botType.getField("INSTANCE").get(null);
            if (bot == null || !Boolean.TRUE.equals(botType.getMethod("isBotReady").invoke(bot))) {
                GoClaimGuard.LOGGER.warn("SDLink bot is not ready; cannot DM claim owner {}.", ownerId);
                return;
            }

            Object jda = botType.getMethod("getJDA").invoke(bot);
            Object retrieveUser = jda.getClass().getMethod("retrieveUserById", String.class)
                    .invoke(jda, discordUserId);
            queue(retrieveUser, user -> {
                try {
                    Object openDm = user.getClass().getMethod("openPrivateChannel").invoke(user);
                    queue(openDm, channel -> {
                        try {
                            Object send = channel.getClass().getMethod("sendMessage", String.class)
                                    .invoke(channel, message);
                            queue(send, ignored -> GoClaimGuard.LOGGER.debug(
                                    "Sent Claim Guard DM to linked claim owner {}.", ownerId),
                                    ownerId, "send message");
                        } catch (Throwable error) {
                            GoClaimGuard.LOGGER.error("Could not prepare Claim Guard DM for {}.", ownerId, error);
                        }
                    }, ownerId, "open private channel");
                } catch (Throwable error) {
                    GoClaimGuard.LOGGER.error("Could not open a Discord DM with claim owner {}.", ownerId, error);
                }
            }, ownerId, "resolve Discord user");
        } catch (ClassNotFoundException error) {
            GoClaimGuard.LOGGER.warn("Simple Discord Link bot API is unavailable; claim owner {} was not notified.", ownerId);
        } catch (Throwable error) {
            GoClaimGuard.LOGGER.error("SDLink DM delivery failed for claim owner {}.", ownerId, error);
        }
    }

    private static void queue(Object restAction, Consumer<Object> success, UUID ownerId, String stage) {
        try {
            Method queue = restAction.getClass().getMethod("queue", Consumer.class, Consumer.class);
            Consumer<Object> failure = error -> GoClaimGuard.LOGGER.warn(
                    "SDLink could not {} for claim owner {}: {}", stage, ownerId,
                    error == null ? "unknown error" : error instanceof Throwable throwable ? throwable.getMessage() : String.valueOf(error));
            queue.invoke(restAction, success, failure);
        } catch (Throwable error) {
            GoClaimGuard.LOGGER.error("Could not queue SDLink action '{}' for claim owner {}.", stage, ownerId, error);
        }
    }
}
