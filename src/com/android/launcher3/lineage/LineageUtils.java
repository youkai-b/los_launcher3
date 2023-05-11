package com.android.launcher3.lineage;

import com.android.launcher3.LauncherPrefs;
import static com.android.launcher3.util.Executors.MODEL_EXECUTOR;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.hardware.biometrics.BiometricManager.Authenticators;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.android.launcher3.LauncherModel;
import com.android.launcher3.R;

public class LineageUtils {

    private static final long WAIT_BEFORE_RESTART = 250;
    
    public static final String GSA_PACKAGE = "com.google.android.googlequicksearchbox";
    public static final String LENS_SHARE_ACTIVITY = "com.google.android.apps.search.lens.LensShareEntryPointActivity";
    public static final String LENS_ACTIVITY = "com.google.android.apps.lens.MainActivity";
    public static final String LENS_URI = "google://lens";
    public static final String KEY_DOCK_SEARCH = "pref_dock_search";
    public static final String KEY_DOCK_MUSIC_SEARCH = "pref_dock_music_search";
    public static final String KEY_FORCE_MONOCHROME_ICONS = "pref_forced_monochrome_icons";

    public static boolean isPackageEnabled(Context context, String pkgName) {
        try {
            ApplicationInfo ai = context.getPackageManager().getApplicationInfo(pkgName, 0);
            return ai.enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean isGSAEnabled(Context context) {
        return isPackageEnabled(context, GSA_PACKAGE);
    }

    /**
     * Shows authentication screen to confirm credentials (pin, pattern or password) for the current
     * user of the device.
     *
     * @param context The {@code Context} used to get {@code KeyguardManager} service
     * @param title the {@code String} which will be shown as the pompt title
     * @param successRunnable The {@code Runnable} which will be executed if the user does not setup
     *                        device security or if lock screen is unlocked
     */
    public static void showLockScreen(Context context, String title, Runnable successRunnable) {
        if (hasSecureKeyguard(context)) {
            final BiometricPrompt.AuthenticationCallback authenticationCallback =
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                    BiometricPrompt.AuthenticationResult result) {
                            successRunnable.run();
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            //Do nothing
                        }
            };

            final BiometricPrompt bp = new BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG |
                                              Authenticators.DEVICE_CREDENTIAL)
                    .build();

            final Handler handler = new Handler(Looper.getMainLooper());
            bp.authenticate(new CancellationSignal(),
                    runnable -> handler.post(runnable),
                    authenticationCallback);
        } else {
            // Notify the user a secure keyguard is required for protected apps,
            // but allow to set hidden apps
            Toast.makeText(context, R.string.trust_apps_no_lock_error, Toast.LENGTH_LONG)
                .show();
            successRunnable.run();
        }
    }

    public static boolean hasSecureKeyguard(Context context) {
        final KeyguardManager keyguardManager = context.getSystemService(KeyguardManager.class);
        return keyguardManager != null && keyguardManager.isKeyguardSecure();
    }

    public static void restart(final Context context) {
        MODEL_EXECUTOR.execute(() -> {
            try {
                Thread.sleep(WAIT_BEFORE_RESTART);
            } catch (Exception ignored) {
            }
            android.os.Process.killProcess(android.os.Process.myPid());
        });
    }

    /**
     * @param context the context to use for resources
     * @return true if the user is currently using gesture navigation 
     */
    public static boolean isUsingGestureNav(Context context) {
        final Resources res = context.getResources();
        final int resID = res.getIdentifier(
            "config_navBarInteractionMode", "integer", "android");
        return res.getInteger(resID) == 2;
    }

    public static boolean showQSB(Context context) {
        return isGSAEnabled(context) && isQSBEnabled(context);
    }

    private static boolean isQSBEnabled(Context context) {
        SharedPreferences prefs = LauncherPrefs.getPrefs(context.getApplicationContext());
        return prefs.getBoolean(KEY_DOCK_SEARCH, true);
    }

    public static boolean isMusicSearchEnabled(Context context) {
        SharedPreferences prefs = LauncherPrefs.getPrefs(context.getApplicationContext());
        return prefs.getBoolean(KEY_DOCK_MUSIC_SEARCH, false);
    }

    public static boolean enableMonoChromeThemedIcons(Context context) {
    	SharedPreferences prefs = LauncherPrefs.getPrefs(context.getApplicationContext());
    	return prefs.getBoolean(KEY_FORCE_MONOCHROME_ICONS, false);
    }
}
