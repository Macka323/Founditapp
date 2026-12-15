package com.example.foundit;

import android.app.Application;

/**
 * Application entry point that applies the user's saved Light/Dark/System theme on startup.
 */
public class FoundItApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.applySavedTheme(this);
    }
}
