package com.mamun.ayna;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

public class AynaApplication extends Application {

    private static final String TAG = "AYNAApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        // Firebase is normally initialized by the Google Services
        // content provider. Keep explicit initialization as a safe fallback.
        FirebaseApp firebaseApp = FirebaseApp.initializeApp(this);
        if (firebaseApp == null) {
            Log.e(TAG, "Firebase default app could not be initialized. Check app/google-services.json.");
            return;
        }

        // App Check must never prevent the app's launcher screen from opening.
        // If provider setup is unavailable on a device/build, log it and allow
        // Firebase initialization and the app UI to continue.
        try {
            FirebaseAppCheck appCheck = FirebaseAppCheck.getInstance(firebaseApp);
            if (BuildConfig.DEBUG) {
                appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                );
            } else {
                appCheck.installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                );
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "App Check provider setup failed; continuing app startup.", error);
        }
    }
}
