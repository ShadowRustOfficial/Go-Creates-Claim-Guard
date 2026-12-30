# Go Create's Claim Guard

A server-side NeoForge 1.21.1 addon for Open Parties and Claims (OPAC) and Simple Discord Link (SDLink). Claim Guard observes denied block interactions, identifies the claim owner and attacker, filters actions that OPAC itself considers permitted, and sends the claim owner a private Discord alert.

## Target environment
- Minecraft Java 1.21.1
- NeoForge 21.1.x
- Java 21
- Open Parties and Claims
- Simple Discord Link 3.3.4+ and its required CraterLib dependency

## Features
- Detects block-break attempts denied by OPAC inside claimed chunks.
- Optional denied block-placement alerts.
- Uses OPAC's action-specific protection API, so party/group exceptions and claim access rules are respected.
- Resolves the claim owner's Minecraft UUID to their linked Discord account through SDLink's account API.
- Sends private Discord DMs through the already-connected SDLink bot; no second bot token is required.
- Per-claim-owner/per-attacker cooldowns to prevent alert spam.
- Optional attacker notification in Minecraft.
- Optional staff-channel webhook logging.
- Works for offline claim owners as long as their account is linked in SDLink.

## Discord linking
Players link their Minecraft and Discord accounts using Simple Discord Link's normal verification process. Claim Guard reads the verified account mapping from SDLink; it does not maintain a duplicate link database or require administrators to manually enter Discord IDs.

Players can check their link status in game with:
```
/claimguard linkstatus
```

## Configuration
On first launch, edit `config/goclaimguard-common.toml`.

- `watchBlockBreaking`: monitor denied block breaking.
- `watchBlockPlacement`: also monitor denied block placement.
- `notifyAttacker`: show the attacker a confirmation that the attempt was denied and reported.
- `cooldownSeconds`: cooldown for repeated alerts involving the same claim owner and attacker.
- `sendOwnerDirectMessages`: send owner DMs through SDLink.
- `sendStaffWebhook` and `staffWebhookUrl`: optional staff audit delivery. Keep webhook URLs private.

## Build
Use Java 21 and run:
```sh
gradle build
```
The jar is generated in `build/libs`.

## Important
Claim Guard does not replace or modify OPAC protection. OPAC remains responsible for allowing or denying interactions. Claim Guard observes denied actions and reports them.
