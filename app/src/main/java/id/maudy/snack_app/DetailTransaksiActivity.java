package id.maudy.snack_app;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class DetailTransaksiActivity extends AppCompatActivity {

    private static final String URL_DB =
            "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private TextView tvStatus, tvNamaProduk, tvJumlah, tvTotal, tvMetode, tvTanggal;
    private TextView tvNoResi;
    private ProgressBar progressPesanan;
    private ImageView imgBukti;
    private LinearLayout llBuktiBayar, llNoResi, llProgressSteps;
    private Button btnAksi, btnAksiKedua;

    private DatabaseReference mDatabase;
    private String idTransaksi, currentUid, currentRole = "pembeli";
    private Transaksi transaksi;
    private final SimpleDateFormat sdf =
            new SimpleDateFormat("dd MMM HH:mm", new Locale("id", "ID"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_transaksi);

        tvStatus      = findViewById(R.id.tvDetailStatus);
        tvNamaProduk  = findViewById(R.id.tvDetailNamaProduk);
        tvJumlah      = findViewById(R.id.tvDetailJumlah);
        tvTotal       = findViewById(R.id.tvDetailTotal);
        tvMetode      = findViewById(R.id.tvDetailMetode);
        tvTanggal       = findViewById(R.id.tvDetailTanggal);
        progressPesanan = findViewById(R.id.progressDetailPesanan);
        llProgressSteps = findViewById(R.id.llProgressSteps);
        tvNoResi        = findViewById(R.id.tvDetailNoResi);
        imgBukti      = findViewById(R.id.imgDetailBukti);
        llBuktiBayar  = findViewById(R.id.llBuktiBayar);
        llNoResi      = findViewById(R.id.llNoResi);
        btnAksi       = findViewById(R.id.btnAksiUtama);
        btnAksiKedua  = findViewById(R.id.btnAksiKedua);

        findViewById(R.id.btnDetailBack).setOnClickListener(v -> finish());

        mDatabase    = FirebaseDatabase.getInstance(URL_DB).getReference();
        idTransaksi  = getIntent().getStringExtra("ID_TRANSAKSI");
        currentUid   = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

        // Cek role user dari Firebase
        mDatabase.child("Users").child(currentUid).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot s) {
                        String role = s.getValue(String.class);
                        currentRole = (role != null) ? role : "pembeli";
                        muatTransaksi();
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) { muatTransaksi(); }
                });
    }

    private void muatTransaksi() {
        mDatabase.child("Transaksi").child(idTransaksi)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot s) {
                        if (isFinishing()) return;
                        transaksi = s.getValue(Transaksi.class);
                        if (transaksi != null) tampilkanData();
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
    }

    private void tampilkanData() {
        // Info dasar
        tvStatus.setText(Transaksi.labelStatus(transaksi.status));
        tvNamaProduk.setText("Produk: " + transaksi.namaProduk);
        tvJumlah.setText("Jumlah: " + transaksi.jumlah + " pcs");
        tvTotal.setText("Total: Rp " + transaksi.totalBayar);
        tvMetode.setText("Metode: " + (transaksi.metodePembayaran != null
                ? transaksi.metodePembayaran : "–"));
        tvTanggal.setText("Tanggal: " + transaksi.tanggal);

        // No Resi
        if (transaksi.noResi != null && !transaksi.noResi.isEmpty()) {
            llNoResi.setVisibility(View.VISIBLE);
            tvNoResi.setText(transaksi.noResi);
        }

        // Foto bukti bayar
        if (transaksi.buktiBayar != null && !transaksi.buktiBayar.isEmpty()) {
            llBuktiBayar.setVisibility(View.VISIBLE);
            try {
                byte[] bytes = Base64.decode(transaksi.buktiBayar, Base64.DEFAULT);
                Bitmap bm = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                imgBukti.setImageBitmap(bm);
            } catch (Exception ignored) {}
        }

        // Progres Stepper
        tampilkanProgresPesanan();

        // Tombol aksi berdasarkan role + status
        aturTombolAksi();
    }

    /** Tampilkan stepper 7 tahap progres pesanan secara real-time */
    private void tampilkanProgresPesanan() {
        llProgressSteps.removeAllViews();

        if (Transaksi.isDibatalkan(transaksi.status)) {
            progressPesanan.setVisibility(View.GONE);
            tambahBarisProgres("❌", "Pesanan Dibatalkan", fmt(transaksi.timestamp), true, false, 0xFFF44336);
            return;
        }

        progressPesanan.setVisibility(View.VISIBLE);
        int currentStep = Transaksi.progresStep(transaksi.status);
        progressPesanan.setProgress(currentStep);

        String[] judulStep = {
                "Order Dibuat",
                "Bukti Pembayaran Dikirim",
                "Pembayaran Dikonfirmasi Admin",
                "Pesanan Dibuat Penjual",
                "Pesanan Sedang Dikirim",
                "Barang Diterima Pembeli",
                "Transaksi Selesai"
        };
        long[] tsStep = {
                transaksi.timestamp,
                transaksi.tsBuktDikirim,
                transaksi.tsPembayaranOK,
                transaksi.tsDibuat,
                transaksi.tsDikirim,
                transaksi.tsDiterima,
                transaksi.tsSelesai
        };

        for (int i = 0; i < judulStep.length; i++) {
            int stepNum = i + 1;
            boolean done = stepNum < currentStep || (stepNum == currentStep && currentStep == 7) || tsStep[i] > 0;
            boolean active = (stepNum == currentStep && currentStep < 7);

            String ikon = done ? "✅" : (active ? "🟠" : "⚪");
            String waktu = tsStep[i] > 0
                    ? fmt(tsStep[i])
                    : (active ? "Sedang berlangsung" : "Menunggu");
            int warna = done ? 0xFF2E7D32 : (active ? 0xFFE65100 : 0xFF9E9E9E);

            tambahBarisProgres(ikon, judulStep[i], waktu, done || active, active, warna);
        }
    }

    private void tambahBarisProgres(String ikon, String judul, String waktu,
                                    boolean bold, boolean highlightBg, int warnaTeks) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(12, 10, 12, 10);
        if (highlightBg) {
            row.setBackgroundColor(0xFFFFF8E1);
        }

        TextView tvIkon = new TextView(this);
        tvIkon.setText(ikon);
        tvIkon.setTextSize(14f);
        tvIkon.setPadding(0, 0, 14, 0);

        TextView tvJudul = new TextView(this);
        tvJudul.setText(judul);
        tvJudul.setTextSize(13f);
        tvJudul.setTextColor(bold ? warnaTeks : 0xFF9E9E9E);
        if (bold) tvJudul.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lpJudul = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvJudul.setLayoutParams(lpJudul);

        TextView tvWaktu = new TextView(this);
        tvWaktu.setText(waktu);
        tvWaktu.setTextSize(11f);
        tvWaktu.setTextColor(bold ? 0xFF555555 : 0xFFBDBDBD);

        row.addView(tvIkon);
        row.addView(tvJudul);
        row.addView(tvWaktu);
        llProgressSteps.addView(row);
    }

    private void aturTombolAksi() {
        btnAksi.setVisibility(View.GONE);
        btnAksiKedua.setVisibility(View.GONE);
        String s = transaksi.status;

        if ("pembeli".equals(currentRole) || currentUid.equals(transaksi.idPembeli)) {
            // ── PEMBELI ──────────────────────────────────────
            if (Transaksi.isMenungguBayar(s)) {
                tampilBtn(btnAksi, "💳 Upload Bukti Pembayaran", v -> bukaHalamanBayar());
            } else if (Transaksi.STATUS_DIKIRIM.equals(s)) {
                tampilBtn(btnAksi, "✅ Barang Sudah Diterima", v -> konfirmasiTerima());
            }

        } else if ("penjual".equals(currentRole) || currentUid.equals(transaksi.idPenjual)) {
            // ── PENJUAL ──────────────────────────────────────
            if (Transaksi.STATUS_BAYAR_OK.equals(s)) {
                tampilBtn(btnAksi, "🍳 Pesanan Dibuat",
                        v -> updateStatus(Transaksi.STATUS_DIBUAT, "tsDibuat",
                                "Pesanan sedang dibuat oleh penjual"));
            } else if (Transaksi.STATUS_DIBUAT.equals(s)) {
                tampilBtn(btnAksi, "🚚 Pesanan Sedang Dikirim",
                        v -> prosesPengirimanTanpaResi());
            }

        } else if ("admin".equals(currentRole)) {
            // ── ADMIN ──────────────────────────────────────
            if (Transaksi.STATUS_BUKTI_DIKIRIM.equals(s)) {
                tampilBtn(btnAksi, "✅ Konfirmasi Pembayaran",
                        v -> konfirmasiPembayaranAdmin());
                tampilBtn(btnAksiKedua, "❌ Tolak Pembayaran",
                        v -> updateStatus(Transaksi.STATUS_MENUNGGU_BAYAR, null, "Pembayaran ditolak"));
            } else if (Transaksi.STATUS_DITERIMA.equals(s)) {
                tampilBtn(btnAksi, "💸 Cairkan Dana ke Penjual",
                        v -> cairkanDana());
            }
        }
    }

    // ─── Aksi-aksi ──────────────────────────────────────────────────────────

    private void bukaHalamanBayar() {
        android.content.Intent i = new android.content.Intent(this, PembayaranActivity.class);
        i.putExtra("ID_TRANSAKSI", idTransaksi);
        i.putExtra("ID_PENJUAL",   transaksi.idPenjual);
        i.putExtra("NAMA_PRODUK",  transaksi.namaProduk);
        i.putExtra("TOTAL_BAYAR",  transaksi.totalBayar);
        startActivity(i);
    }

    private void konfirmasiTerima() {
        new AlertDialog.Builder(this)
                .setTitle("Konfirmasi Penerimaan")
                .setMessage("Apakah barang sudah diterima dengan baik?")
                .setPositiveButton("Ya, Sudah Diterima", (d, w) ->
                        updateStatus(Transaksi.STATUS_DITERIMA, "tsDiterima",
                                "barang diterima"))
                .setNegativeButton("Belum", null)
                .show();
    }

    /** Admin ACC pembayaran → status menjadi Pembayaran Dikonfirmasi agar penjual bisa klik Pesanan Dibuat */
    private void konfirmasiPembayaranAdmin() {
        long now = System.currentTimeMillis();
        Map<String, Object> upd = new HashMap<>();
        upd.put("status",         Transaksi.STATUS_BAYAR_OK);
        upd.put("tsPembayaranOK", now);

        mDatabase.child("Transaksi").child(idTransaksi).updateChildren(upd)
                .addOnSuccessListener(a -> {
                    NotificationHelper.tampilkanNotifStatusPesanan(
                            this, transaksi.namaProduk,
                            "Pembayaran dikonfirmasi, menunggu penjual membuat pesanan",
                            transaksi.idPembeli);
                    NotificationHelper.tampilkanNotifStatusPesanan(
                            this, transaksi.namaProduk,
                            "Pembayaran sudah di-ACC admin, silakan klik Pesanan Dibuat",
                            transaksi.idPenjual);
                    Toast.makeText(this, "Pembayaran dikonfirmasi! Penjual dapat memproses pesanan.", Toast.LENGTH_SHORT).show();
                });
    }

    /** Penjual klik Pesanan Sedang Dikirim setelah pesanan jadi (tanpa nomor resi) */
    private void prosesPengirimanTanpaResi() {
        long now = System.currentTimeMillis();
        Map<String, Object> upd = new HashMap<>();
        upd.put("status",    Transaksi.STATUS_DIKIRIM);
        upd.put("tsDikirim", now);

        mDatabase.child("Transaksi").child(idTransaksi).updateChildren(upd)
                .addOnSuccessListener(a -> {
                    NotificationHelper.tampilkanNotifStatusPesanan(
                            this, transaksi.namaProduk, "Pesanan Anda sedang dikirim",
                            transaksi.idPembeli);
                    Toast.makeText(this, "Status diperbarui: Pesanan sedang dikirim!", Toast.LENGTH_SHORT).show();
                });
    }

    private void cairkanDana() {
        new AlertDialog.Builder(this)
                .setTitle("Cairkan Dana")
                .setMessage("Dana Rp " + transaksi.hargaProduk + " akan dicairkan ke penjual. Lanjutkan?")
                .setPositiveButton("Ya, Cairkan", (d, w) ->
                        updateStatus(Transaksi.STATUS_SELESAI, "tsSelesai", "dana dicairkan"))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void updateStatus(String statusBaru, String tsKey, String pesanNotif) {
        long now = System.currentTimeMillis();
        Map<String, Object> upd = new HashMap<>();
        upd.put("status", statusBaru);
        if (tsKey != null) upd.put(tsKey, now);

        mDatabase.child("Transaksi").child(idTransaksi).updateChildren(upd)
                .addOnSuccessListener(a -> {
                    String targetUid = Transaksi.STATUS_DITERIMA.equals(statusBaru)
                            ? transaksi.idPenjual : transaksi.idPembeli;
                    NotificationHelper.tampilkanNotifStatusPesanan(
                            this, transaksi.namaProduk, pesanNotif, targetUid);
                    if (Transaksi.STATUS_SELESAI.equals(statusBaru)) {
                        NotificationHelper.tampilkanNotifStatusPesanan(
                                this, transaksi.namaProduk, "Dana telah dicairkan ke penjual",
                                transaksi.idPenjual);
                    }
                    Toast.makeText(this, "Status diperbarui!", Toast.LENGTH_SHORT).show();
                });
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────
    private void tampilBtn(Button btn, String teks, View.OnClickListener l) {
        btn.setVisibility(View.VISIBLE);
        btn.setText(teks);
        btn.setOnClickListener(l);
    }

    private String fmt(long ts) {
        return ts > 0 ? sdf.format(new Date(ts)) : "–";
    }
}
