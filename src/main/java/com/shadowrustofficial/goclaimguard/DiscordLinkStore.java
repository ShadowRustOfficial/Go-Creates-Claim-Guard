package com.shadowrustofficial.goclaimguard;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DiscordLinkStore {
    public static final DiscordLinkStore INSTANCE = new DiscordLinkStore();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() {}.getType();
    private final Path file = FMLPaths.CONFIGDIR.get().resolve("goclaimguard-links.json");
    private final Map<UUID, String> links = new ConcurrentHashMap<>();

    private DiscordLinkStore() {
        load();
    }

    public synchronized void link(UUID minecraftId, String discordId) throws IOException {
        if (discordId == null || !discordId.matches("[0-9]{15,22}")) {
            throw new IllegalArgumentException("Discord user ID must be a numeric snowflake.");
        }
        links.put(minecraftId, discordId);
        save();
    }

    public synchronized void unlink(UUID minecraftId) throws IOException {
        links.remove(minecraftId);
        save();
    }

    public String getDiscordId(UUID minecraftId) {
        return links.get(minecraftId);
    }

    private synchronized void load() {
        if (!Files.exists(file)) return;
        try {
            Map<String, String> stored = GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (stored != null) stored.forEach((uuid, discord) -> {
                try {
                    if (discord != null && discord.matches("[0-9]{15,22}"))
                        links.put(UUID.fromString(uuid), discord);
                } catch (IllegalArgumentException ignored) {
                    GoClaimGuard.LOGGER.warn("Ignoring an invalid UUID in goclaimguard-links.json.");
                }
            });
        } catch (Exception e) {
            GoClaimGuard.LOGGER.error("Could not load Claim Guard Discord links.", e);
        }
    }

    private synchronized void save() throws IOException {
        Files.createDirectories(file.getParent());
        Map<String, String> stored = new java.util.HashMap<>();
        links.forEach((uuid, discord) -> stored.put(uuid.toString(), discord));
        Files.writeString(file, GSON.toJson(stored));
    }
}
