package com.shadowrustofficial.goclaimguard;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.time.Instant;
import java.util.UUID;

@EventBusSubscriber(modid = GoClaimGuard.MOD_ID)
public final class ClaimGuardEvents {
    private static final CooldownTracker COOLDOWNS = new CooldownTracker();
    private static final DiscordLinkStore LINKS = DiscordLinkStore.INSTANCE;
    private static final DiscordNotifier DISCORD = new DiscordNotifier();

    private ClaimGuardEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!ClaimGuardConfig.WATCH_BREAKS.get() || !event.isCanceled()) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        inspect(player, event.getPos(), event.getState(), ClaimAlert.Action.BREAKING);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!ClaimGuardConfig.WATCH_PLACEMENTS.get() || !event.isCanceled()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        inspect(player, event.getPos(), event.getPlacedBlock(), ClaimAlert.Action.PLACING);
    }

    private static void inspect(ServerPlayer attacker, BlockPos pos, BlockState state, ClaimAlert.Action action) {
        if (!(attacker.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        try {
            var api = xaero.pac.common.server.api.OpenPACServerAPI.get(level.getServer());
            var protection = api.getChunkProtection();

            // Re-run OPAC's action-specific check with messages disabled. This confirms
            // that OPAC itself denied the action and honours its party/group exceptions.
            boolean deniedByOpac = action == ClaimAlert.Action.BREAKING
                    ? protection.onBlockInteraction(attacker, null, null, level, pos, null, true, false, true)
                    : protection.onEntityPlaceBlock(state, attacker, level, pos);
            if (!deniedByOpac) return;

            var claims = api.getServerClaimsManager();
            var claim = claims.get(level.dimension().location(), pos);
            if (claim == null) return;

            UUID ownerId = claim.getPlayerId();
            if (ownerId.equals(attacker.getUUID())) return;

            String ownerName = level.getServer().getProfileCache()
                    .get(ownerId).map(profile -> profile.getName()).orElse(ownerId.toString());
            ClaimAlert alert = new ClaimAlert(ownerId, attacker.getUUID(), ownerName,
                    attacker.getGameProfile().getName(), level.dimension().location().toString(),
                    pos.getX(), pos.getY(), pos.getZ(),
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(),
                    action, Instant.now());

            if (!COOLDOWNS.shouldSend(alert, System.currentTimeMillis(),
                    ClaimGuardConfig.COOLDOWN_SECONDS.get())) return;

            if (ClaimGuardConfig.LOG_TO_CONSOLE.get()) {
                GoClaimGuard.LOGGER.warn("Claim violation: {} attempted {} at {} in {} owned by {} ({})",
                        alert.attackerName(), action.label(), pos.toShortString(),
                        alert.dimension(), alert.ownerName(), alert.ownerId());
            }
            if (ClaimGuardConfig.NOTIFY_ATTACKER.get()) {
                attacker.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§cClaim Guard: Your " + action.label() + " attempt was denied and the claim owner was notified."));
            }
            if (ClaimGuardConfig.ENABLE_DISCORD_DMS.get()) {
                String discordId = LINKS.getDiscordId(ownerId);
                if (discordId == null) {
                    GoClaimGuard.LOGGER.debug("No Discord account is linked to claim owner {}.", ownerId);
                } else {
                    DISCORD.sendOwnerDm(discordId, alert);
                }
            }
            if (ClaimGuardConfig.ENABLE_STAFF_WEBHOOK.get()) {
                DISCORD.sendStaffWebhook(alert);
            }
        } catch (Throwable error) {
            GoClaimGuard.LOGGER.error("Failed to process a Claim Guard event at {}.", pos, error);
        }
    }
}
