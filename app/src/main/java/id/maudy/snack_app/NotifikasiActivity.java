package id.maudy.snack_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NotifikasiActivity extends AppCompatActivity {

    private RecyclerView rvNotif;
    private ProgressBar progressBar;
    private View llEmpty;
    private TextView tvTandaiSemua;

    private NotifikasiAdapter adapter;
    private final List<Notifikasi> listNotif = new ArrayList<>();

    private DatabaseReference notifRef;
    private String currentUid = "";

    private static final String URL_DB =
            "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifikasi);

        rvNotif      = findViewById(R.id.rvNotifikasi);
        progressBar  = findViewById(R.id.progressNotif);
        llEmpty      = findViewById(R.id.llNotifEmpty);
        tvTandaiSemua = findViewById(R.id.tvTandaiSemua);

        findViewById(R.id.btnNotifBack).setOnClickListener(v -> finish());
        tvTandaiSemua.setOnClickListener(v -> tandaiSemuaDibaca());

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        notifRef = FirebaseDatabase.getInstance(URL_DB)
                .getReference("Notifikasi").child(currentUid);

        adapter = new NotifikasiAdapter(this, listNotif, notif -> {
            // Tandai sudah dibaca
            if (!notif.isSudahDibaca()) {
                notifRef.child(notif.getId()).child("sudahDibaca").setValue(true);
            }
            // Navigasi ke halaman yang relevan
            bukaHalamanTerkait(notif);
        });

        rvNotif.setLayoutManager(new LinearLayoutManager(this));
        rvNotif.setAdapter(adapter);

        muatNotifikasi();
    }

    private void muatNotifikasi() {
        progressBar.setVisibility(View.VISIBLE);
        notifRef.orderByChild("timestamp")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (isFinishing()) return;
                        listNotif.clear();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Notifikasi n = ds.getValue(Notifikasi.class);
                            if (n != null) listNotif.add(n);
                        }
                        // Terbaru di atas
                        Collections.sort(listNotif,
                                (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                        progressBar.setVisibility(View.GONE);
                        llEmpty.setVisibility(listNotif.isEmpty() ? View.VISIBLE : View.GONE);
                        adapter.notifyDataSetChanged();
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void tandaiSemuaDibaca() {
        for (Notifikasi n : listNotif) {
            if (!n.isSudahDibaca()) {
                notifRef.child(n.getId()).child("sudahDibaca").setValue(true);
            }
        }
    }

    private void bukaHalamanTerkait(Notifikasi notif) {
        if (notif.getTipe() == null) return;
        Intent intent;
        switch (notif.getTipe()) {
            case "chat":
                intent = new Intent(this, RoomChatActivity.class);
                intent.putExtra("ROOM_ID",    notif.getDataId());
                intent.putExtra("LAWAN_ID",   "");
                intent.putExtra("LAWAN_NAMA", notif.getJudul());
                startActivity(intent);
                break;
            case "pesanan":
                startActivity(new Intent(this, RiwayatTransaksiActivity.class));
                break;
            case "ulasan":
                startActivity(new Intent(this, KelolaProdukActivity.class));
                break;
        }
    }
}
