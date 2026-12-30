package com.shadowrustofficial.goclaimguard;

import com.hypherionmc.craterlib.api.game.authlib.CraterGameProfile;
import com.hypherionmc.sdlink.api.accounts.MinecraftAccount;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = GoClaimGuard.MOD_ID, value = Dist.DEDICATED_SERVER)
public final class ClaimGuardCommands {
    private ClaimGuardCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("claimguard")
                .then(Commands.literal("linkstatus")
                        .executes(ctx -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal(
                                        "This command must be used by a player."));
                                return 0;
                            }
                            try {
                                var profile = CraterGameProfile.fromGame(
                                        player.getGameProfile().getName(), player.getUUID());
                                String discordId = MinecraftAccount.of(profile).getStoredAccount().getDiscordID();
                                ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                        discordId == null || discordId.isBlank()
                                                ? "Your Minecraft account is not linked through Simple Discord Link."
                                                : "Your Minecraft account is linked through Simple Discord Link."), false);
                                return 1;
                            } catch (Throwable error) {
                                GoClaimGuard.LOGGER.error("Could not query the Simple Discord Link account link.", error);
                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal(
                                        "Could not check your Discord link. Check the server log."));
                                return 0;
                            }
                        })));
    }
}
