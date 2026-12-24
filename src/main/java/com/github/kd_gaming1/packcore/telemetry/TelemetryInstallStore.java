package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Local v2 telemetry state: the random install ID, what was last sent, and failed PackCore actions
 * that have not been reported yet.
 *
 * <p>The ID is random and has no connection to the Minecraft account. It is only created when it is
 * about to be sent, so a player who has Active User Count off never gets one.
 */
public final class TelemetryInstallStore {

    /**
     * The server deletes a setup after 180 days without activity. Sending an unchanged one again after
     * this long makes sure a returning player's setup is known.
     */
    static final Duration RESEND_AFTER = Duration.ofDays(90);
    static final int MAX_FAILURES = 20;

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/Telemetry");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Pattern FAILURE_NAME = Pattern.compile("[a-z0-9_-]{1,64}");

    private static final class State {
        @Nullable String installId;
        @Nullable String profileHash;
        long profileSentAt;
        boolean sentWithId;
        @Nullable List<String> failedActions;
    }

    private final Path file;

    public TelemetryInstallStore(Path file) {
        this.file = file;
    }

    public synchronized @Nullable String existingInstallId() {
        return validId(read().installId);
    }

    /** Returns the install ID, creating it on first use. */
    public synchronized String installId() {
        State state = read();
        String id = validId(state.installId);
        if (id == null) {
            id = UUID.randomUUID().toString();
            state.installId = id;
            write(state);
        }
        return id;
    }

    /** Remembers a failed action until the next report. Only fixed names are accepted, never messages. */
    public synchronized void recordFailure(String name) {
        if (!FAILURE_NAME.matcher(name).matches()) {
            LOGGER.warn("Ignoring telemetry failure name that is not a fixed identifier");
            return;
        }
        State state = read();
        Set<String> failures = new LinkedHashSet<>(failures(state));
        if (failures.size() < MAX_FAILURES && failures.add(name)) {
            state.failedActions = new ArrayList<>(failures);
            write(state);
        }
    }

    public synchronized List<String> pendingFailures() {
        return failures(read());
    }

    /**
     * @param identified whether the report would carry the install ID. Without it the server can't tell
     *                   a repeat from another player, so an unchanged setup is never sent again.
     */
    public synchronized boolean shouldSend(String hash, long nowMs, boolean identified) {
        State state = read();
        if (!hash.equals(state.profileHash) || !failures(state).isEmpty()) return true;
        if (!identified) return false;
        long age = nowMs - state.profileSentAt;
        return !state.sentWithId || age < 0 || age >= RESEND_AFTER.toMillis();
    }

    /** Called after the server accepted a report. Failures recorded while it was being sent are kept. */
    public synchronized void markSent(String hash, long nowMs, List<String> sentFailures, boolean identified) {
        State state = read();
        state.profileHash = hash;
        state.profileSentAt = nowMs;
        state.sentWithId = identified;
        List<String> remaining = new ArrayList<>(failures(state));
        remaining.removeAll(sentFailures);
        state.failedActions = remaining;
        write(state);
    }

    private static List<String> failures(State state) {
        return state.failedActions == null ? List.of()
                : state.failedActions.stream().filter(f -> f != null && FAILURE_NAME.matcher(f).matches()).toList();
    }

    private static @Nullable String validId(@Nullable String id) {
        if (id == null) return null;
        try {
            return UUID.fromString(id).toString().equals(id) ? id : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private State read() {
        if (!Files.isRegularFile(file)) return new State();
        try {
            State state = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), State.class);
            return state != null ? state : new State();
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Failed to read telemetry state from {}, starting fresh", file.getFileName(), e);
            return new State();
        }
    }

    private void write(State state) {
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(temp, GSON.toJson(state), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("Failed to write telemetry state to {}", file.getFileName(), e);
        }
    }
}
