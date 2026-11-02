package id.maudy.snack_app;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class PesananMasukActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private PesananMasukAdapter adapter;
    private List<Transaksi> transaksiList;
    private DatabaseReference mDatabase;
    private TextView tvTotalPendapatan;
    private String currentUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pesanan_masuk);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        tvTotalPendapatan = findViewById(R.id.tvTotalPendapatanPenjual);
        recyclerView = findViewById(R.id.rvPesananMasuk);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        transaksiList = new ArrayList<>();

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference();

        adapter = new PesananMasukAdapter(transaksiList, new PesananMasukAdapter.OnPesananClickListener() {
            @Override
            public void onAccClick(Transaksi transaksi) {
                prosesAccPesanan(transaksi);
            }

            @Override
            public void onTolakClick(Transaksi transaksi) {
                updateStatus(transaksi.idTransaksi, "Dibatalkan");
            }
        });

        recyclerView.setAdapter(adapter);

        fetchPesananMasuk();
    }

    private void fetchPesananMasuk() {
        mDatabase.child("Transaksi").orderByChild("idPenjual").equalTo(currentUid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        transaksiList.clear();
                        long totalIncome = 0;
                        for (DataSnapshot data : snapshot.getChildren()) {
                            Transaksi t = data.getValue(Transaksi.class);
                            if (t != null) {
                                transaksiList.add(t);
                                if ("Selesai".equals(t.status)) {
                                    totalIncome += t.hargaProduk;
                                }
                            }
                        }
                        tvTotalPendapatan.setText("Rp " + totalIncome);
                        adapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(PesananMasukActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void prosesAccPesanan(Transaksi transaksi) {
        // 1. Kurangi stok produk menggunakan Transaction agar aman dari race condition
        DatabaseReference produkStokRef = mDatabase.child("Produk").child(transaksi.idProduk).child("stok");
        
        produkStokRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Integer stokSekarang = currentData.getValue(Integer.class);
                if (stokSekarang == null) {
                    return Transaction.success(currentData);
                }

                if (stokSekarang >= transaksi.jumlah) {
                    currentData.setValue(stokSekarang - transaksi.jumlah);
                    return Transaction.success(currentData);
                } else {
                    return Transaction.abort(); // Stok tidak cukup
                }
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {
                if (committed) {
                    // 2. Jika stok berhasil dikurangi, update status transaksi jadi Selesai
                    updateStatus(transaksi.idTransaksi, "Selesai");
                    
                    // Cek jika stok jadi 0, bisa otomatis set Sold Out
                    if (currentData != null) {
                        Integer s = currentData.getValue(Integer.class);
                        if (s != null && s <= 0) {
                            mDatabase.child("Produk").child(transaksi.idProduk).child("status").setValue("Sold Out");
                        }
                    }
                } else {
                    Toast.makeText(PesananMasukActivity.this, "Gagal ACC: Stok tidak mencukupi!", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updateStatus(String idTransaksi, String statusBaru) {
        mDatabase.child("Transaksi").child(idTransaksi).child("status").setValue(statusBaru)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String msg = statusBaru.equals("Selesai") ? "Pesanan berhasil di-ACC" : "Pesanan ditolak";
                        Toast.makeText(PesananMasukActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}