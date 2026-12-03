package id.maudy.snack_app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;

public class NotificationHelper {

    public static final String CHANNEL_CHAT    = "channel_chat";
    public static final String CHANNEL_PESANAN = "channel_pesanan";
    public static final String CHANNEL_ULASAN  = "channel_ulasan";

    private static final int NOTIF_CHAT    = 1001;
    private static final int NOTIF_PESANAN = 1002;
    private static final int NOTIF_ULASAN  = 1003;

    private static final String URL_DB =
            "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";

    public static void buatSemuaChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_CHAT, "Pesan Chat", NotificationManager.IMPORTANCE_HIGH));
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_PESANAN, "Pesanan", NotificationManager.IMPORTANCE_HIGH));
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ULASAN, "Ulasan Produk", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    // ─── Notif Chat ───────────────────────────────────────────────────────────
    public static void tampilkanNotifChat(Context ctx, String namaPengirim, String isiPesan,
                                           String roomId, String lawanId, String lawanNama) {
        Intent intent = new Intent(ctx, RoomChatActivity.class);
        intent.putExtra("ROOM_ID", roomId);
        intent.putExtra("LAWAN_ID", lawanId);
        intent.putExtra("LAWAN_NAMA", lawanNama);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_CHAT, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        kirimNotifikasi(ctx, CHANNEL_CHAT, NOTIF_CHAT,
                "💬 Pesan dari " + namaPengirim,
                isiPesan != null ? isiPesan : "", pi);

        // Simpan ke inbox penerima (currentUid = user yang sedang login = penerima)
        simpanKeFirebase(null, "💬 Pesan dari " + namaPengirim,
                isiPesan != null ? isiPesan : "", "chat", roomId);
    }

    // ─── Notif Status Pesanan (pembeli / targetUid tertentu) ──────────────────
    public static void tampilkanNotifStatusPesanan(Context ctx, String namaProduk, String status) {
        tampilkanNotifStatusPesanan(ctx, namaProduk, status, null);
    }

    public static void tampilkanNotifStatusPesanan(Context ctx, String namaProduk,
                                                   String status, String targetUid) {
        Intent intent = new Intent(ctx, RiwayatTransaksiActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_PESANAN + 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String isi = "Pesanan " + namaProduk + " → " + status;
        kirimNotifikasi(ctx, CHANNEL_PESANAN, NOTIF_PESANAN + 1, "📦 Update Pesanan", isi, pi);
        simpanKeFirebase(targetUid, "📦 Update Pesanan", isi, "pesanan", "");
    }

    // ─── Notif Ulasan Baru (penjual) ──────────────────────────────────────────
    public static void tampilkanNotifUlasan(Context ctx, String namaPembeli, String namaProduk) {
        Intent intent = new Intent(ctx, KelolaProdukActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_ULASAN, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String isi = namaPembeli + " memberi ulasan pada " + namaProduk;
        kirimNotifikasi(ctx, CHANNEL_ULASAN, NOTIF_ULASAN, "⭐ Ulasan Baru", isi, pi);
        simpanKeFirebase(null, "⭐ Ulasan Baru", isi, "ulasan", "");
    }

    // ─── Notif Verifikasi Pembayaran (admin) ──────────────────────────────────
    public static void tampilkanNotifVerifikasiBayar(Context ctx, String namaProduk) {
        String isi = "Bukti pembayaran untuk " + namaProduk + " menunggu verifikasi";
        // Simpan ke inbox admin (uid admin dicari dari Firebase di sini disederhanakan)
        // Notif sistem ke device yang sedang login (bisa admin di device lain via FCM nanti)
        kirimNotifikasi(ctx, CHANNEL_PESANAN, NOTIF_PESANAN + 2,
                "🧾 Bukti Bayar Masuk!", isi,
                android.app.PendingIntent.getActivity(ctx, NOTIF_PESANAN + 2,
                        new android.content.Intent(ctx, MainActivity.class),
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT |
                        android.app.PendingIntent.FLAG_IMMUTABLE));
        simpanKeFirebase(null, "🧾 Bukti Bayar Masuk!", isi, "pesanan", "");
    }

    // ─── Simpan ke Firebase (inbox in-app) ────────────────────────────────────
    // targetUid = null  → simpan ke user yang sedang login (pembeli/penerima)
    // targetUid = "xxx" → simpan ke uid tertentu (misal: penjual)
    private static void simpanKeFirebase(String targetUid, String judul, String isi,
                                          String tipe, String dataId) {
        try {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
            String uid = (targetUid != null && !targetUid.isEmpty())
                    ? targetUid
                    : FirebaseAuth.getInstance().getCurrentUser().getUid();
            DatabaseReference ref = FirebaseDatabase.getInstance(URL_DB)
                    .getReference("Notifikasi").child(uid);
            String id = ref.push().getKey();
            if (id != null) {
                Notifikasi notif = new Notifikasi(id, judul, isi,
                        System.currentTimeMillis(), tipe, dataId);
                ref.child(id).setValue(notif);
            }
        } catch (Exception ignored) {}
    }

    /** Versi khusus untuk pesanan masuk → disimpan ke inbox PENJUAL */
    public static void tampilkanNotifPesananMasuk(Context ctx, String namaPembeli,
                                                   String namaProduk, String idPenjual) {
        Intent intent = new Intent(ctx, PesananMasukActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_PESANAN, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String isi = namaPembeli + " memesan " + namaProduk;
        kirimNotifikasi(ctx, CHANNEL_PESANAN, NOTIF_PESANAN, "🛒 Pesanan Baru Masuk!", isi, pi);
        // Simpan ke inbox PENJUAL, bukan pembeli
        simpanKeFirebase(idPenjual, "🛒 Pesanan Baru Masuk!", isi, "pesanan", "");
    }

    // ─── Internal helper ──────────────────────────────────────────────────────
    private static void kirimNotifikasi(Context ctx, String channelId, int notifId,
                                         String judul, String isi, PendingIntent pi) {
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(judul)
                .setContentText(isi)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(isi))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(ctx).notify(notifId, b.build());
        } catch (SecurityException ignored) {}
    }
}
