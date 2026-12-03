package com.quitter.desktop.ui;

import javafx.application.Platform;
import javafx.scene.Scene;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/**
 * Adaptive theme manager supporting System (Auto), Light, and Dark modes.
 * Automatically tracks registered scenes and adapts to OS appearance changes in SYSTEM mode.
 */
public final class QuitterTheme {

    public enum ThemeMode {
        SYSTEM("System (Auto)"),
        LIGHT("Light"),
        DARK("Dark");

        private final String displayName;

        ThemeMode(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }

        public static ThemeMode fromStored(String raw) {
            if (raw == null) return SYSTEM;
            for (ThemeMode m : values()) {
                if (m.name().equalsIgnoreCase(raw.trim())) return m;
            }
            return SYSTEM;
        }
    }

    private static final String PREF_KEY = "quitter.theme.mode";
    private static final Preferences PREFS = Preferences.userNodeForPackage(QuitterTheme.class);
    private static final Set<Scene> TRACKED_SCENES = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<Consumer<Boolean>> THEME_LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile ThemeMode currentMode = ThemeMode.fromStored(PREFS.get(PREF_KEY, ThemeMode.SYSTEM.name()));
    private static volatile boolean systemDarkCached = detectSystemDarkMode();
    private static volatile boolean watcherStarted = false;

    private QuitterTheme() {}

    public static synchronized ThemeMode getMode() {
        return currentMode;
    }

    public static synchronized void setMode(ThemeMode mode) {
        ThemeMode next = mode != null ? mode : ThemeMode.SYSTEM;
        currentMode = next;
        PREFS.put(PREF_KEY, next.name());
        if (next == ThemeMode.SYSTEM) {
            systemDarkCached = detectSystemDarkMode();
        }
        reapplyAll();
    }

    public static boolean isEffectiveDark() {
        return switch (currentMode) {
            case DARK -> true;
            case LIGHT -> false;
            case SYSTEM -> systemDarkCached;
        };
    }

    public static void addThemeListener(Consumer<Boolean> listener) {
        if (listener != null) {
            THEME_LISTENERS.add(listener);
        }
    }

    public static void removeThemeListener(Consumer<Boolean> listener) {
        THEME_LISTENERS.remove(listener);
    }

    public static void apply(Scene scene) {
        apply(scene, isEffectiveDark());
    }

    public static void apply(Scene scene, ThemeMode mode) {
        setMode(mode);
        apply(scene, isEffectiveDark());
    }

    public static void apply(Scene scene, boolean darkMode) {
        if (scene == null) return;
        synchronized (TRACKED_SCENES) {
            TRACKED_SCENES.add(scene);
        }
        String path = darkMode ? "/styles/quitter-dark.css" : "/styles/quitter.css";
        String url = Objects.requireNonNull(QuitterTheme.class.getResource(path)).toExternalForm();
        if (!scene.getStylesheets().equals(List.of(url))) {
            scene.getStylesheets().setAll(url);
        }
        ensureSystemWatcher();
    }

    public static void reapplyAll() {
        boolean dark = isEffectiveDark();
        List<Scene> snapshot;
        synchronized (TRACKED_SCENES) {
            snapshot = List.copyOf(TRACKED_SCENES);
        }
        if (snapshot.isEmpty() && THEME_LISTENERS.isEmpty()) {
            return;
        }
        Runnable task = () -> {
            for (Scene s : snapshot) {
                apply(s, dark);
            }
            for (Consumer<Boolean> listener : THEME_LISTENERS) {
                try {
                    listener.accept(dark);
                } catch (Exception ignored) {}
            }
        };
        try {
            if (Platform.isFxApplicationThread()) {
                task.run();
            } else {
                Platform.runLater(task);
            }
        } catch (IllegalStateException toolkitNotInitialized) {
            if (snapshot.isEmpty()) {
                task.run();
            }
        }
    }

    private static synchronized void ensureSystemWatcher() {
        if (watcherStarted) return;
        watcherStarted = true;
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "quitter-system-theme-watcher");
            t.setDaemon(true);
            return t;
        });
        exec.scheduleWithFixedDelay(() -> {
            if (currentMode != ThemeMode.SYSTEM) return;
            boolean detected = detectSystemDarkMode();
            if (detected != systemDarkCached) {
                systemDarkCached = detected;
                reapplyAll();
            }
        }, 2, 2, TimeUnit.SECONDS);
    }

    public static boolean detectSystemDarkMode() {
        String os = System.getProperty("os.name", "").toLowerCase();
        try {
            if (os.contains("mac")) {
                Process p = new ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle")
                        .redirectErrorStream(true)
                        .start();
                boolean finished = p.waitFor(500, TimeUnit.MILLISECONDS);
                if (!finished) {
                    p.destroyForcibly();
                    return false;
                }
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line = br.readLine();
                    return p.exitValue() == 0 && line != null && line.trim().equalsIgnoreCase("Dark");
                }
            } else if (os.contains("win")) {
                Process p = new ProcessBuilder("reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                        "/v", "AppsUseLightTheme")
                        .redirectErrorStream(true)
                        .start();
                boolean finished = p.waitFor(500, TimeUnit.MILLISECONDS);
                if (!finished) {
                    p.destroyForcibly();
                    return false;
                }
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String out = br.lines().reduce("", (a, b) -> a + "\n" + b);
                    return out.contains("0x0");
                }
            } else {
                Process p = new ProcessBuilder("gsettings", "get", "org.gnome.desktop.interface", "color-scheme")
                        .redirectErrorStream(true)
                        .start();
                boolean finished = p.waitFor(500, TimeUnit.MILLISECONDS);
                if (!finished) {
                    p.destroyForcibly();
                    return false;
                }
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line = br.readLine();
                    return line != null && line.toLowerCase().contains("dark");
                }
            }
        } catch (Exception ignored) {
            return false;
        }
    }
}
