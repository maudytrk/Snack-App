package id.maudy.snack_app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class LaporanTransaksiActivity extends AppCompatActivity {

    private TextView tvTotalKeuntungan;
    private RecyclerView recyclerView;
    private TransaksiAdapter adapter;
    private List<Transaksi> transaksiList;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_laporan_transaksi);

        tvTotalKeuntungan = findViewById(R.id.tvTotalKeuntunganAdmin);
        recyclerView = findViewById(R.id.rvLaporanTransaksi);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        transaksiList = new ArrayList<>();
        adapter = new TransaksiAdapter(transaksiList, transaksi -> {
            Intent i = new Intent(LaporanTransaksiActivity.this, DetailTransaksiActivity.class);
            i.putExtra("ID_TRANSAKSI", transaksi.idTransaksi);
            startActivity(i);
        });
        adapter.setAdminView(true);
        recyclerView.setAdapter(adapter);

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Transaksi");

        fetchTransaksi();
    }

    private void fetchTransaksi() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                transaksiList.clear();
                long totalAdminFee = 0;
                for (DataSnapshot data : snapshot.getChildren()) {
                    Transaksi t = data.getValue(Transaksi.class);
                    if (t != null) {
                        transaksiList.add(t);
                        if (Transaksi.isSelesai(t.status)) {
                            totalAdminFee += t.biayaAdmin;
                        }
                    }
                }
                tvTotalKeuntungan.setText("Rp " + totalAdminFee);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LaporanTransaksiActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}