package com.shadowrustofficial.goclaimguard;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(GoClaimGuard.MOD_ID)
public final class GoClaimGuard {
    public static final String MOD_ID = "goclaimguard";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GoClaimGuard(ModContainer container) {
        ClaimGuardConfig.register();
        LOGGER.info("Go Create's Claim Guard initialised.");
    }
}
