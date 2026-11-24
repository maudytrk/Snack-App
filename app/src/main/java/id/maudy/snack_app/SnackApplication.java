package id.maudy.snack_app;

import android.app.Application;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.firebase.auth.FirebaseAuth;

public class SnackApplication extends Application {

    private static final String PREF_NAME       = "SnackSessionPrefs";
    private static final String KEY_LAST_BG     = "last_background_time";
    private static final long   TIMEOUT_MS      = 10 * 60 * 1000L; // 10 menit

    private int activityCount = 0;   // jumlah Activity yang sedang visible
    private boolean isBackground = false;

    @Override
    public void onCreate() {
        super.onCreate();

        // Selalu mode terang
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        // Daftarkan semua notification channel
        NotificationHelper.buatSemuaChannel(this);

        // Pantau siklus semua Activity untuk deteksi foreground/background
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity a, Bundle b) {}

            @Override
            public void onActivityStarted(Activity a) {
                activityCount++;
                if (isBackground) {
                    // App kembali ke foreground — cek session
                    isBackground = false;
                    cekSessionTimeout(a);
                }
            }

            @Override
            public void onActivityResumed(Activity a) {}

            @Override
            public void onActivityPaused(Activity a) {}

            @Override
            public void onActivityStopped(Activity a) {
                activityCount--;
                if (activityCount == 0) {
                    // App masuk background — simpan timestamp sekarang
                    isBackground = true;
                    simpanWaktuBackground();
                }
            }

            @Override
            public void onActivitySaveInstanceState(Activity a, Bundle b) {}

            @Override
            public void onActivityDestroyed(Activity a) {}
        });
    }

    /** Simpan waktu saat app masuk background */
    private void simpanWaktuBackground() {
        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_BG, System.currentTimeMillis())
                .apply();
    }

    /** Cek apakah sudah lebih dari 10 menit sejak terakhir buka app */
    private void cekSessionTimeout(Activity activity) {
        // Kalau belum login, tidak perlu cek
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        // Kalau sudah di halaman login/register, skip
        if (activity instanceof LoginActivity || activity instanceof RegisterActivity) return;

        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        long lastBg = prefs.getLong(KEY_LAST_BG, 0L);
        if (lastBg == 0L) return; // belum pernah background

        long selisih = System.currentTimeMillis() - lastBg;
        if (selisih >= TIMEOUT_MS) {
            // Sesi habis → logout
            FirebaseAuth.getInstance().signOut();

            // Reset timestamp
            prefs.edit().remove(KEY_LAST_BG).apply();

            // Arahkan ke LoginActivity, tutup semua Activity sebelumnya
            new Handler(Looper.getMainLooper()).post(() -> {
                Intent intent = new Intent(activity, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                android.widget.Toast.makeText(
                        this,
                        "Sesi berakhir. Silakan login kembali.",
                        android.widget.Toast.LENGTH_LONG
                ).show();
            });
        }
    }

    /** Dipanggil manual saat user logout sendiri (reset timer) */
    public static void resetSession(Application app) {
        app.getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_BG)
                .apply();
    }
}
