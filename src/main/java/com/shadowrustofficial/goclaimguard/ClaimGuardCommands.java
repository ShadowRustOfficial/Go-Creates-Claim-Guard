package com.shadowrustofficial.goclaimguard;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.IOException;
import java.util.Collection;

@EventBusSubscriber(modid = GoClaimGuard.MOD_ID)
public final class ClaimGuardCommands {
    private static final DiscordLinkStore LINKS = DiscordLinkStore.INSTANCE;

    private ClaimGuardCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("claimguard")
                .then(Commands.literal("link")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .then(Commands.argument("discordUserId", StringArgumentType.word())
                                        .executes(ctx -> {
                                            Collection<com.mojang.authlib.GameProfile> profiles =
                                                    GameProfileArgument.getGameProfiles(ctx, "player");
                                            String discordId = StringArgumentType.getString(ctx, "discordUserId");
                                            try {
                                                for (var profile : profiles) LINKS.link(profile.getId(), discordId);
                                            } catch (IOException | IllegalArgumentException exception) {
                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal(
                                                        "Could not save Discord link: " + exception.getMessage()));
                                                return 0;
                                            }
                                            ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                                    "Linked " + profiles.size() + " player account(s) to Discord."), true);
                                            return profiles.size();
                                        }))))
                .then(Commands.literal("unlink")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(ctx -> {
                                    Collection<com.mojang.authlib.GameProfile> profiles =
                                            GameProfileArgument.getGameProfiles(ctx, "player");
                                    try {
                                        for (var profile : profiles) LINKS.unlink(profile.getId());
                                    } catch (IOException exception) {
                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal(
                                                "Could not remove Discord link: " + exception.getMessage()));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                            "Unlinked " + profiles.size() + " player account(s)."), true);
                                    return profiles.size();
                                })))
                .then(Commands.literal("linkstatus")
                        .executes(ctx -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal(
                                        "This command must be used by a player."));
                                return 0;
                            }
                            String linked = LINKS.getDiscordId(player.getUUID());
                            ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                    linked == null ? "No Discord account is linked."
                                            : "A Discord account is linked to your Minecraft account."), false);
                            return 1;
                        })));
    }
}
