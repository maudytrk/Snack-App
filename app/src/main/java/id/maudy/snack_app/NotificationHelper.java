package id.maudy.snack_app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class NotificationHelper {

    // Channel IDs
    public static final String CHANNEL_CHAT    = "channel_chat";
    public static final String CHANNEL_PESANAN = "channel_pesanan";
    public static final String CHANNEL_ULASAN  = "channel_ulasan";

    // Notification IDs (unik per jenis)
    private static final int NOTIF_CHAT    = 1001;
    private static final int NOTIF_PESANAN = 1002;
    private static final int NOTIF_ULASAN  = 1003;

    /**
     * Harus dipanggil sekali saat app start (dari SnackApplication)
     */
    public static void buatSemuaChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);

            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_CHAT, "Pesan Chat",
                    NotificationManager.IMPORTANCE_HIGH));

            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_PESANAN, "Pesanan",
                    NotificationManager.IMPORTANCE_HIGH));

            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ULASAN, "Ulasan Produk",
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    /** Notifikasi pesan chat baru */
    public static void tampilkanNotifChat(Context ctx, String namaPengirim, String isiPesan,
                                           String roomId, String lawanId, String lawanNama) {
        Intent intent = new Intent(ctx, RoomChatActivity.class);
        intent.putExtra("ROOM_ID",    roomId);
        intent.putExtra("LAWAN_ID",   lawanId);
        intent.putExtra("LAWAN_NAMA", lawanNama);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_CHAT, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        kirimNotifikasi(ctx, CHANNEL_CHAT, NOTIF_CHAT,
                "💬 Pesan dari " + namaPengirim,
                isiPesan != null ? isiPesan : "", pi);
    }

    /** Notifikasi pesanan masuk (untuk penjual) */
    public static void tampilkanNotifPesananMasuk(Context ctx, String namaPembeli, String namaProduk) {
        Intent intent = new Intent(ctx, PesananMasukActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_PESANAN, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        kirimNotifikasi(ctx, CHANNEL_PESANAN, NOTIF_PESANAN,
                "🛒 Pesanan Baru Masuk!",
                namaPembeli + " memesan " + namaProduk, pi);
    }

    /** Notifikasi status pesanan berubah (untuk pembeli) */
    public static void tampilkanNotifStatusPesanan(Context ctx, String namaProduk, String status) {
        Intent intent = new Intent(ctx, RiwayatTransaksiActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_PESANAN + 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        kirimNotifikasi(ctx, CHANNEL_PESANAN, NOTIF_PESANAN + 1,
                "📦 Update Pesanan",
                "Pesanan " + namaProduk + " → " + status, pi);
    }

    /** Notifikasi ulasan baru (untuk penjual) */
    public static void tampilkanNotifUlasan(Context ctx, String namaPembeli, String namaProduk) {
        Intent intent = new Intent(ctx, KelolaProdukActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_ULASAN, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        kirimNotifikasi(ctx, CHANNEL_ULASAN, NOTIF_ULASAN,
                "⭐ Ulasan Baru",
                namaPembeli + " memberi ulasan pada " + namaProduk, pi);
    }

    // ─── Internal helper ─────────────────────────────────────────────────────
    private static void kirimNotifikasi(Context ctx, String channelId, int notifId,
                                         String judul, String isi, PendingIntent pi) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(judul)
                .setContentText(isi)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(isi))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(ctx).notify(notifId, builder.build());
        } catch (SecurityException ignored) {
            // POST_NOTIFICATIONS belum diizinkan user (Android 13+)
        }
    }
}
