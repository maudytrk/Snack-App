package id.maudy.snack_app;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DetailProdukActivity extends AppCompatActivity {

    private ImageView imgGambar;
    private TextView tvHarga, tvNama, tvKategori, tvDeskripsi, tvBadgeSoldOut, tvProdukHabisText, tvStok, tvStokPenjual;
    private LinearLayout llPenjualLayout, llPembeliLayout;
    private Button btnHapus, btnSoldOut, btnEdit, btnTambahStok, btnKurangStok, btnChatPenjual, btnBeli, btnAdminHapus;

    private DatabaseReference databaseRoot, produkRef, mChatRoomsRef;
    private FirebaseAuth mAuth;
    private ValueEventListener detailProdukListener;

    private String idProduk, idPenjual, namaPenjual, currentUid, userRole;
    private Produk produkSakarang;

    // Rating & Ulasan
    private RecyclerView rvUlasan;
    private UlasanAdapter ulasanAdapter;
    private List<Ulasan> listUlasan = new ArrayList<>();
    private Button btnBeriUlasan;
    private TextView tvRataRating, tvJumlahUlasan;
    private RatingBar ratingBarRataRata;
    private DatabaseReference ulasanRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_produk);

        mAuth   = FirebaseAuth.getInstance();
        currentUid = (mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getUid() : "";

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        databaseRoot  = FirebaseDatabase.getInstance(URL_DATABASE).getReference();
        mChatRoomsRef = databaseRoot.child("ChatRooms");

        idProduk = getIntent().getStringExtra("ID_PRODUK");

        // === Bind semua view ===
        imgGambar        = findViewById(R.id.imgDetailGambar);
        tvHarga          = findViewById(R.id.tvDetailHarga);
        tvNama           = findViewById(R.id.tvDetailNama);
        tvKategori       = findViewById(R.id.tvDetailKategori);
        tvDeskripsi      = findViewById(R.id.tvDetailDeskripsi);
        tvBadgeSoldOut   = findViewById(R.id.tvDetailBadgeSoldOut);
        tvProdukHabisText = findViewById(R.id.tvDetailProdukHabis);
        tvStok           = findViewById(R.id.tvDetailStok);
        tvStokPenjual    = findViewById(R.id.tvDetailStokPenjual);
        llPenjualLayout  = findViewById(R.id.llAksiPenjual);
        llPembeliLayout  = findViewById(R.id.llAksiPembeli);
        btnHapus         = findViewById(R.id.btnDetailHapus);
        btnSoldOut       = findViewById(R.id.btnDetailSoldOut);
        btnEdit          = findViewById(R.id.btnDetailEdit);
        btnTambahStok    = findViewById(R.id.btnDetailTambahStok);
        btnKurangStok    = findViewById(R.id.btnDetailKurangStok);
        btnChatPenjual   = findViewById(R.id.btnDetailChatPenjual);
        btnBeli          = findViewById(R.id.btnDetailBeli);
        btnAdminHapus    = findViewById(R.id.btnAdminHapus);

        // === Bind Rating & Ulasan views ===
        rvUlasan         = findViewById(R.id.rvUlasan);
        btnBeriUlasan    = findViewById(R.id.btnBeriUlasan);
        tvRataRating     = findViewById(R.id.tvRataRating);
        tvJumlahUlasan   = findViewById(R.id.tvJumlahUlasan);
        ratingBarRataRata = findViewById(R.id.ratingBarRataRata);

        // === Setup RecyclerView Ulasan ===
        if (rvUlasan != null) {
            ulasanAdapter = new UlasanAdapter(this, listUlasan);
            rvUlasan.setLayoutManager(new LinearLayoutManager(this));
            rvUlasan.setAdapter(ulasanAdapter);
            rvUlasan.setNestedScrollingEnabled(false);
        }

        if (btnBeriUlasan != null) {
            btnBeriUlasan.setVisibility(View.GONE);
            btnBeriUlasan.setOnClickListener(v -> tampilkanDialogUlasan());
        }

        // === Setup tombol aksi (null-safe) ===
        if (btnSoldOut      != null) btnSoldOut.setOnClickListener(v -> setProdukSoldOut());
        if (btnHapus        != null) btnHapus.setOnClickListener(v -> konfirmasiHapusProduk());
        if (btnEdit         != null) btnEdit.setOnClickListener(v -> {
            Intent i = new Intent(DetailProdukActivity.this, EditProdukActivity.class);
            i.putExtra("ID_PRODUK", idProduk);
            startActivity(i);
        });
        if (btnTambahStok   != null) btnTambahStok.setOnClickListener(v ->
                StokHelper.ubahStokDenganPesan(this, produkRef, 1));
        if (btnKurangStok   != null) btnKurangStok.setOnClickListener(v ->
                StokHelper.ubahStokDenganPesan(this, produkRef, -1));
        if (btnChatPenjual  != null) btnChatPenjual.setOnClickListener(v -> bukaRoomChatWhatsAppStyle());
        if (btnAdminHapus != null) btnAdminHapus.setOnClickListener(v -> showDialogHapusAdmin());

        if (btnBeli != null) {
            btnBeli.setOnClickListener(v -> {
                if (mAuth.getCurrentUser() == null) {
                    Toast.makeText(this, "Silakan login untuk membeli", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, LoginActivity.class));
                    return;
                }
                if (produkSakarang == null) return;
                if (produkSakarang.getStok() <= 0) {
                    Toast.makeText(this, "Produk habis terjual", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(DetailProdukActivity.this, CheckoutActivity.class);
                intent.putExtra("ID_PRODUK",    idProduk);
                intent.putExtra("NAMA_PRODUK",  produkSakarang.getNama());
                intent.putExtra("HARGA_DISPLAY",produkSakarang.getHarga());
                intent.putExtra("HARGA_ASLI",   produkSakarang.getHargaAsli());
                intent.putExtra("ID_PENJUAL",   idPenjual);
                startActivity(intent);
            });
        }

        // === Load data produk & ulasan ===
        if (idProduk != null && !idProduk.isEmpty()) {
            produkRef = databaseRoot.child("Produk").child(idProduk);
            ulasanRef = databaseRoot.child("Ulasan").child(idProduk);
            checkUserRoleAndFetchProduk();
            muatUlasan();
        } else {
            Toast.makeText(this, "ID Produk tidak valid", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    // ─── Fetch role user lalu ambil detail produk ─────────────────────────────
    private void checkUserRoleAndFetchProduk() {
        if (!currentUid.isEmpty()) {
            databaseRoot.child("Users").child(currentUid).child("role")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            userRole = snapshot.getValue(String.class);
                            ambilDetailProduk();
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            ambilDetailProduk();
                        }
                    });
        } else {
            ambilDetailProduk();
        }
    }

    private void ambilDetailProduk() {
        detailProdukListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing()) return;
                produkSakarang = snapshot.getValue(Produk.class);
                if (produkSakarang == null) { finish(); return; }

                idPenjual = produkSakarang.getIdPenjual();
                tampilkanDetailProduk(produkSakarang);
                ambilNamaPenjual(idPenjual);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        produkRef.addValueEventListener(detailProdukListener);
    }

    private void tampilkanDetailProduk(Produk p) {
        if (tvNama      != null) tvNama.setText(p.getNama());
        if (tvKategori  != null) tvKategori.setText(p.getKategori());
        if (tvDeskripsi != null) tvDeskripsi.setText(p.getDeskripsi());
        if (tvHarga       != null) tvHarga.setText("Rp " + p.getHarga());
        if (tvStok        != null) tvStok.setText("Stok: " + p.getStok());
        if (tvStokPenjual != null) tvStokPenjual.setText(String.valueOf(p.getStok()));

        // Gambar
        if (imgGambar != null && p.getGambarBase64() != null && !p.getGambarBase64().isEmpty()) {
            try {
                byte[] bytes = Base64.decode(p.getGambarBase64(), Base64.DEFAULT);
                Bitmap bm = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bm != null) imgGambar.setImageBitmap(bm);
            } catch (Exception ignored) {}
        }

        // Status sold out
        boolean habis = p.getStok() <= 0;
        if (tvBadgeSoldOut    != null) tvBadgeSoldOut.setVisibility(habis ? View.VISIBLE : View.GONE);
        if (tvProdukHabisText != null) tvProdukHabisText.setVisibility(habis ? View.VISIBLE : View.GONE);

        // Tombol sesuai role
        applyRoleVisibility(habis);
    }

    private void applyRoleVisibility(boolean habis) {
        if (llPenjualLayout == null || llPembeliLayout == null) return;

        boolean isPenjual = currentUid.equals(idPenjual);
        boolean isAdmin   = "admin".equals(userRole);

        if (isAdmin) {
            if (btnAdminHapus != null) btnAdminHapus.setVisibility(View.VISIBLE);
            llPenjualLayout.setVisibility(View.GONE);
            llPembeliLayout.setVisibility(View.GONE);
        } else if (isPenjual) {
            llPenjualLayout.setVisibility(View.VISIBLE);
            llPembeliLayout.setVisibility(View.GONE);
        } else {
            llPenjualLayout.setVisibility(View.GONE);
            if (!habis) {
                llPembeliLayout.setVisibility(View.VISIBLE);
                if (btnBeli          != null) btnBeli.setVisibility(View.VISIBLE);
                if (tvProdukHabisText != null) tvProdukHabisText.setVisibility(View.GONE);
            } else {
                llPembeliLayout.setVisibility(View.VISIBLE);
                if (btnBeli          != null) btnBeli.setVisibility(View.GONE);
                if (tvProdukHabisText != null) tvProdukHabisText.setVisibility(View.VISIBLE);
            }
        }
    }

    private void ambilNamaPenjual(String uid) {
        if (uid == null) return;
        databaseRoot.child("Users").child(uid).child("nama")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        namaPenjual = snapshot.getValue(String.class);
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // ─── Rating & Ulasan ─────────────────────────────────────────────────────
    private void muatUlasan() {
        if (ulasanRef == null) return;
        ulasanRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing()) return;
                listUlasan.clear();
                float total = 0;
                int count   = 0;
                for (DataSnapshot snap : snapshot.getChildren()) {
                    Ulasan u = snap.getValue(Ulasan.class);
                    if (u != null) {
                        listUlasan.add(u);
                        total += u.getRating();
                        count++;
                    }
                }
                if (ulasanAdapter != null) ulasanAdapter.notifyDataSetChanged();

                if (count > 0) {
                    float rata = total / count;
                    if (tvRataRating     != null) tvRataRating.setText(String.format(Locale.getDefault(), "%.1f", rata));
                    if (ratingBarRataRata != null) ratingBarRataRata.setRating(rata);
                    if (tvJumlahUlasan   != null) tvJumlahUlasan.setText(count + " ulasan");
                } else {
                    if (tvRataRating     != null) tvRataRating.setText("0.0");
                    if (ratingBarRataRata != null) ratingBarRataRata.setRating(0);
                    if (tvJumlahUlasan   != null) tvJumlahUlasan.setText("Belum ada ulasan");
                }
                cekTombolUlasan();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void cekTombolUlasan() {
        if (btnBeriUlasan == null || mAuth.getCurrentUser() == null || currentUid.isEmpty()) return;
        if (currentUid.equals(idPenjual)) { btnBeriUlasan.setVisibility(View.GONE); return; }

        // Sudah beri ulasan?
        for (Ulasan u : listUlasan) {
            if (currentUid.equals(u.getIdPembeli())) {
                btnBeriUlasan.setVisibility(View.GONE);
                return;
            }
        }

        // Cek apakah sudah pernah beli
        databaseRoot.child("Transaksi").orderByChild("idPembeli").equalTo(currentUid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        boolean sudahBeli = false;
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            String pid = snap.child("idProduk").getValue(String.class);
                            if (idProduk != null && idProduk.equals(pid)) { sudahBeli = true; break; }
                        }
                        if (btnBeriUlasan != null)
                            btnBeriUlasan.setVisibility(sudahBeli ? View.VISIBLE : View.GONE);
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void tampilkanDialogUlasan() {
        Dialog dialog = new Dialog(this);
        View v = getLayoutInflater().inflate(R.layout.dialog_beri_ulasan, null);
        dialog.setContentView(v);
        if (dialog.getWindow() != null)
            dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        RatingBar rb     = v.findViewById(R.id.ratingBarDialog);
        EditText  et     = v.findViewById(R.id.etKomentarDialog);
        Button    btnKirim = v.findViewById(R.id.btnKirimUlasan);
        Button    btnBatal = v.findViewById(R.id.btnBatalUlasan);

        if (btnBatal != null) btnBatal.setOnClickListener(x -> dialog.dismiss());
        if (btnKirim != null) btnKirim.setOnClickListener(x -> {
            float rating  = rb != null ? rb.getRating() : 0;
            String komentar = et != null ? et.getText().toString().trim() : "";
            if (rating == 0) { Toast.makeText(this, "Pilih bintang rating dulu", Toast.LENGTH_SHORT).show(); return; }
            if (komentar.isEmpty()) { Toast.makeText(this, "Tulis komentar dulu", Toast.LENGTH_SHORT).show(); return; }

            databaseRoot.child("Users").child(currentUid).child("nama")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String namaFinal = snapshot.getValue(String.class);
                            final String namaUser = (namaFinal != null) ? namaFinal : "Pengguna";
                            String idU = ulasanRef.push().getKey();
                            Ulasan ulasan = new Ulasan(idU, currentUid, namaUser, rating, komentar, System.currentTimeMillis());
                            if (idU != null) {
                                ulasanRef.child(idU).setValue(ulasan)
                                        .addOnSuccessListener(a -> {
                                            // Notifikasi ke penjual bahwa ada ulasan baru
                                            NotificationHelper.tampilkanNotifUlasan(
                                                    DetailProdukActivity.this,
                                                    namaUser,
                                                    produkSakarang != null ? produkSakarang.getNama() : "produk");
                                            Toast.makeText(DetailProdukActivity.this, "Ulasan terkirim!", Toast.LENGTH_SHORT).show();
                                            dialog.dismiss();
                                        });
                            }
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });
        });
        dialog.show();
    }

    // ─── Aksi Penjual ────────────────────────────────────────────────────────
    private void setProdukSoldOut() {
        if (produkRef == null) return;
        Map<String, Object> upd = new HashMap<>();
        upd.put("stok", 0);
        upd.put("status", "Sold Out");
        produkRef.updateChildren(upd).addOnSuccessListener(a ->
                Toast.makeText(this, "Produk ditandai habis", Toast.LENGTH_SHORT).show());
    }

    private void konfirmasiHapusProduk() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Produk")
                .setMessage("Yakin ingin menghapus produk ini?")
                .setPositiveButton("Ya, Hapus", (d, w) -> {
                    if (produkRef != null) produkRef.removeValue().addOnSuccessListener(a -> {
                        Toast.makeText(this, "Produk dihapus", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                })
                .setNegativeButton("Batal", null).show();
    }

    private void showDialogHapusAdmin() {
        EditText etAlasan = new EditText(this);
        etAlasan.setHint("Tulis alasan penghapusan...");
        new AlertDialog.Builder(this)
                .setTitle("Hapus Postingan (Admin)")
                .setView(etAlasan)
                .setPositiveButton("Hapus", (d, w) -> prosesHapusAdmin(etAlasan.getText().toString().trim()))
                .setNegativeButton("Batal", null).show();
    }

    private void prosesHapusAdmin(String alasan) {
        if (produkSakarang == null || produkRef == null) return;
        String pesan = "Postingan \"" + produkSakarang.getNama() + "\" dihapus Admin.\nAlasan: " + alasan;
        produkRef.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                kirimPesanOtomatis(idPenjual, pesan);
                Toast.makeText(this, "Postingan dihapus", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void kirimPesanOtomatis(String targetUid, String pesan) {
        if (currentUid.isEmpty() || targetUid == null) return;
        String roomId = currentUid.compareTo(targetUid) < 0
                ? currentUid + "_" + targetUid : targetUid + "_" + currentUid;
        String msgId = mChatRoomsRef.child(roomId).child("messages").push().getKey();
        if (msgId == null) return;
        Message msg = new Message(msgId, currentUid, pesan, System.currentTimeMillis());
        mChatRoomsRef.child(roomId).child("messages").child(msgId).setValue(msg);
        Map<String, Object> info = new HashMap<>();
        info.put("lastMessage", pesan);
        info.put("timestamp", System.currentTimeMillis());
        mChatRoomsRef.child(roomId).updateChildren(info);
    }

    private void bukaRoomChatWhatsAppStyle() {
        if (mAuth.getCurrentUser() == null) { startActivity(new Intent(this, LoginActivity.class)); return; }
        if (idPenjual == null) return;
        String roomId = currentUid.compareTo(idPenjual) < 0
                ? currentUid + "_" + idPenjual : idPenjual + "_" + currentUid;
        Intent intent = new Intent(this, RoomChatActivity.class);
        intent.putExtra("ROOM_ID",    roomId);
        intent.putExtra("LAWAN_ID",   idPenjual);
        intent.putExtra("LAWAN_NAMA", namaPenjual != null ? namaPenjual : "Penjual");
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (produkRef != null && detailProdukListener != null)
            produkRef.removeEventListener(detailProdukListener);
    }
}