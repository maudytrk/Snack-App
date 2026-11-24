package id.maudy.snack_app;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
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
    private TextView tvTimeline, tvNoResi;
    private ImageView imgBukti;
    private LinearLayout llBuktiBayar, llNoResi;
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
        tvTanggal     = findViewById(R.id.tvDetailTanggal);
        tvTimeline    = findViewById(R.id.tvTimeline);
        tvNoResi      = findViewById(R.id.tvDetailNoResi);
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

        // Timeline
        StringBuilder sb = new StringBuilder();
        sb.append("✅ Pesanan dibuat: ").append(fmt(transaksi.timestamp)).append("\n");
        if (transaksi.tsBuktDikirim > 0)
            sb.append("📤 Bukti dikirim: ").append(fmt(transaksi.tsBuktDikirim)).append("\n");
        if (transaksi.tsPembayaranOK > 0)
            sb.append("✅ Bayar dikonfirmasi: ").append(fmt(transaksi.tsPembayaranOK)).append("\n");
        if (transaksi.tsDikirim > 0)
            sb.append("🚚 Dikirim: ").append(fmt(transaksi.tsDikirim)).append("\n");
        if (transaksi.tsDiterima > 0)
            sb.append("📦 Diterima: ").append(fmt(transaksi.tsDiterima)).append("\n");
        if (transaksi.tsSelesai > 0)
            sb.append("🎉 Selesai: ").append(fmt(transaksi.tsSelesai)).append("\n");
        tvTimeline.setText(sb.toString().trim());

        // Tombol aksi berdasarkan role + status
        aturTombolAksi();
    }

    private void aturTombolAksi() {
        btnAksi.setVisibility(View.GONE);
        btnAksiKedua.setVisibility(View.GONE);
        String s = transaksi.status;

        if ("pembeli".equals(currentRole) || currentUid.equals(transaksi.idPembeli)) {
            // ── PEMBELI ──────────────────────────────────────
            if (Transaksi.STATUS_MENUNGGU_BAYAR.equals(s)) {
                tampilBtn(btnAksi, "💳 Upload Bukti Pembayaran", v -> bukaHalamanBayar());
            } else if (Transaksi.STATUS_DIKIRIM.equals(s)) {
                tampilBtn(btnAksi, "✅ Barang Sudah Diterima", v -> konfirmasiTerima());
            }

        } else if ("penjual".equals(currentRole) || currentUid.equals(transaksi.idPenjual)) {
            // ── PENJUAL ──────────────────────────────────────
            if (Transaksi.STATUS_BAYAR_OK.equals(s)) {
                tampilBtn(btnAksi, "🚚 Input Nomor Resi & Kirim", v -> dialogInputResi());
            }

        } else if ("admin".equals(currentRole)) {
            // ── ADMIN ──────────────────────────────────────
            if (Transaksi.STATUS_BUKTI_DIKIRIM.equals(s)) {
                tampilBtn(btnAksi, "✅ Konfirmasi Pembayaran",
                        v -> updateStatus(Transaksi.STATUS_BAYAR_OK, "tsPembayaranOK",
                                "pembayaran dikonfirmasi"));
                tampilBtn(btnAksiKedua, "❌ Tolak Pembayaran",
                        v -> updateStatus(Transaksi.STATUS_MENUNGGU_BAYAR, null, "ditolak"));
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

    private void dialogInputResi() {
        EditText et = new EditText(this);
        et.setHint("Contoh: JNE123456789");
        et.setInputType(InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("Input Nomor Resi Pengiriman")
                .setView(et)
                .setPositiveButton("Kirim", (d, w) -> {
                    String resi = et.getText().toString().trim();
                    if (resi.isEmpty()) {
                        Toast.makeText(this, "Nomor resi wajib diisi", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    long now = System.currentTimeMillis();
                    Map<String, Object> upd = new HashMap<>();
                    upd.put("noResi",    resi);
                    upd.put("status",    Transaksi.STATUS_DIKIRIM);
                    upd.put("tsDikirim", now);
                    mDatabase.child("Transaksi").child(idTransaksi).updateChildren(upd)
                            .addOnSuccessListener(a -> {
                                NotificationHelper.tampilkanNotifStatusPesanan(
                                        this, transaksi.namaProduk, "Sedang Dikirim – Resi: " + resi);
                                Toast.makeText(this, "Resi berhasil disimpan!", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Batal", null)
                .show();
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
                    NotificationHelper.tampilkanNotifStatusPesanan(
                            this, transaksi.namaProduk, pesanNotif);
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
