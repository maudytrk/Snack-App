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

import id.maudy.snack_app.R;

public class DetailProdukActivity extends AppCompatActivity {

    private ImageView imgGambar;
    private TextView tvHarga, tvNama, tvKategori, tvDeskripsi, tvBadgeSoldOut, tvProdukHabisText, tvStok;
    private LinearLayout llPenjualLayout, llPembeliLayout;
    private Button btnHapus, btnSoldOut, btnChatPenjual, btnBeli, btnAdminHapus;

    private DatabaseReference databaseRoot;
    private DatabaseReference produkRef, userRef, mChatRoomsRef;
    private FirebaseAuth mAuth;
    private ValueEventListener detailProdukListener;

    private String idProduk, idPenjual, namaPenjual, currentUid, userRole;
    private Produk produkSakarang;

    // Fields untuk fitur Rating dan Ulasan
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

        mAuth = FirebaseAuth.getInstance();
        currentUid = (mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getUid() : "";

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        databaseRoot = FirebaseDatabase.getInstance(URL_DATABASE).getReference();
        mChatRoomsRef = databaseRoot.child("ChatRooms");

        idProduk = getIntent().getStringExtra("ID_PRODUK");

        imgGambar = findViewById(R.id.imgDetailGambar);
        tvHarga = findViewById(R.id.tvDetailHarga);
        tvNama = findViewById(R.id.tvDetailNama);
        tvKategori = findViewById(R.id.tvDetailKategori);
        tvDeskripsi = findViewById(R.id.tvDetailDeskripsi);
        tvBadgeSoldOut = findViewById(R.id.tvDetailBadgeSoldOut);
        tvProdukHabisText = findViewById(R.id.tvDetailProdukHabis);
        tvStok = findViewById(R.id.tvDetailStok);

        llPenjualLayout = findViewById(R.id.llAksiPenjual);
        llPembeliLayout = findViewById(R.id.llAksiPembeli);

        btnHapus = findViewById(R.id.btnDetailHapus);
        btnSoldOut = findViewById(R.id.btnDetailSoldOut);
        btnChatPenjual = findViewById(R.id.btnDetailChatPenjual);
        btnBeli = findViewById(R.id.btnDetailBeli);
        btnAdminHapus = findViewById(R.id.btnAdminHapus);

        if (idProduk != null) {
            produkRef = databaseRoot.child("Produk").child(idProduk);
            checkUserRoleAndFetchProduk();
        } else {
            Toast.makeText(this, "ID Produk tidak valid", Toast.LENGTH_SHORT).show();
            finish();
        }

        if (btnSoldOut != null) btnSoldOut.setOnClickListener(v -> setProdukSoldOut());
        if (btnHapus != null) btnHapus.setOnClickListener(v -> konfirmasiHapusProduk());
        if (btnChatPenjual != null) btnChatPenjual.setOnClickListener(v -> bukaRoomChatWhatsAppStyle());

        btnBeli.setOnClickListener(v -> {
            if (mAuth.getCurrentUser() == null) {
                Toast.makeText(this, "Silakan login untuk membeli", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
                return;
            }
            if (produkSakarang != null) {
                if (produkSakarang.getStok() <= 0) {
                    Toast.makeText(this, "Produk habis terjual", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(DetailProdukActivity.this, CheckoutActivity.class);
                intent.putExtra("ID_PRODUK", idProduk);
                intent.putExtra("NAMA_PRODUK", produkSakarang.getNama());
                intent.putExtra("HARGA_DISPLAY", produkSakarang.getHarga());
                intent.putExtra("HARGA_ASLI", produkSakarang.getHargaAsli());
                intent.putExtra("ID_PENJUAL", idPenjual);
                startActivity(intent);
            }
        });
        
        if (btnAdminHapus != null) {
            btnAdminHapus.setOnClickListener(v -> showDialogHapusAdmin());
        }

        // Inisialisasi komponen Rating dan Ulasan
        rvUlasan = findViewById(R.id.rvUlasan);
        btnBeriUlasan = findViewById(R.id.btnBeriUlasan);
        tvRataRating = findViewById(R.id.tvRataRating);
        tvJumlahUlasan = findViewById(R.id.tvJumlahUlasan);
        ratingBarRataRata = findViewById(R.id.ratingBarRataRata);

        ulasanAdapter = new UlasanAdapter(this, listUlasan);
        rvUlasan.setLayoutManager(new LinearLayoutManager(this));
        rvUlasan.setAdapter(ulasanAdapter);

        btnBeriUlasan.setOnClickListener(v -> tampilkanDialogUlasan());

        if (idProduk != null) {
            ulasanRef = databaseRoot.child("Ulasan").child(idProduk);
            muatUlasan();
        }
    }

    private void checkUserRoleAndFetchProduk() {
        if (!currentUid.isEmpty()) {
            databaseRoot.child("Users").child(currentUid).child("role").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    userRole = snapshot.getValue(String.class);
                    ambilDetailProduk();
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        } else {
            ambilDetailProduk();
        }
    }

    private void ambilDetailProduk() {
        detailProdukListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing() || !snapshot.exists()) return;

                produkSakarang = snapshot.getValue(Produk.class);
                if (produkSakarang != null) {
                    idPenjual = produkSakarang.getIdPenjual();

                    tvNama.setText(produkSakarang.getNama());
                    tvHarga.setText("Rp " + produkSakarang.getHarga());
                    tvKategori.setText("Kategori: " + produkSakarang.getKategori());
                    tvDeskripsi.setText(produkSakarang.getDeskripsi());
                    
                    if (tvStok != null) {
                        tvStok.setText("Stok: " + produkSakarang.getStok());
                    }

                    String base64Image = produkSakarang.getGambarBase64();
                    if (base64Image != null && !base64Image.isEmpty()) {
                        try {
                            byte[] decodedBytes = Base64.decode(base64Image, Base64.DEFAULT);
                            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                            imgGambar.setImageBitmap(bitmap);
                        } catch (Exception e) {
                            imgGambar.setImageResource(android.R.drawable.ic_menu_report_image);
                        }
                    }

                    if (idPenjual != null) {
                        ambilNamaPenjual(idPenjual);
                    }

                    aturTampilanAksiBawah(produkSakarang.getStatus());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        produkRef.addValueEventListener(detailProdukListener);
    }

    private void ambilNamaPenjual(String uidPenjual) {
        userRef = databaseRoot.child("Users").child(uidPenjual);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing()) return;
                if (snapshot.exists()) {
                    namaPenjual = snapshot.child("nama").getValue(String.class);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void aturTampilanAksiBawah(String status) {
        if ("Sold Out".equalsIgnoreCase(status) || (produkSakarang != null && produkSakarang.getStok() <= 0)) {
            tvBadgeSoldOut.setVisibility(View.VISIBLE);
        } else {
            tvBadgeSoldOut.setVisibility(View.GONE);
        }

        if (currentUid.equals(idPenjual)) {
            llPenjualLayout.setVisibility(View.VISIBLE);
            llPembeliLayout.setVisibility(View.GONE);
            if (btnAdminHapus != null) btnAdminHapus.setVisibility(View.GONE);

            if ("Sold Out".equalsIgnoreCase(status) || (produkSakarang != null && produkSakarang.getStok() <= 0)) {
                btnSoldOut.setEnabled(false);
                btnSoldOut.setText("SOLD OUT");
                btnSoldOut.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.GRAY));
            } else {
                btnSoldOut.setEnabled(true);
                btnSoldOut.setText("SOLD OUT");
                btnSoldOut.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#607D8B")));
            }
        } else {
            llPenjualLayout.setVisibility(View.GONE);
            llPembeliLayout.setVisibility(View.VISIBLE);
            
            if ("admin".equals(userRole)) {
                if (btnAdminHapus != null) btnAdminHapus.setVisibility(View.VISIBLE);
            } else {
                if (btnAdminHapus != null) btnAdminHapus.setVisibility(View.GONE);
            }

            if ("Sold Out".equalsIgnoreCase(status) || (produkSakarang != null && produkSakarang.getStok() <= 0)) {
                btnChatPenjual.setVisibility(View.GONE);
                btnBeli.setVisibility(View.GONE);
                tvProdukHabisText.setVisibility(View.VISIBLE);
            } else {
                btnChatPenjual.setVisibility(View.VISIBLE);
                btnBeli.setVisibility(View.VISIBLE);
                tvProdukHabisText.setVisibility(View.GONE);
            }
        }
    }

    private void setProdukSoldOut() {
        if (produkRef != null) {
            produkRef.child("status").setValue("Sold Out")
                    .addOnSuccessListener(aVoid -> Toast.makeText(DetailProdukActivity.this, "Produk diset Sold Out", Toast.LENGTH_SHORT).show());
        }
    }

    private void konfirmasiHapusProduk() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Produk")
                .setMessage("Hapus iklan ini?")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    if (produkRef != null) {
                        produkRef.removeValue().addOnCompleteListener(task -> {
                            if (task.isSuccessful()) finish();
                        });
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showDialogHapusAdmin() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Hapus Postingan Penjual");

        final EditText input = new EditText(this);
        input.setHint("Masukkan alasan penghapusan...");
        builder.setView(input);

        builder.setPositiveButton("Hapus & Kirim Chat", (dialog, which) -> {
            String alasan = input.getText().toString().trim();
            if (alasan.isEmpty()) {
                Toast.makeText(this, "Alasan harus diisi", Toast.LENGTH_SHORT).show();
                return;
            }
            prosesHapusAdmin(alasan);
        });
        builder.setNegativeButton("Batal", null);
        builder.show();
    }

    private void prosesHapusAdmin(String alasan) {
        if (produkSakarang == null) return;
        String pesan = "Postingan produk Anda \"" + produkSakarang.getNama() + "\" telah dihapus oleh Admin.\nAlasan: " + alasan;
        
        produkRef.removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                kirimPesanOtomatis(idPenjual, pesan);
                Toast.makeText(DetailProdukActivity.this, "Postingan berhasil dihapus", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void kirimPesanOtomatis(String targetUid, String pesan) {
        if (currentUid.isEmpty()) return;

        String roomId = currentUid.compareTo(targetUid) < 0 ? currentUid + "_" + targetUid : targetUid + "_" + currentUid;
        String messageId = mChatRoomsRef.child(roomId).child("messages").push().getKey();
        
        Message msg = new Message(messageId, currentUid, pesan, System.currentTimeMillis());
        
        if (messageId != null) {
            mChatRoomsRef.child(roomId).child("messages").child(messageId).setValue(msg);
            Map<String, Object> chatInfo = new HashMap<>();
            chatInfo.put("lastMessage", pesan);
            chatInfo.put("timestamp", System.currentTimeMillis());
            mChatRoomsRef.child(roomId).updateChildren(chatInfo);
        }
    }

    private void bukaRoomChatWhatsAppStyle() {
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        if (idPenjual == null) return;
        String generatedRoomId = (currentUid.compareTo(idPenjual) < 0) ? currentUid + "_" + idPenjual : idPenjual + "_" + currentUid;
        Intent intent = new Intent(DetailProdukActivity.this, RoomChatActivity.class);
        intent.putExtra("ROOM_ID", generatedRoomId);
        intent.putExtra("LAWAN_ID", idPenjual);
        intent.putExtra("LAWAN_NAMA", namaPenjual != null ? namaPenjual : "Penjual");
        startActivity(intent);
    }

    private void muatUlasan() {
        ulasanRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing()) return;
                listUlasan.clear();
                float totalRating = 0;
                int count = 0;
                for (DataSnapshot snap : snapshot.getChildren()) {
                    Ulasan u = snap.getValue(Ulasan.class);
                    if (u != null) {
                        listUlasan.add(u);
                        totalRating += u.getRating();
                        count++;
                    }
                }
                ulasanAdapter.notifyDataSetChanged();
                if (count > 0) {
                    float rata = totalRating / count;
                    tvRataRating.setText(String.format(Locale.getDefault(), "%.1f", rata));
                    ratingBarRataRata.setRating(rata);
                    tvJumlahUlasan.setText(count + " ulasan");
                } else {
                    tvRataRating.setText("0.0");
                    ratingBarRataRata.setRating(0);
                    tvJumlahUlasan.setText("Belum ada ulasan");
                }
                cekTampilkanTombolUlasan();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void cekTampilkanTombolUlasan() {
        if (mAuth.getCurrentUser() == null || currentUid.isEmpty()) return;
        // Cek apakah user adalah penjual produk ini
        if (currentUid.equals(idPenjual)) {
            btnBeriUlasan.setVisibility(View.GONE);
            return;
        }
        // Cek apakah user sudah pernah beri ulasan
        for (Ulasan u : listUlasan) {
            if (currentUid.equals(u.getIdPembeli())) {
                btnBeriUlasan.setVisibility(View.GONE);
                return;
            }
        }
        // Cek apakah user sudah pernah beli produk ini di node Transaksi
        databaseRoot.child("Transaksi").orderByChild("idPembeli").equalTo(currentUid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        boolean sudahBeli = false;
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            String produkId = snap.child("idProduk").getValue(String.class);
                            if (idProduk != null && idProduk.equals(produkId)) {
                                sudahBeli = true;
                                break;
                            }
                        }
                        btnBeriUlasan.setVisibility(sudahBeli ? View.VISIBLE : View.GONE);
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void tampilkanDialogUlasan() {
        Dialog dialog = new Dialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_beri_ulasan, null);
        dialog.setContentView(dialogView);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        RatingBar rbDialog = dialogView.findViewById(R.id.ratingBarDialog);
        EditText etKomentar = dialogView.findViewById(R.id.etKomentarDialog);
        Button btnKirim = dialogView.findViewById(R.id.btnKirimUlasan);
        Button btnBatal = dialogView.findViewById(R.id.btnBatalUlasan);

        btnBatal.setOnClickListener(v -> dialog.dismiss());

        btnKirim.setOnClickListener(v -> {
            float rating = rbDialog.getRating();
            String komentar = etKomentar.getText().toString().trim();
            if (rating == 0) {
                Toast.makeText(this, "Pilih bintang rating terlebih dahulu", Toast.LENGTH_SHORT).show();
                return;
            }
            if (komentar.isEmpty()) {
                Toast.makeText(this, "Tulis komentar terlebih dahulu", Toast.LENGTH_SHORT).show();
                return;
            }
            databaseRoot.child("Users").child(currentUid).child("nama")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String namaUser = snapshot.getValue(String.class);
                            if (namaUser == null) namaUser = "Pengguna";
                            String idUlasan = ulasanRef.push().getKey();
                            Ulasan ulasan = new Ulasan(idUlasan, currentUid, namaUser, rating, komentar, System.currentTimeMillis());
                            if (idUlasan != null) {
                                ulasanRef.child(idUlasan).setValue(ulasan)
                                        .addOnSuccessListener(aVoid -> {
                                            Toast.makeText(DetailProdukActivity.this, "Ulasan berhasil dikirim!", Toast.LENGTH_SHORT).show();
                                            dialog.dismiss();
                                        });
                            }
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {}
                    });
        });

        dialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (produkRef != null && detailProdukListener != null) {
            produkRef.removeEventListener(detailProdukListener);
        }
    }
}