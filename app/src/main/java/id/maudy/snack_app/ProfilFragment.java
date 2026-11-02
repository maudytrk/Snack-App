package id.maudy.snack_app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import id.maudy.snack_app.R;

public class ProfilFragment extends Fragment {

    private ImageView imgFoto;
    private TextView tvNama, tvNim, tvEmail, tvStatusRole;
    private ImageButton btnPengaturan;
    private Button btnAdminPanel, btnRiwayatPesanan, btnKelolaProduk, btnPesananMasuk;
    private LinearLayout layoutMenuPenjual;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private DatabaseReference userRef;
    private ValueEventListener profilListener;
    private String currentUid;
    private ActivityResultLauncher<Intent> profilImageLauncher;

    public ProfilFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mAuth = FirebaseAuth.getInstance();

        profilImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri selectImageUri = result.getData().getData();
                        try {
                            if (getActivity() == null) return;
                            InputStream inputStream = getActivity().getContentResolver().openInputStream(selectImageUri);
                            Bitmap originalBitmap = BitmapFactory.decodeStream(inputStream);

                            if (originalBitmap != null) {
                                imgFoto.setImageBitmap(originalBitmap);
                                String base64ImageString = encodeImageToBase64(originalBitmap);

                                if (currentUid != null && userRef != null) {
                                    userRef.child("fotoBase64").setValue(base64ImageString)
                                            .addOnSuccessListener(aVoid -> {
                                                if (isAdded() && getContext() != null) {
                                                    Toast.makeText(getContext(), "Foto profil berhasil diperbarui!", Toast.LENGTH_SHORT).show();
                                                }
                                            })
                                            .addOnFailureListener(e -> {
                                                if (isAdded() && getContext() != null) {
                                                    Toast.makeText(getContext(), "Gagal menyimpan foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                }
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profil, container, false);

        imgFoto = view.findViewById(R.id.imgProfilFoto);
        tvNama = view.findViewById(R.id.tvProfilNama);
        tvNim = view.findViewById(R.id.tvProfilNim);
        tvEmail = view.findViewById(R.id.tvProfilEmail);
        tvStatusRole = view.findViewById(R.id.tvProfilStatusRole);
        btnPengaturan = view.findViewById(R.id.btnProfilPengaturan);
        btnAdminPanel = view.findViewById(R.id.btnAdminPanel);
        btnRiwayatPesanan = view.findViewById(R.id.btnRiwayatPesanan);
        btnKelolaProduk = view.findViewById(R.id.btnKelolaProduk);
        btnPesananMasuk = view.findViewById(R.id.btnPesananMasuk);
        layoutMenuPenjual = view.findViewById(R.id.layoutMenuPenjual);
        progressBar = view.findViewById(R.id.progressProfil);

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";

        if (mAuth.getCurrentUser() != null) {
            currentUid = mAuth.getCurrentUser().getUid();
            userRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Users").child(currentUid);
            loadDataProfilMahasiswa();
        }

        imgFoto.setOnClickListener(v -> {
            if (mAuth.getCurrentUser() != null) {
                Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                profilImageLauncher.launch(intent);
            }
        });

        btnPengaturan.setOnClickListener(v -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), PengaturanActivity.class);
                startActivity(intent);
            }
        });

        btnAdminPanel.setOnClickListener(v -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), AdminActivity.class);
                startActivity(intent);
            }
        });

        btnRiwayatPesanan.setOnClickListener(v -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), RiwayatTransaksiActivity.class);
                startActivity(intent);
            }
        });

        btnKelolaProduk.setOnClickListener(v -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), KelolaProdukActivity.class);
                startActivity(intent);
            }
        });

        btnPesananMasuk.setOnClickListener(v -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), PesananMasukActivity.class);
                startActivity(intent);
            }
        });

        return view;
    }

    private void loadDataProfilMahasiswa() {
        progressBar.setVisibility(View.VISIBLE);
        profilListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || getContext() == null) return;

                progressBar.setVisibility(View.GONE);
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        tvNama.setText(user.nama);
                        tvNim.setText(getString(R.string.label_nim, user.nim));
                        tvEmail.setText(getString(R.string.label_email, user.email));

                        if ("admin".equals(user.role)) {
                            tvStatusRole.setText("Status: Administrator");
                            tvStatusRole.setTextColor(0xFF2196F3);
                            btnAdminPanel.setVisibility(View.VISIBLE);
                            layoutMenuPenjual.setVisibility(View.GONE);
                        } else if (user.isSellerConfirmed) {
                            tvStatusRole.setText("Status: Penjual Terverifikasi");
                            tvStatusRole.setTextColor(0xFF4CAF50);
                            btnAdminPanel.setVisibility(View.GONE);
                            layoutMenuPenjual.setVisibility(View.VISIBLE);
                        } else {
                            tvStatusRole.setText("Status: Pengguna Biasa");
                            tvStatusRole.setTextColor(0xFFFF9800);
                            btnAdminPanel.setVisibility(View.GONE);
                            layoutMenuPenjual.setVisibility(View.GONE);
                        }

                        if (user.fotoBase64 != null && !user.fotoBase64.isEmpty()) {
                            try {
                                byte[] decodedBytes = Base64.decode(user.fotoBase64, Base64.DEFAULT);
                                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                                imgFoto.setImageBitmap(bitmap);
                            } catch (Exception e) {
                                imgFoto.setImageResource(android.R.drawable.ic_menu_myplaces);
                            }
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) progressBar.setVisibility(View.GONE);
            }
        };

        userRef.addValueEventListener(profilListener);
    }

    private String encodeImageToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int maxDimension = 400;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width > maxDimension || height > maxDimension) {
            float ratio = (float) width / (float) height;
            if (ratio > 1) {
                width = maxDimension;
                height = (int) (width / ratio);
            } else {
                height = maxDimension;
                width = (int) (height * ratio);
            }
            bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true);
        }
        bitmap.compress(Bitmap.CompressFormat.JPEG, 50, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (userRef != null && profilListener != null) {
            userRef.removeEventListener(profilListener);
        }
    }
}