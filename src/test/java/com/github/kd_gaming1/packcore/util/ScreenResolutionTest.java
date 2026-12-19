package com.github.kd_gaming1.packcore.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScreenResolutionTest {

    @Test
    void toFramebufferSizeAppliesPositivePixelDensity() {
        // Standard 1x display
        assertEquals(new ScreenResolution.ScreenSize(2560, 1440),
                ScreenResolution.toFramebufferSize(2560, 1440, 1.0f));

        // macOS Retina 2x (logical 1440x900 -> 2880x1800 framebuffer)
        assertEquals(new ScreenResolution.ScreenSize(2880, 1800),
                ScreenResolution.toFramebufferSize(1440, 900, 2.0f));

        // Fractional HiDPI 1.5x (logical 1707x960 -> 2561x1440 rounded)
        assertEquals(new ScreenResolution.ScreenSize(2561, 1440),
                ScreenResolution.toFramebufferSize(1707, 960, 1.5f));
    }

    @Test
    void toFramebufferSizeFallsBackToOneWhenDensityInvalid() {
        assertEquals(new ScreenResolution.ScreenSize(1920, 1080),
                ScreenResolution.toFramebufferSize(1920, 1080, 0.0f));
        assertEquals(new ScreenResolution.ScreenSize(1920, 1080),
                ScreenResolution.toFramebufferSize(1920, 1080, -2.0f));
        assertEquals(new ScreenResolution.ScreenSize(1920, 1080),
                ScreenResolution.toFramebufferSize(1920, 1080, Float.NaN));
        assertEquals(new ScreenResolution.ScreenSize(1920, 1080),
                ScreenResolution.toFramebufferSize(1920, 1080, Float.POSITIVE_INFINITY));
    }
}
