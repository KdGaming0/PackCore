package com.github.kd_gaming1.packcore.telemetry;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/**
 * Derives a pseudonymous, one-way active user identifier from a player UUID and a pack salt.
 *
 * <p>Using a salted SHA-256 hash keeps unique user counts accurate across reinstalls and multiple
 * instances while avoiding storing or transmitting raw Minecraft UUIDs.
 */
public final class ActiveUserId {

    public static final String DEFAULT_SALT = "packcore-skyblock-enhanced-v1";

    private ActiveUserId() {}

    /** Computes the salted SHA-256 hex digest for the given player UUID. */
    public static String derive(UUID playerUuid, String salt) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        return derive(playerUuid.toString(), salt);
    }

    /** Computes the salted SHA-256 hex digest for the given player UUID string. */
    public static String derive(String playerUuid, String salt) {
        if (playerUuid == null || playerUuid.isBlank()) {
            throw new IllegalArgumentException("playerUuid must not be blank");
        }
        String effectiveSalt = (salt == null || salt.isBlank()) ? DEFAULT_SALT : salt;
        String input = effectiveSalt + ":" + playerUuid.trim().toLowerCase();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
