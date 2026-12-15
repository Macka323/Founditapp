package com.example.foundit;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.MapStyleOptions;

/**
 * Manages Light / Dark / System theme persistence and Google Maps day/night styling.
 */
public final class ThemeManager {

    public static final int MODE_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    public static final int MODE_LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int MODE_DARK = AppCompatDelegate.MODE_NIGHT_YES;

    private static final String PREFS_NAME = "foundit_theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";

    private ThemeManager() {}

    public static int getSavedMode(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int saved = prefs.getInt(KEY_THEME_MODE, MODE_SYSTEM);
        if (saved != MODE_SYSTEM && saved != MODE_LIGHT && saved != MODE_DARK) {
            return MODE_SYSTEM;
        }
        return saved;
    }

    public static void setThemeMode(@NonNull Context context, int mode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_THEME_MODE, mode)
                .apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void applySavedTheme(@NonNull Context context) {
        AppCompatDelegate.setDefaultNightMode(getSavedMode(context));
    }

    public static boolean isDarkMode(@NonNull Context context) {
        int nightModeFlags = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    public static void applyMapStyle(@NonNull Context context, @NonNull GoogleMap googleMap) {
        if (isDarkMode(context)) {
            try {
                googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark));
            } catch (Resources.NotFoundException ignored) {
                googleMap.setMapStyle(null);
            }
        } else {
            googleMap.setMapStyle(null);
        }
    }
}
