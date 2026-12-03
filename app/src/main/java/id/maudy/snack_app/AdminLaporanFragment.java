package id.maudy.snack_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminLaporanFragment extends Fragment {

    private TextView tvTotalKeuntungan;
    private RecyclerView recyclerView;
    private TransaksiAdapter adapter;
    private List<Transaksi> transaksiList;
    private DatabaseReference mDatabase;

    public AdminLaporanFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_laporan, container, false);

        tvTotalKeuntungan = view.findViewById(R.id.tvTotalKeuntunganAdminFrag);
        recyclerView = view.findViewById(R.id.rvLaporanTransaksiFrag);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        transaksiList = new ArrayList<>();
        adapter = new TransaksiAdapter(transaksiList, transaksi -> {
            Intent i = new Intent(getContext(), DetailTransaksiActivity.class);
            i.putExtra("ID_TRANSAKSI", transaksi.idTransaksi);
            startActivity(i);
        });
        adapter.setAdminView(true); // Enable admin fee view
        recyclerView.setAdapter(adapter);

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Transaksi");

        fetchTransaksi();

        return view;
    }

    private void fetchTransaksi() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                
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
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}