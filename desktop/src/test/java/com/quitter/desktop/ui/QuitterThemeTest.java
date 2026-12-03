package com.quitter.desktop.ui;

import com.quitter.desktop.ui.QuitterTheme.ThemeMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class QuitterThemeTest {

    private final ThemeMode originalMode = QuitterTheme.getMode();

    @AfterEach
    void restoreMode() {
        QuitterTheme.setMode(originalMode);
    }

    @Test
    void modeSwitchingResolvesLightAndDarkExplicitly() {
        QuitterTheme.setMode(ThemeMode.LIGHT);
        assertFalse(QuitterTheme.isEffectiveDark());

        QuitterTheme.setMode(ThemeMode.DARK);
        assertTrue(QuitterTheme.isEffectiveDark());

        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("unknown"));
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored("dark"));
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("LIGHT"));
    }

    @Test
    void lightAndDarkStylesheetsExistWithRequiredContrastRules() throws IOException {
        String lightCss = readResource("/styles/quitter.css");
        String darkCss = readResource("/styles/quitter-dark.css");

        for (String requiredSelector : new String[]{
                ".label",
                ".radio-button",
                ".check-box",
                ".combo-box-popup .list-view .list-cell",
                ".status-pill-free",
                ".status-pill-reduced",
                ".status-pill-increased",
                ".status-pill-nodata",
                ".sidebar-scroll",
                ".cigarette-count-box",
                ".list-item-card",
                ".chart-plot-background"
        }) {
            assertTrue(lightCss.contains(requiredSelector), "Light CSS missing: " + requiredSelector);
            assertTrue(darkCss.contains(requiredSelector), "Dark CSS missing: " + requiredSelector);
        }
    }

    private String readResource(String path) throws IOException {
        try (InputStream is = QuitterTheme.class.getResourceAsStream(path)) {
            assertNotNull(is, "Missing stylesheet resource: " + path);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
