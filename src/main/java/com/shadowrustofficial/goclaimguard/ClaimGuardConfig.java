package com.shadowrustofficial.goclaimguard;

import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClaimGuardConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue WATCH_BREAKS;
    public static final ModConfigSpec.BooleanValue WATCH_PLACEMENTS;
    public static final ModConfigSpec.BooleanValue NOTIFY_ATTACKER;
    public static final ModConfigSpec.BooleanValue LOG_TO_CONSOLE;
    public static final ModConfigSpec.BooleanValue ENABLE_DISCORD_DMS;
    public static final ModConfigSpec.BooleanValue ENABLE_STAFF_WEBHOOK;
    public static final ModConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ModConfigSpec.ConfigValue<String> BOT_TOKEN;
    public static final ModConfigSpec.ConfigValue<String> STAFF_WEBHOOK_URL;

    static {
        BUILDER.push("detection");
        WATCH_BREAKS = BUILDER.comment("Alert when OPAC denies a player's block break.")
                .define("watchBlockBreaking", true);
        WATCH_PLACEMENTS = BUILDER.comment("Also alert when OPAC denies a player's block placement.")
                .define("watchBlockPlacement", false);
        NOTIFY_ATTACKER = BUILDER.comment("Tell the attacker in Minecraft that the action was denied and reported.")
                .define("notifyAttacker", true);
        LOG_TO_CONSOLE = BUILDER.define("logToConsole", true);
        COOLDOWN_SECONDS = BUILDER.comment("Minimum seconds between alerts for the same claim and attacker.")
                .defineInRange("cooldownSeconds", 60, 0, 86400);
        BUILDER.pop();

        BUILDER.push("discord");
        ENABLE_DISCORD_DMS = BUILDER.define("sendOwnerDirectMessages", true);
        BOT_TOKEN = BUILDER.comment("Discord bot token. Keep this private; never share the config file.")
                .define("botToken", "");
        ENABLE_STAFF_WEBHOOK = BUILDER.define("sendStaffWebhook", false);
        STAFF_WEBHOOK_URL = BUILDER.comment("Optional Discord webhook URL for staff audit messages.")
                .define("staffWebhookUrl", "");
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private ClaimGuardConfig() {}

    public static void register() {
        ModLoadingContext.get().getActiveContainer().registerConfig(
                net.neoforged.fml.config.ModConfig.Type.COMMON, SPEC, "goclaimguard-common.toml");
    }
}
