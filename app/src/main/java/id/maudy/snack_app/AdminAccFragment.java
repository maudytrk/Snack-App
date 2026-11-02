package id.maudy.snack_app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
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
import java.util.Map;

public class AdminAccFragment extends Fragment {

    private RecyclerView recyclerView;
    private AdminUserAdapter adapter;
    private List<User> userList;
    private DatabaseReference mUserRef, mChatRoomsRef;
    private FirebaseAuth mAuth;
    private String adminId;

    public AdminAccFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_acc, container, false);

        mAuth = FirebaseAuth.getInstance();
        adminId = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : "";
        
        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mUserRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Users");
        mChatRoomsRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("ChatRooms");

        recyclerView = view.findViewById(R.id.rvAdminAccUserList);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        userList = new ArrayList<>();

        adapter = new AdminUserAdapter(userList, new AdminUserAdapter.OnUserActionListener() {
            @Override
            public void onAccClick(User user) {
                prosesAcc(user);
            }

            @Override
            public void onBatalkanClick(User user) {
                showDialogAlasan(user, "pembatalan status penjual");
            }
        });

        recyclerView.setAdapter(adapter);
        fetchUsers();

        return view;
    }

    private void fetchUsers() {
        mUserRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                userList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    User user = data.getValue(User.class);
                    if (user != null && !"admin".equals(user.role)) {
                        userList.add(user);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void prosesAcc(User user) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("isSellerConfirmed", true);
        updates.put("isRequestingSeller", false);

        mUserRef.child(user.uid).updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                kirimPesanOtomatis(user.uid, "Selamat! Akun Anda telah dikonfirmasi sebagai penjual oleh Admin. Anda sekarang bisa memposting jualan.");
                Toast.makeText(getContext(), "User " + user.nama + " dikonfirmasi", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDialogAlasan(User user, String aksi) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Alasan " + aksi);

        final EditText input = new EditText(getContext());
        input.setHint("Masukkan alasan...");
        builder.setView(input);

        builder.setPositiveButton("Kirim & Proses", (dialog, which) -> {
            String alasan = input.getText().toString().trim();
            if (alasan.isEmpty()) {
                Toast.makeText(getContext(), "Alasan tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }
            prosesBatalkan(user, alasan);
        });
        builder.setNegativeButton("Batal", null);
        builder.show();
    }

    private void prosesBatalkan(User user, String alasan) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("isSellerConfirmed", false);
        updates.put("isRequestingSeller", false);

        mUserRef.child(user.uid).updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                kirimPesanOtomatis(user.uid, "Status penjual Anda telah dibatalkan oleh Admin.\nAlasan: " + alasan);
                Toast.makeText(getContext(), "Status penjual " + user.nama + " dibatalkan", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void kirimPesanOtomatis(String targetUid, String pesan) {
        if (adminId.isEmpty()) return;

        String roomId = adminId.compareTo(targetUid) < 0 ? adminId + "_" + targetUid : targetUid + "_" + adminId;
        String messageId = mChatRoomsRef.child(roomId).child("messages").push().getKey();
        
        Message msg = new Message(messageId, adminId, pesan, System.currentTimeMillis());
        
        if (messageId != null) {
            mChatRoomsRef.child(roomId).child("messages").child(messageId).setValue(msg);
            
            Map<String, Object> chatInfo = new HashMap<>();
            chatInfo.put("lastMessage", pesan);
            chatInfo.put("timestamp", System.currentTimeMillis());
            mChatRoomsRef.child(roomId).updateChildren(chatInfo);
        }
    }
}