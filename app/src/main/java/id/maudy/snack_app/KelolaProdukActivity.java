package id.maudy.snack_app;

import android.content.Intent;
import android.os.Bundle;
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
import java.util.List;

public class KelolaProdukActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private KelolaProdukAdapter adapter;
    private List<Produk> produkList;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kelola_produk);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            finish();
            return;
        }
        String currentUid = mAuth.getCurrentUser().getUid();

        recyclerView = findViewById(R.id.rvKelolaProduk);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        produkList = new ArrayList<>();

        adapter = new KelolaProdukAdapter(produkList, new KelolaProdukAdapter.OnProdukClickListener() {
            @Override
            public void onEditClick(Produk produk) {
                Intent intent = new Intent(KelolaProdukActivity.this, EditProdukActivity.class);
                intent.putExtra("ID_PRODUK", produk.getIdProduk());
                startActivity(intent);
            }

            @Override
            public void onHapusClick(Produk produk) {
                konfirmasiHapus(produk);
            }

            @Override
            public void onTambahStokClick(Produk produk) {
                if (produk.getIdProduk() != null) {
                    StokHelper.ubahStokDenganPesan(KelolaProdukActivity.this,
                            mDatabase.child(produk.getIdProduk()), 1);
                }
            }

            @Override
            public void onKurangStokClick(Produk produk) {
                if (produk.getIdProduk() != null) {
                    StokHelper.ubahStokDenganPesan(KelolaProdukActivity.this,
                            mDatabase.child(produk.getIdProduk()), -1);
                }
            }
        });

        recyclerView.setAdapter(adapter);

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Produk");

        // Filter produk berdasarkan idPenjual
        mDatabase.orderByChild("idPenjual").equalTo(currentUid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                produkList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Produk p = data.getValue(Produk.class);
                    if (p != null) {
                        produkList.add(p);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(KelolaProdukActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void konfirmasiHapus(Produk produk) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Produk")
                .setMessage("Apakah Anda yakin ingin menghapus produk " + produk.getNama() + "?")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    mDatabase.child(produk.getIdProduk()).removeValue()
                            .addOnSuccessListener(aVoid -> Toast.makeText(KelolaProdukActivity.this, R.string.msg_produk_hapus_sukses, Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}