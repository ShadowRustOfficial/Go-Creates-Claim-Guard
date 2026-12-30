package com.shadowrustofficial.goclaimguard;

import java.time.Instant;
import java.util.UUID;

public record ClaimAlert(
        UUID ownerId,
        UUID attackerId,
        String ownerName,
        String attackerName,
        String dimension,
        int x,
        int y,
        int z,
        String blockId,
        Action action,
        Instant occurredAt
) {
    public enum Action {
        BREAKING("breaking"), PLACING("placing");
        private final String label;
        Action(String label) { this.label = label; }
        public String label() { return label; }
    }
}
