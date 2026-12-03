package id.maudy.snack_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class CheckoutActivity extends AppCompatActivity {

    private TextView tvNamaProduk, tvTotalBayar;
    private EditText etJumlah, etRuangan, etCatatan;
    private Button btnBayar;

    private String idProduk, namaProduk, hargaDisplayStr, hargaAsliStr, idPenjual, currentUid, currentNama;
    private long hargaAsliSatuan, totalBayarSatuan;
    private int stokTersedia = 0;

    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            finish();
            return;
        }
        currentUid = mAuth.getCurrentUser().getUid();

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference();

        // Inisialisasi View
        tvNamaProduk = findViewById(R.id.tvCheckoutNamaProduk);
        tvTotalBayar = findViewById(R.id.tvCheckoutTotalBayar);
        etJumlah = findViewById(R.id.etCheckoutJumlah);
        etRuangan = findViewById(R.id.etCheckoutRuangan);
        etCatatan = findViewById(R.id.etCheckoutCatatan);
        btnBayar = findViewById(R.id.btnProsesCheckout);

        // Ambil data dari Intent
        idProduk = getIntent().getStringExtra("ID_PRODUK");
        namaProduk = getIntent().getStringExtra("NAMA_PRODUK");
        hargaDisplayStr = getIntent().getStringExtra("HARGA_DISPLAY");
        hargaAsliStr = getIntent().getStringExtra("HARGA_ASLI");
        idPenjual = getIntent().getStringExtra("ID_PENJUAL");

        try {
            totalBayarSatuan = Long.parseLong(hargaDisplayStr);
            hargaAsliSatuan = Long.parseLong(hargaAsliStr);
            
            tvNamaProduk.setText(namaProduk);
            updateTotalHarga(1);
        } catch (Exception e) {
            Toast.makeText(this, "Error data produk", Toast.LENGTH_SHORT).show();
            finish();
        }

        // Cek Stok Realtime
        mDatabase.child("Produk").child(idProduk).child("stok").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    stokTersedia = snapshot.getValue(Integer.class);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        // Listener perubahan jumlah
        etJumlah.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().isEmpty()) {
                    int jml = Integer.parseInt(s.toString());
                    updateTotalHarga(jml);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Ambil nama pembeli
        mDatabase.child("Users").child(currentUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    currentNama = snapshot.child("nama").getValue(String.class);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        btnBayar.setOnClickListener(v -> prosesTransaksi());
    }

    private void updateTotalHarga(int jumlah) {
        long total = totalBayarSatuan * jumlah;
        tvTotalBayar.setText(getString(R.string.label_harga_rp, String.valueOf(total)));
    }

    private void prosesTransaksi() {
        String jmlStr = etJumlah.getText().toString().trim();
        String ruangan = etRuangan.getText().toString().trim();
        String catatan = etCatatan.getText().toString().trim();

        if (jmlStr.isEmpty() || Integer.parseInt(jmlStr) < 1) {
            etJumlah.setError("Minimal 1");
            return;
        }

        int jumlah = Integer.parseInt(jmlStr);

        if (ruangan.isEmpty()) {
            etRuangan.setError("Ruangan wajib diisi");
            return;
        }

        if (jumlah > stokTersedia) {
            Toast.makeText(this, "Stok tidak mencukupi (Tersisa: " + stokTersedia + ")", Toast.LENGTH_LONG).show();
            return;
        }

        btnBayar.setEnabled(false);
        btnBayar.setText(R.string.label_memproses);

        String idTransaksi = UUID.randomUUID().toString();
        long timestamp = System.currentTimeMillis();
        String tanggal = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date());

        long totalBayar = totalBayarSatuan * jumlah;
        long totalHargaAsli = hargaAsliSatuan * jumlah;
        long totalBiayaAdmin = totalBayar - totalHargaAsli;

        Transaksi transaksi = new Transaksi(
                idTransaksi,
                idProduk,
                namaProduk,
                currentUid,
                currentNama,
                idPenjual,
                totalHargaAsli,
                totalBiayaAdmin,
                totalBayar,
                "Menunggu Pembayaran",
                timestamp,
                jumlah,
                ruangan,
                catatan,
                tanggal
        );
        transaksi.stokSudahDikurangi = true;

        // Kurangi stok produk secara atomik saat pesanan dibuat agar katalog langsung ter-update
        DatabaseReference produkRef = mDatabase.child("Produk").child(idProduk);
        StokHelper.ubahStok(produkRef, -jumlah, (sukses, stokBaru) -> {
            if (!sukses) {
                btnBayar.setEnabled(true);
                btnBayar.setText(R.string.btn_bayar_sekarang);
                Toast.makeText(CheckoutActivity.this, "Gagal checkout: stok tidak mencukupi!", Toast.LENGTH_LONG).show();
                return;
            }

            mDatabase.child("Transaksi").child(idTransaksi).setValue(transaksi)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            NotificationHelper.tampilkanNotifPesananMasuk(
                                    CheckoutActivity.this,
                                    currentNama != null ? currentNama : "Pembeli",
                                    namaProduk,
                                    idPenjual);
                            Toast.makeText(CheckoutActivity.this, "Pesanan dibuat! Silakan bayar.",
                                    Toast.LENGTH_SHORT).show();
                            Intent bayarIntent = new Intent(CheckoutActivity.this, PembayaranActivity.class);
                            bayarIntent.putExtra("ID_TRANSAKSI", idTransaksi);
                            bayarIntent.putExtra("ID_PENJUAL",   idPenjual);
                            bayarIntent.putExtra("NAMA_PRODUK",  namaProduk);
                            bayarIntent.putExtra("TOTAL_BAYAR",  totalBayar);
                            startActivity(bayarIntent);
                            finish();
                        } else {
                            // Rollback stok jika simpan transaksi gagal
                            StokHelper.ubahStok(produkRef, jumlah, null);
                            btnBayar.setEnabled(true);
                            btnBayar.setText(R.string.btn_bayar_sekarang);
                            Toast.makeText(CheckoutActivity.this, "Gagal membuat transaksi", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}