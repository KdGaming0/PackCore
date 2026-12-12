package com.github.kd_gaming1.packcore.playtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlaytimeTrackerTest {

    private static final long DAY = 24L * 60 * 60 * 1_000L;

    @Test
    void disabledNeverRunsOrSeeds() {
        assertEquals(
                PlaytimeTracker.ScheduleAction.NONE,
                PlaytimeTracker.evaluateSchedule(false, 7, 0L, 0L, 100 * DAY)
        );
    }

    @Test
    void brandNewInstallSeedsTimestamp() {
        assertEquals(
                PlaytimeTracker.ScheduleAction.SEED_TIMESTAMP,
                PlaytimeTracker.evaluateSchedule(true, 7, 0L, 0L, 100 * DAY)
        );
    }

    @Test
    void existingInstallWithZeroLastBackupRunsImmediately() {
        assertEquals(
                PlaytimeTracker.ScheduleAction.RUN_BACKUP,
                PlaytimeTracker.evaluateSchedule(true, 7, 0L, 99 * DAY, 100 * DAY)
        );
    }

    @Test
    void beforeIntervalDoesNotRun() {
        assertEquals(
                PlaytimeTracker.ScheduleAction.NONE,
                PlaytimeTracker.evaluateSchedule(true, 7, 100 * DAY, 105 * DAY, 106 * DAY)
        );
    }

    @Test
    void atOrAfterIntervalRuns() {
        assertEquals(
                PlaytimeTracker.ScheduleAction.RUN_BACKUP,
                PlaytimeTracker.evaluateSchedule(true, 7, 100 * DAY, 106 * DAY, 107 * DAY)
        );
    }

    @Test
    void returningAfterLongAbsenceStillRuns() {
        // Previously blocked by msSinceLastSeen < intervalMs
        assertEquals(
                PlaytimeTracker.ScheduleAction.RUN_BACKUP,
                PlaytimeTracker.evaluateSchedule(true, 7, 100 * DAY, 101 * DAY, 130 * DAY)
        );
    }

    @Test
    void nonPositiveIntervalClampsToOneDay() {
        assertEquals(
                PlaytimeTracker.ScheduleAction.NONE,
                PlaytimeTracker.evaluateSchedule(true, 0, 100 * DAY, 100 * DAY, 100 * DAY + DAY / 2)
        );
        assertEquals(
                PlaytimeTracker.ScheduleAction.RUN_BACKUP,
                PlaytimeTracker.evaluateSchedule(true, 0, 100 * DAY, 100 * DAY, 101 * DAY)
        );
    }
}
