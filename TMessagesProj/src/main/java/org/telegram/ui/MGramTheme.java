package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.Theme;

/**
 * MGram: Material You — the accent color of the day and night themes follows the wallpaper
 * (Android 12+). It is a regular custom accent of the theme, so the rest of the app is tinted
 * by Telegram's own accent system.
 */
public class MGramTheme {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mgram_theme", Context.MODE_PRIVATE);
    }

    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= 31;
    }

    public static boolean isMaterialYou() {
        return isSupported() && prefs().getBoolean("materialYou", false);
    }

    /** The wallpaper color for a dark or light theme. */
    private static int systemAccent(boolean dark) {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx.getColor(dark ? android.R.color.system_accent1_300 : android.R.color.system_accent1_600);
    }

    public static void setMaterialYou(boolean enable) {
        if (!isSupported()) {
            return;
        }
        prefs().edit().putBoolean("materialYou", enable).apply();
        try {
            Theme.ThemeInfo day = Theme.getCurrentTheme();
            Theme.ThemeInfo night = Theme.getCurrentNightTheme();
            if (enable) {
                applyTo(day, false);
                if (night != null && night != day) {
                    applyTo(night, true);
                }
            } else {
                removeFrom(day);
                if (night != null && night != day) {
                    removeFrom(night);
                }
            }
            reapplyActive();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** Called when the app comes to the foreground: follows a new wallpaper. */
    public static void refreshIfNeeded() {
        if (!isMaterialYou()) {
            return;
        }
        try {
            boolean changed = false;
            Theme.ThemeInfo day = Theme.getCurrentTheme();
            Theme.ThemeInfo night = Theme.getCurrentNightTheme();
            changed |= applyTo(day, false);
            if (night != null && night != day) {
                changed |= applyTo(night, true);
            }
            if (changed) {
                reapplyActive();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** @return true if the theme's colors changed */
    private static boolean applyTo(Theme.ThemeInfo theme, boolean dark) {
        if (theme == null || theme.themeAccentsMap == null || theme.getAccent(false) == null) {
            return false; // themes without accents (files, custom) keep their colors
        }
        final String key = theme.getKey();
        final int color = systemAccent(dark || theme.isDark());
        Theme.ThemeAccent accent = null;
        int id = prefs().getInt("accent_" + key, 0);
        if (id != 0) {
            accent = theme.themeAccentsMap.get(id);
        }
        if (accent != null && accent.accentColor == color && theme.currentAccentId == accent.id && prefs().getInt("v_" + key, 0) >= 2) {
            return false;
        }
        if (accent == null) {
            prefs().edit().putInt("prevAccent_" + key, theme.currentAccentId).apply();
            accent = theme.getAccent(true); // a copy of the current accent, now selected
            prefs().edit().putInt("accent_" + key, accent.id).apply();
        }
        accent.accentColor = color;
        accent.accentColor2 = 0;
        if (dark || theme.isDark()) {
            // light own bubbles with dark text, as in the MGram Material 3 design
            Context ctx = ApplicationLoader.applicationContext;
            accent.myMessagesAccentColor = ctx.getColor(android.R.color.system_accent1_100);
            accent.myMessagesGradientAccentColor1 = ctx.getColor(android.R.color.system_accent1_200);
        } else {
            accent.myMessagesAccentColor = 0;
            accent.myMessagesGradientAccentColor1 = 0;
        }
        accent.myMessagesGradientAccentColor2 = 0;
        accent.myMessagesGradientAccentColor3 = 0;
        theme.setCurrentAccentId(accent.id);
        Theme.saveThemeAccents(theme, true, false, false, false);
        prefs().edit().putInt("v_" + key, 2).apply();
        return true;
    }

    private static void removeFrom(Theme.ThemeInfo theme) {
        if (theme == null || theme.themeAccentsMap == null) {
            return;
        }
        final String key = theme.getKey();
        int id = prefs().getInt("accent_" + key, 0);
        int prev = prefs().getInt("prevAccent_" + key, -1);
        Theme.ThemeAccent accent = id != 0 ? theme.themeAccentsMap.get(id) : null;
        if (prev >= 0 && theme.themeAccentsMap.get(prev) != null) {
            theme.setCurrentAccentId(prev);
        }
        if (accent != null) {
            Theme.deleteThemeAccent(theme, accent, true);
        }
        Theme.saveThemeAccents(theme, true, false, false, false);
        prefs().edit().remove("accent_" + key).remove("prevAccent_" + key).apply();
    }

    private static void reapplyActive() {
        Theme.ThemeInfo active = Theme.getActiveTheme();
        if (active != null) {
            Theme.applyTheme(active, Theme.isCurrentThemeNight());
        }
    }
}
