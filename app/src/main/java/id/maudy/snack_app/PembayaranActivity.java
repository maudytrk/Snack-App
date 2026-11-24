package id.maudy.snack_app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class PembayaranActivity extends AppCompatActivity {

    private static final String URL_DB =
            "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private ImageView imgBukti;
    private TextView tvTotalBayar, tvInfoRekening;
    private Button btnPilihFoto, btnKirimBukti;
    private Spinner spinnerMetode;

    private String idTransaksi, idPenjual, namaProduk;
    private long totalBayar;
    private String buktiBayarBase64 = null;
    private String currentUid = "";

    private DatabaseReference mDatabase;

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) tampilkanFoto(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pembayaran);

        imgBukti       = findViewById(R.id.imgBuktiBayar);
        tvTotalBayar   = findViewById(R.id.tvTotalBayarPembayaran);
        tvInfoRekening = findViewById(R.id.tvInfoRekening);
        btnPilihFoto   = findViewById(R.id.btnPilihFoto);
        btnKirimBukti  = findViewById(R.id.btnKirimBukti);
        spinnerMetode  = findViewById(R.id.spinnerMetode);

        mDatabase = FirebaseDatabase.getInstance(URL_DB).getReference();
        currentUid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

        // Ambil data dari intent
        idTransaksi = getIntent().getStringExtra("ID_TRANSAKSI");
        idPenjual   = getIntent().getStringExtra("ID_PENJUAL");
        namaProduk  = getIntent().getStringExtra("NAMA_PRODUK");
        totalBayar  = getIntent().getLongExtra("TOTAL_BAYAR", 0);

        tvTotalBayar.setText("Rp " + totalBayar);

        // Spinner metode pembayaran
        String[] metode = {"Transfer Bank BCA", "Transfer Bank BRI", "Transfer Bank Mandiri",
                "Transfer Bank BNI", "GoPay", "OVO", "Dana", "QRIS"};
        spinnerMetode.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, metode));

        // Muat info rekening admin dari Firebase
        muatRekeningAdmin();

        btnPilihFoto.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        btnKirimBukti.setOnClickListener(v -> kirimBukti());
    }

    private void muatRekeningAdmin() {
        mDatabase.child("KonfigAdmin").child("rekeningAdmin")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String info = snapshot.getValue(String.class);
                        tvInfoRekening.setText(info != null ? info :
                                "BCA: 1234567890 a/n Admin SnackApp\n" +
                                "BRI: 0987654321 a/n Admin SnackApp\n\n" +
                                "Transfer tepat sesuai total, lalu upload buktinya.");
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
    }

    private void tampilkanFoto(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            Bitmap bm = BitmapFactory.decodeStream(is);

            // Kompres supaya tidak terlalu besar
            Bitmap scaled = Bitmap.createScaledBitmap(bm, 800,
                    (int)(bm.getHeight() * 800f / bm.getWidth()), true);
            imgBukti.setImageBitmap(scaled);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            buktiBayarBase64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
        } catch (Exception e) {
            Toast.makeText(this, "Gagal memuat foto", Toast.LENGTH_SHORT).show();
        }
    }

    private void kirimBukti() {
        if (buktiBayarBase64 == null) {
            Toast.makeText(this, "Pilih foto bukti transfer dulu!", Toast.LENGTH_SHORT).show();
            return;
        }

        btnKirimBukti.setEnabled(false);
        btnKirimBukti.setText("Mengirim...");

        String metode = spinnerMetode.getSelectedItem().toString();
        long now = System.currentTimeMillis();

        mDatabase.child("Transaksi").child(idTransaksi).updateChildren(
                new java.util.HashMap<String, Object>() {{
                    put("buktiBayar",        buktiBayarBase64);
                    put("metodePembayaran",  metode);
                    put("status",            Transaksi.STATUS_BUKTI_DIKIRIM);
                    put("tsBuktDikirim",     now);
                }}
        ).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Notif ke admin
                NotificationHelper.tampilkanNotifVerifikasiBayar(this, namaProduk);
                Toast.makeText(this, "✅ Bukti berhasil dikirim! Tunggu konfirmasi admin.",
                        Toast.LENGTH_LONG).show();
                // Buka halaman detail transaksi
                Intent intent = new Intent(this, DetailTransaksiActivity.class);
                intent.putExtra("ID_TRANSAKSI", idTransaksi);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            } else {
                btnKirimBukti.setEnabled(true);
                btnKirimBukti.setText("KIRIM BUKTI PEMBAYARAN");
                Toast.makeText(this, "Gagal mengirim, coba lagi", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
