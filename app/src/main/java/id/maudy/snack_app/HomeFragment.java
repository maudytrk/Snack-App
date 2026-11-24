package id.maudy.snack_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private RecyclerView recyclerView;
    private ProdukAdapter adapter;
    private List<Produk> produkList;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    private DatabaseReference dbRef;
    private ValueEventListener produkListener;

    public HomeFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        recyclerView = view.findViewById(R.id.rvHomeProduk);
        progressBar  = view.findViewById(R.id.progressBar);
        tvEmpty      = view.findViewById(R.id.tvEmpty);

        recyclerView.setLayoutManager(new GridLayoutManager(getActivity(), 2));
        produkList = new ArrayList<>();

        adapter = new ProdukAdapter(getActivity(), produkList, produk -> {
            Intent intent = new Intent(getActivity(), DetailProdukActivity.class);
            intent.putExtra("ID_PRODUK", produk.getIdProduk());
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        dbRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Produk");

        loadSemuaProduk();
        return view;
    }

    private void loadSemuaProduk() {
        progressBar.setVisibility(View.VISIBLE);

        produkListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || getActivity() == null) return;
                produkList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Produk p = ds.getValue(Produk.class);
                    if (p != null) produkList.add(p);
                }
                progressBar.setVisibility(View.GONE);
                tvEmpty.setVisibility(produkList.isEmpty() ? View.VISIBLE : View.GONE);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded() || getActivity() == null) return;
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getActivity(), "Gagal memuat data: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        };
        dbRef.addValueEventListener(produkListener);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (dbRef != null && produkListener != null)
            dbRef.removeEventListener(produkListener);
    }
}