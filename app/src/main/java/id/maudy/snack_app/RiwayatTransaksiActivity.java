package id.maudy.snack_app;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import android.view.View;
import android.widget.TextView;

public class RiwayatTransaksiActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView tvKosong;
    private TransaksiAdapter adapter;
    private List<Transaksi> transaksiList;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_riwayat_transaksi);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            finish();
            return;
        }
        String currentUid = mAuth.getCurrentUser().getUid();

        tvKosong = findViewById(R.id.tvKosongRiwayat);
        recyclerView = findViewById(R.id.rvRiwayatTransaksi);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        transaksiList = new ArrayList<>();
        adapter = new TransaksiAdapter(transaksiList, transaksi -> {
            android.content.Intent i = new android.content.Intent(
                    RiwayatTransaksiActivity.this, DetailTransaksiActivity.class);
            i.putExtra("ID_TRANSAKSI", transaksi.idTransaksi);
            startActivity(i);
        });
        recyclerView.setAdapter(adapter);

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Transaksi");

        // Filter transaksi berdasarkan idPembeli
        mDatabase.orderByChild("idPembeli").equalTo(currentUid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                transaksiList.clear();
                Set<String> seenIds = new HashSet<>();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Transaksi t = data.getValue(Transaksi.class);
                    if (t != null) {
                        String key = (t.idTransaksi != null && !t.idTransaksi.isEmpty())
                                ? t.idTransaksi : data.getKey();
                        if (key == null || seenIds.add(key)) {
                            transaksiList.add(t);
                        }
                    }
                }
                Collections.sort(transaksiList, (a, b) -> Long.compare(b.timestamp, a.timestamp));
                tvKosong.setVisibility(transaksiList.isEmpty() ? View.VISIBLE : View.GONE);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(RiwayatTransaksiActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}