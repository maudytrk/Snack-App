package id.maudy.snack_app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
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

public class JualFragment extends Fragment {

    private ImageView imgPreview;
    private EditText etNama, etHarga, etDeskripsi, etStok;
    private Spinner spinnerKategori;
    private Button btnUpload, btnAjukanJual;
    private LinearLayout layoutFormJual, layoutRequestSeller;
    private TextView tvStatusSeller, tvRequestPending;

    private String encodedImage = "";
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private DatabaseReference mUserRef;
    private ActivityResultLauncher<Intent> galleryLauncher;

    public JualFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mAuth = FirebaseAuth.getInstance();

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Produk");
        mUserRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Users");

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        try {
                            if (getActivity() != null) {
                                InputStream inputStream = getActivity().getContentResolver().openInputStream(imageUri);
                                Bitmap originalBitmap = BitmapFactory.decodeStream(inputStream);
                                imgPreview.setImageBitmap(originalBitmap);
                                encodedImage = encodeImageToBase64(originalBitmap);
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
        View view = inflater.inflate(R.layout.fragment_jual, container, false);

        imgPreview = view.findViewById(R.id.imgJualPreview);
        etNama = view.findViewById(R.id.etJualNama);
        etHarga = view.findViewById(R.id.etJualHarga);
        etStok = view.findViewById(R.id.etJualStok);
        etDeskripsi = view.findViewById(R.id.etJualDeskripsi);
        spinnerKategori = view.findViewById(R.id.spinnerJualKategori);
        btnUpload = view.findViewById(R.id.btnJualUpload);
        
        layoutFormJual = view.findViewById(R.id.layoutFormJual);
        layoutRequestSeller = view.findViewById(R.id.layoutRequestSeller);
        tvStatusSeller = view.findViewById(R.id.tvStatusSeller);
        btnAjukanJual = view.findViewById(R.id.btnAjukanJual);
        tvRequestPending = view.findViewById(R.id.tvRequestPending);

        if (getActivity() != null) {
            String[] kategoriArray = {"Manis", "Gurih"};
            ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(getActivity(), android.R.layout.simple_spinner_item, kategoriArray);
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerKategori.setAdapter(spinnerAdapter);
        }

        imgPreview.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            galleryLauncher.launch(intent);
        });

        btnUpload.setOnClickListener(v -> uploadProduk());
        
        btnAjukanJual.setOnClickListener(v -> ajukanJadiPenjual());

        checkSellerStatus();

        return view;
    }

    private void ajukanJadiPenjual() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        
        btnAjukanJual.setEnabled(false);
        mUserRef.child(uid).child("isRequestingSeller").setValue(true)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(getActivity(), "Permintaan jualan dikirim ke Admin", Toast.LENGTH_SHORT).show();
                    } else {
                        btnAjukanJual.setEnabled(true);
                        Toast.makeText(getActivity(), "Gagal mengirim permintaan", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkSellerStatus() {
        if (mAuth.getCurrentUser() == null) return;

        String uid = mAuth.getCurrentUser().getUid();
        mUserRef.child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    if (user.isSellerConfirmed || "admin".equals(user.role)) {
                        layoutFormJual.setVisibility(View.VISIBLE);
                        layoutRequestSeller.setVisibility(View.GONE);
                    } else {
                        layoutFormJual.setVisibility(View.GONE);
                        layoutRequestSeller.setVisibility(View.VISIBLE);
                        
                        if (user.isRequestingSeller) {
                            btnAjukanJual.setVisibility(View.GONE);
                            tvRequestPending.setVisibility(View.VISIBLE);
                            tvStatusSeller.setText("Permintaan jualan Anda sedang ditinjau.");
                        } else {
                            btnAjukanJual.setVisibility(View.VISIBLE);
                            tvRequestPending.setVisibility(View.GONE);
                            tvStatusSeller.setText("Anda belum terdaftar sebagai penjual.");
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mAuth.getCurrentUser() == null && getActivity() != null) {
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }
    }

    private void uploadProduk() {
        String nama = etNama.getText().toString().trim();
        String hargaInput = etHarga.getText().toString().trim();
        String stokInput = etStok.getText().toString().trim();
        String deskripsi = etDeskripsi.getText().toString().trim();
        String kategori = spinnerKategori.getSelectedItem().toString();

        if (TextUtils.isEmpty(nama)) { etNama.setError("Nama produk wajib diisi"); return; }
        if (TextUtils.isEmpty(hargaInput)) { etHarga.setError("Harga produk wajib diisi"); return; }
        if (TextUtils.isEmpty(stokInput)) { etStok.setError("Stok wajib diisi"); return; }
        if (TextUtils.isEmpty(deskripsi)) { etDeskripsi.setError("Deskripsi produk wajib diisi"); return; }
        if (TextUtils.isEmpty(encodedImage)) {
            Toast.makeText(getContext(), "Pilih foto produk!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (mAuth.getCurrentUser() == null) return;

        // Logika markup 10% untuk admin
        long hargaAsliLong = Long.parseLong(hargaInput);
        long hargaDisplayLong = (long) (hargaAsliLong * 1.1);
        int stok = Integer.parseInt(stokInput);
        
        String hargaDisplay = String.valueOf(hargaDisplayLong);
        String hargaAsli = String.valueOf(hargaAsliLong);

        String idPenjual = mAuth.getCurrentUser().getUid();
        String idProduk = mDatabase.push().getKey();
        
        Produk produkBaru = new Produk(idProduk, nama, hargaDisplay, hargaAsli, deskripsi, kategori, encodedImage, idPenjual, "Tersedia", stok);

        if (idProduk != null) {
            btnUpload.setEnabled(false);
            btnUpload.setText("Uploading...");
            mDatabase.child(idProduk).setValue(produkBaru)
                    .addOnCompleteListener(task -> {
                        if (!isAdded() || getActivity() == null) return;
                        btnUpload.setEnabled(true);
                        btnUpload.setText("UPLOAD PRODUK");
                        if (task.isSuccessful()) {
                            Toast.makeText(getActivity(), "Produk berhasil diunggah! Harga jual: Rp " + hargaDisplay, Toast.LENGTH_SHORT).show();
                            resetForm();
                        }
                    });
        }
    }

    private String encodeImageToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width > 600 || height > 600) {
            float ratio = (float) width / (float) height;
            if (ratio > 1) { width = 600; height = (int) (width / ratio); }
            else { height = 600; width = (int) (height * ratio); }
            bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true);
        }
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, byteArrayOutputStream);
        return Base64.encodeToString(byteArrayOutputStream.toByteArray(), Base64.DEFAULT);
    }

    private void resetForm() {
        etNama.setText(""); etHarga.setText(""); etDeskripsi.setText(""); etStok.setText("");
        imgPreview.setImageResource(android.R.drawable.ic_menu_camera);
        encodedImage = "";
    }
}