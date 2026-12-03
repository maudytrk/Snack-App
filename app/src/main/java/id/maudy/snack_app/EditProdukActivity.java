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
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class EditProdukActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private EditText etNama, etHarga, etDeskripsi, etStok;
    private Spinner spinnerKategori, spinnerStatus;
    private Button btnSimpan;

    private String idProduk, encodedImage = "";
    private DatabaseReference produkRef;
    private ActivityResultLauncher<Intent> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_produk);

        idProduk = getIntent().getStringExtra("ID_PRODUK");
        if (idProduk == null) {
            finish();
            return;
        }

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        produkRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Produk").child(idProduk);

        imgPreview = findViewById(R.id.imgEditPreview);
        etNama = findViewById(R.id.etEditNama);
        etHarga = findViewById(R.id.etEditHarga);
        etStok = findViewById(R.id.etEditStok);
        etDeskripsi = findViewById(R.id.etEditDeskripsi);
        spinnerKategori = findViewById(R.id.spinnerEditKategori);
        spinnerStatus = findViewById(R.id.spinnerEditStatus);
        btnSimpan = findViewById(R.id.btnSimpanEdit);

        setupSpinners();
        loadProdukData();

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        try {
                            InputStream inputStream = getContentResolver().openInputStream(imageUri);
                            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                            imgPreview.setImageBitmap(bitmap);
                            encodedImage = encodeImageToBase64(bitmap);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
        );

        imgPreview.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            galleryLauncher.launch(intent);
        });

        btnSimpan.setOnClickListener(v -> simpanPerubahan());
    }

    private void setupSpinners() {
        String[] kategoriArray = {"Manis", "Gurih"};
        ArrayAdapter<String> katAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, kategoriArray);
        katAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerKategori.setAdapter(katAdapter);

        String[] statusArray = {"Tersedia", "Sold Out"};
        ArrayAdapter<String> statAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statusArray);
        statAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(statAdapter);
    }

    private void loadProdukData() {
        produkRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Produk p = snapshot.getValue(Produk.class);
                if (p != null) {
                    etNama.setText(p.getNama());
                    etHarga.setText(p.getHargaAsli());
                    etStok.setText(String.valueOf(p.getStok()));
                    etDeskripsi.setText(p.getDeskripsi());
                    
                    if (p.getKategori().equals("Manis")) spinnerKategori.setSelection(0);
                    else spinnerKategori.setSelection(1);

                    if (p.getStatus().equals("Tersedia")) spinnerStatus.setSelection(0);
                    else spinnerStatus.setSelection(1);

                    encodedImage = p.getGambarBase64();
                    if (encodedImage != null && !encodedImage.isEmpty()) {
                        byte[] decodedBytes = Base64.decode(encodedImage, Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                        imgPreview.setImageBitmap(bitmap);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void simpanPerubahan() {
        String nama = etNama.getText().toString().trim();
        String hargaInput = etHarga.getText().toString().trim();
        String stokInput = etStok.getText().toString().trim();
        String deskripsi = etDeskripsi.getText().toString().trim();
        String kategori = spinnerKategori.getSelectedItem().toString();
        String status = spinnerStatus.getSelectedItem().toString();

        if (TextUtils.isEmpty(nama) || TextUtils.isEmpty(hargaInput) || TextUtils.isEmpty(stokInput)) {
            Toast.makeText(this, "Nama, Harga, dan Stok wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }

        int stok = Integer.parseInt(stokInput);
        if (stok <= 0) {
            status = "Sold Out";
        } else if ("Sold Out".equalsIgnoreCase(status)) {
            status = "Tersedia";
        }

        long hargaAsliLong = Long.parseLong(hargaInput);
        long hargaDisplayLong = (long) (hargaAsliLong * 1.1);

        Map<String, Object> updates = new HashMap<>();
        updates.put("nama", nama);
        updates.put("harga", String.valueOf(hargaDisplayLong));
        updates.put("hargaAsli", hargaInput);
        updates.put("stok", stok);
        updates.put("deskripsi", deskripsi);
        updates.put("kategori", kategori);
        updates.put("status", status);
        updates.put("gambarBase64", encodedImage);

        btnSimpan.setEnabled(false);
        produkRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(EditProdukActivity.this, "Produk diperbarui", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                btnSimpan.setEnabled(true);
            }
        });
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
}