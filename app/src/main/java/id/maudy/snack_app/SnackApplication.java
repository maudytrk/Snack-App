package id.maudy.snack_app;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class SnackApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Selalu mode terang (dark mode sudah dihapus)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        // Daftarkan semua notification channel
        NotificationHelper.buatSemuaChannel(this);
    }
}
