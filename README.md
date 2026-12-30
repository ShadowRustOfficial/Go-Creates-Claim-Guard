# Go Create's Claim Guard

A server-side NeoForge 1.21.1 addon for Open Parties and Claims. Claim Guard watches denied block interactions, identifies the affected claim and attacker, filters players who have OPAC access, and delivers configurable Discord alerts.

## Target environment
- Minecraft Java 1.21.1
- NeoForge 21.1.x
- Java 21
- Open Parties and Claims (OPAC) 1.21.1

## Features
- Detects denied block breaking in claimed chunks.
- Optional denied block placement alerts.
- Uses OPAC's server API for claim ownership and access checks; trusted party members and explicitly authorised players are excluded when OPAC grants them access.
- Per-claim/per-attacker cooldowns to prevent alert spam.
- Discord DM delivery through a bot token and Discord user ID mapping.
- Optional staff-channel webhook logging.
- Optional in-game attacker notification.
- Persistent UUID-to-Discord-ID links, manageable by server commands.
- Configurable alert formatting and delivery toggles.

## Discord linking
The Discord delivery layer is intentionally isolated from OPAC. A link is stored against the player's Minecraft UUID and can be set by an administrator with:
`/claimguard link <player> <discord-user-id>`
Players can query their link status with `/claimguard linkstatus`; admins can unlink with `/claimguard unlink <player>`.

SDLink's public developer documentation currently documents generic/channel message sending, but not a supported API for resolving a Minecraft UUID to a Discord user ID and sending a private DM. Claim Guard therefore does not pretend to call an undocumented SDLink method. The stored mapping is used for private DMs, while the server can continue using SDLink for its normal chat bridge. The integration point is isolated so a supported SDLink account-link resolver can replace the stored mapping without changing claim detection.

## Configuration
On first launch, edit `config/goclaimguard-common.toml`. The Discord bot token is stored in the server config; keep it private. A bot needs permission to create DM channels and send messages. For staff logging, configure a webhook URL and keep it private.

## Build
Use Java 21 and run:
```sh
./gradlew build
```
The jar is generated in `build/libs`.

## Important
This is a server-side notification addon, not a replacement for OPAC's protection system. OPAC remains responsible for allowing or denying interactions. Claim Guard observes denied actions and reports them; it does not cancel or override player actions itself.
