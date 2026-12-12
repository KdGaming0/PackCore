package com.github.kd_gaming1.packcore.util;

import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_DisplayMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Detects the primary screen resolution using GLFW.
 *
 * <p>AWT ({@code Toolkit.getDefaultToolkit()}) must NOT be used here — on macOS,
 * initializing AWT before GLFW claims the native AppKit event loop and causes a
 * deadlock during window creation on certain macOS versions (e.g. Sonoma 14.x).
 *
 * <p>There are two distinct calling contexts with opposite GLFW-lifecycle needs,
 * so they have separate entry points:
 *
 * <ul>
 *   <li>{@link #detectAtPreLaunch()} runs at the {@code preLaunch} entrypoint,
 *       before Minecraft initializes GLFW. It owns the GLFW lifecycle and must
 *       {@code glfwTerminate()} afterwards (see that method's javadoc).</li>
 *   <li>{@link #detectFromRunningGame()} runs while the game is live and
 *       Minecraft owns GLFW (its window and OpenGL context). It only queries and
 *       must NEVER init or terminate GLFW — terminating would destroy the live
 *       window/context and crash the graphics driver.</li>
 * </ul>
 */
public class ScreenResolution {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ScreenResolution");

    public static final int FALLBACK_WIDTH = 1920;
    public static final int FALLBACK_HEIGHT = 1080;

    private ScreenResolution() {}

    public record ScreenSize(int width, int height) {}

    /**
     * Detects the resolution during pre-launch, before Minecraft initializes SDL.
     */
    public static ScreenSize detectAtPreLaunch() {
        try {
            if (!SDLInit.SDL_Init(SDLInit.SDL_INIT_VIDEO)) {
                LOGGER.warn("SDL init failed, using fallback resolution");
                return fallback();
            }

            try {
                return queryPrimaryMonitor();
            } finally {
                SDLInit.SDL_Quit();
            }
        } catch (Exception | LinkageError e) {
            // LinkageError covers UnsatisfiedLinkError when the SDL native
            // library cannot be loaded this early.
            LOGGER.warn("Failed to detect screen resolution: {}", e.getMessage());
            return fallback();
        }
    }

    /**
     * Detects the resolution while the game is running and Minecraft owns SDL.
     */
    public static ScreenSize detectFromRunningGame() {
        try {
            return queryPrimaryMonitor();
        } catch (Exception | LinkageError e) {
            LOGGER.warn("Failed to detect screen resolution: {}", e.getMessage());
            return fallback();
        }
    }

    private static ScreenSize queryPrimaryMonitor() {
        int displayId = SDLVideo.SDL_GetPrimaryDisplay();
        if (displayId == 0) {
            LOGGER.warn("No primary display found, using fallback resolution");
            return fallback();
        }

        SDL_DisplayMode mode = SDLVideo.SDL_GetCurrentDisplayMode(displayId);
        if (mode == null || mode.w() <= 0 || mode.h() <= 0) {
            LOGGER.warn("SDL returned invalid display mode, using fallback resolution");
            return fallback();
        }

        int width = mode.w();
        int height = mode.h();
        LOGGER.info("Detected screen resolution: {}x{}", width, height);
        return new ScreenSize(width, height);
    }

    private static ScreenSize fallback() {
        LOGGER.info("Using fallback resolution: {}x{}", FALLBACK_WIDTH, FALLBACK_HEIGHT);
        return new ScreenSize(FALLBACK_WIDTH, FALLBACK_HEIGHT);
    }
}
