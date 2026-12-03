package com.quitter.desktop.ui;

import com.quitter.desktop.ui.QuitterTheme.ThemeMode;
import javafx.geometry.Pos;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import java.util.function.Consumer;

/**
 * Compact 3-mode theme switcher (System Auto / Light / Dark) that stays synced with QuitterTheme.
 */
public class ThemeSwitcherControl extends HBox {

    private final ToggleButton systemBtn = new ToggleButton("Auto");
    private final ToggleButton lightBtn = new ToggleButton("☀ Light");
    private final ToggleButton darkBtn = new ToggleButton("🌙 Dark");
    private final ToggleGroup group = new ToggleGroup();

    public ThemeSwitcherControl(Consumer<ThemeMode> onModeSelected) {
        getStyleClass().add("theme-segmented");
        setAlignment(Pos.CENTER);
        setSpacing(2);

        setupButton(systemBtn, ThemeMode.SYSTEM, "Adapt automatically to system Light/Dark appearance", onModeSelected);
        setupButton(lightBtn, ThemeMode.LIGHT, "Always use Pastel Light theme", onModeSelected);
        setupButton(darkBtn, ThemeMode.DARK, "Always use Soft Plum Dark theme", onModeSelected);

        getChildren().addAll(systemBtn, lightBtn, darkBtn);
        syncSelection(QuitterTheme.getMode());

        QuitterTheme.addThemeListener(ignored -> syncSelection(QuitterTheme.getMode()));
    }

    private void setupButton(ToggleButton btn, ThemeMode mode, String tooltip, Consumer<ThemeMode> onModeSelected) {
        btn.setToggleGroup(group);
        btn.getStyleClass().add("theme-chip");
        btn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btn, Priority.ALWAYS);
        btn.setTooltip(new Tooltip(tooltip));
        btn.setOnAction(e -> {
            if (!btn.isSelected()) {
                btn.setSelected(true);
                return;
            }
            QuitterTheme.setMode(mode);
            if (onModeSelected != null) {
                onModeSelected.accept(mode);
            }
        });
    }

    public final void syncSelection(ThemeMode mode) {
        switch (mode) {
            case LIGHT -> lightBtn.setSelected(true);
            case DARK -> darkBtn.setSelected(true);
            default -> systemBtn.setSelected(true);
        }
    }
}
