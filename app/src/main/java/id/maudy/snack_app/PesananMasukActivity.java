package id.maudy.snack_app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PesananMasukActivity extends AppCompatActivity {

    private static final int MODE_SEMUA = 0;
    private static final int MODE_HARI  = 1;
    private static final int MODE_BULAN = 2;
    private static final int MODE_TAHUN = 3;

    private static final String[] NAMA_BULAN = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

    private RecyclerView recyclerView;
    private PesananMasukAdapter adapter;
    private List<Transaksi> allTransaksiList;
    private List<Transaksi> filteredList;
    private DatabaseReference mDatabase;
    private TextView tvTotalPendapatan, tvRingkasanLaporan, tvPeriodeDipilih, tvKosong;
    private Button btnFilterSemua, btnFilterHari, btnFilterBulan, btnFilterTahun;
    private Button btnPeriodePrev, btnPeriodeNext;
    private CardView cardKalenderFilter;
    private String currentUid;

    private int filterMode = MODE_SEMUA;
    private final Calendar selectedCal = Calendar.getInstance();
    private final Locale localeId = new Locale("id", "ID");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pesanan_masuk);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        tvTotalPendapatan  = findViewById(R.id.tvTotalPendapatanPenjual);
        tvRingkasanLaporan = findViewById(R.id.tvRingkasanLaporanPenjual);
        tvPeriodeDipilih   = findViewById(R.id.tvPeriodeDipilih);
        tvKosong           = findViewById(R.id.tvKosongPesananPenjual);
        btnFilterSemua     = findViewById(R.id.btnFilterSemua);
        btnFilterHari      = findViewById(R.id.btnFilterHari);
        btnFilterBulan     = findViewById(R.id.btnFilterBulan);
        btnFilterTahun     = findViewById(R.id.btnFilterTahun);
        btnPeriodePrev     = findViewById(R.id.btnPeriodePrev);
        btnPeriodeNext     = findViewById(R.id.btnPeriodeNext);
        cardKalenderFilter = findViewById(R.id.cardKalenderFilter);

        recyclerView = findViewById(R.id.rvPesananMasuk);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        allTransaksiList = new ArrayList<>();
        filteredList = new ArrayList<>();

        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        mDatabase = FirebaseDatabase.getInstance(URL_DATABASE).getReference();

        adapter = new PesananMasukAdapter(filteredList, new PesananMasukAdapter.OnPesananClickListener() {
            @Override
            public void onAccClick(Transaksi transaksi) {
                prosesAccPesanan(transaksi);
            }

            @Override
            public void onTolakClick(Transaksi transaksi) {
                tolakPesanan(transaksi);
            }

            @Override
            public void onItemClick(Transaksi transaksi) {
                Intent i = new Intent(PesananMasukActivity.this, DetailTransaksiActivity.class);
                i.putExtra("ID_TRANSAKSI", transaksi.idTransaksi);
                startActivity(i);
            }
        });

        recyclerView.setAdapter(adapter);

        setupFilterListeners();
        perbaruiTampilanTombolFilter();
        fetchPesananMasuk();
    }

    private void setupFilterListeners() {
        btnFilterSemua.setOnClickListener(v -> {
            filterMode = MODE_SEMUA;
            perbaruiTampilanTombolFilter();
            terapkanFilter();
        });

        btnFilterHari.setOnClickListener(v -> {
            filterMode = MODE_HARI;
            perbaruiTampilanTombolFilter();
            terapkanFilter();
            tampilkanKalenderHari();
        });

        btnFilterBulan.setOnClickListener(v -> {
            filterMode = MODE_BULAN;
            perbaruiTampilanTombolFilter();
            terapkanFilter();
            tampilkanKalenderBulan();
        });

        btnFilterTahun.setOnClickListener(v -> {
            filterMode = MODE_TAHUN;
            perbaruiTampilanTombolFilter();
            terapkanFilter();
            tampilkanKalenderTahun();
        });

        tvPeriodeDipilih.setOnClickListener(v -> {
            if (filterMode == MODE_HARI) {
                tampilkanKalenderHari();
            } else if (filterMode == MODE_BULAN) {
                tampilkanKalenderBulan();
            } else if (filterMode == MODE_TAHUN) {
                tampilkanKalenderTahun();
            }
        });

        btnPeriodePrev.setOnClickListener(v -> geserPeriode(-1));
        btnPeriodeNext.setOnClickListener(v -> geserPeriode(1));
    }

    private void geserPeriode(int delta) {
        if (filterMode == MODE_HARI) {
            selectedCal.add(Calendar.DAY_OF_MONTH, delta);
        } else if (filterMode == MODE_BULAN) {
            selectedCal.add(Calendar.MONTH, delta);
        } else if (filterMode == MODE_TAHUN) {
            selectedCal.add(Calendar.YEAR, delta);
        }
        perbaruiLabelKalender();
        terapkanFilter();
    }

    private void tampilkanKalenderHari() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedCal.set(Calendar.YEAR, year);
                    selectedCal.set(Calendar.MONTH, month);
                    selectedCal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    perbaruiLabelKalender();
                    terapkanFilter();
                },
                selectedCal.get(Calendar.YEAR),
                selectedCal.get(Calendar.MONTH),
                selectedCal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    /** Dialog pemilih bulan bergaya kalender (header tahun + grid 12 bulan) */
    private void tampilkanKalenderBulan() {
        final int[] tempYear = { selectedCal.get(Calendar.YEAR) };

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 24, 36, 16);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        Button btnPrevYear = new Button(this);
        btnPrevYear.setText("<");
        TextView tvYear = new TextView(this);
        tvYear.setText(String.valueOf(tempYear[0]));
        tvYear.setTextSize(18f);
        tvYear.setGravity(Gravity.CENTER);
        tvYear.setTextColor(0xFF333333);
        LinearLayout.LayoutParams yearLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvYear.setLayoutParams(yearLp);

        Button btnNextYear = new Button(this);
        btnNextYear.setText(">");

        header.addView(btnPrevYear);
        header.addView(tvYear);
        header.addView(btnNextYear);
        root.addView(header);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        grid.setRowCount(4);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        gridLp.topMargin = 16;
        grid.setLayoutParams(gridLp);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pilih Bulan & Tahun")
                .setView(root)
                .setNegativeButton("Batal", null)
                .create();

        int currentSelectedMonth = selectedCal.get(Calendar.MONTH);
        int currentSelectedYear = selectedCal.get(Calendar.YEAR);
        Button[] monthButtons = new Button[12];

        Runnable refreshMonthColors = () -> {
            for (int m = 0; m < 12; m++) {
                boolean isActive = (tempYear[0] == currentSelectedYear && m == currentSelectedMonth);
                monthButtons[m].setBackgroundTintList(ColorStateList.valueOf(
                        isActive ? 0xFF4CAF50 : 0xFFEEEEEE));
                monthButtons[m].setTextColor(isActive ? 0xFFFFFFFF : 0xFF333333);
            }
        };

        for (int i = 0; i < 12; i++) {
            final int monthIdx = i;
            Button btn = new Button(this);
            btn.setText(NAMA_BULAN[i]);
            btn.setAllCaps(false);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            lp.columnSpec = GridLayout.spec(i % 3, 1f);
            lp.rowSpec = GridLayout.spec(i / 3);
            lp.setMargins(6, 6, 6, 6);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> {
                selectedCal.set(Calendar.YEAR, tempYear[0]);
                selectedCal.set(Calendar.MONTH, monthIdx);
                perbaruiLabelKalender();
                terapkanFilter();
                dialog.dismiss();
            });
            monthButtons[i] = btn;
            grid.addView(btn);
        }
        refreshMonthColors.run();

        btnPrevYear.setOnClickListener(v -> {
            tempYear[0]--;
            tvYear.setText(String.valueOf(tempYear[0]));
            refreshMonthColors.run();
        });
        btnNextYear.setOnClickListener(v -> {
            tempYear[0]++;
            tvYear.setText(String.valueOf(tempYear[0]));
            refreshMonthColors.run();
        });

        root.addView(grid);
        dialog.show();
    }

    private void tampilkanKalenderTahun() {
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        String[] years = new String[6];
        for (int i = 0; i < years.length; i++) {
            years[i] = String.valueOf(currentYear - i);
        }
        new AlertDialog.Builder(this)
                .setTitle("Pilih Tahun Laporan")
                .setItems(years, (d, which) -> {
                    selectedCal.set(Calendar.YEAR, Integer.parseInt(years[which]));
                    perbaruiLabelKalender();
                    terapkanFilter();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void perbaruiTampilanTombolFilter() {
        aturWarnaTombolFilter(btnFilterSemua, filterMode == MODE_SEMUA);
        aturWarnaTombolFilter(btnFilterHari,  filterMode == MODE_HARI);
        aturWarnaTombolFilter(btnFilterBulan, filterMode == MODE_BULAN);
        aturWarnaTombolFilter(btnFilterTahun, filterMode == MODE_TAHUN);

        cardKalenderFilter.setVisibility(filterMode == MODE_SEMUA ? View.GONE : View.VISIBLE);
        perbaruiLabelKalender();
    }

    private void aturWarnaTombolFilter(Button btn, boolean aktif) {
        btn.setBackgroundTintList(ColorStateList.valueOf(aktif ? 0xFF4CAF50 : 0xFFE0E0E0));
        btn.setTextColor(aktif ? 0xFFFFFFFF : 0xFF333333);
    }

    private void perbaruiLabelKalender() {
        tvPeriodeDipilih.setText("📅 " + labelPeriodeAktif());
    }

    private String labelPeriodeAktif() {
        if (filterMode == MODE_HARI) {
            return new SimpleDateFormat("dd MMMM yyyy", localeId).format(selectedCal.getTime());
        } else if (filterMode == MODE_BULAN) {
            return new SimpleDateFormat("MMMM yyyy", localeId).format(selectedCal.getTime());
        } else if (filterMode == MODE_TAHUN) {
            return "Tahun " + selectedCal.get(Calendar.YEAR);
        }
        return "Semua Waktu";
    }

    private void fetchPesananMasuk() {
        mDatabase.child("Transaksi").orderByChild("idPenjual").equalTo(currentUid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        allTransaksiList.clear();
                        for (DataSnapshot data : snapshot.getChildren()) {
                            Transaksi t = data.getValue(Transaksi.class);
                            if (t != null) {
                                allTransaksiList.add(t);
                            }
                        }
                        // Urutkan transaksi terbaru di atas
                        Collections.sort(allTransaksiList, (a, b) ->
                                Long.compare(ambilTimestamp(b), ambilTimestamp(a)));
                        terapkanFilter();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(PesananMasukActivity.this,
                                "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void terapkanFilter() {
        filteredList.clear();
        long totalIncome = 0;
        int jumlahSelesai = 0;

        for (Transaksi t : allTransaksiList) {
            if (!cocokPeriode(t)) continue;
            filteredList.add(t);

            if (Transaksi.isSelesai(t.status)) {
                long bersih = t.hargaProduk > 0
                        ? t.hargaProduk
                        : Math.max(0, t.totalBayar - t.biayaAdmin);
                totalIncome += bersih;
                jumlahSelesai++;
            }
        }

        tvTotalPendapatan.setText("Rp " + totalIncome);
        tvRingkasanLaporan.setText(jumlahSelesai + " pesanan selesai • " + labelPeriodeAktif());
        tvKosong.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private boolean cocokPeriode(Transaksi t) {
        if (filterMode == MODE_SEMUA) return true;

        long ts = ambilTimestamp(t);
        if (ts <= 0) return false;

        Calendar calTransaksi = Calendar.getInstance();
        calTransaksi.setTimeInMillis(ts);

        boolean sameYear = calTransaksi.get(Calendar.YEAR) == selectedCal.get(Calendar.YEAR);
        if (filterMode == MODE_TAHUN) return sameYear;

        boolean sameMonth = sameYear
                && calTransaksi.get(Calendar.MONTH) == selectedCal.get(Calendar.MONTH);
        if (filterMode == MODE_BULAN) return sameMonth;

        return sameMonth
                && calTransaksi.get(Calendar.DAY_OF_MONTH) == selectedCal.get(Calendar.DAY_OF_MONTH);
    }

    /** Ambil timestamp transaksi, dengan fallback parsing string tanggal bila timestamp 0 */
    private long ambilTimestamp(Transaksi t) {
        if (t.timestamp > 0) return t.timestamp;
        if (t.tanggal == null || t.tanggal.trim().isEmpty()) return 0;

        String[] patterns = { "dd MMM yyyy, HH:mm", "dd MMM yyyy", "dd-MM-yyyy HH:mm", "dd/MM/yyyy" };
        Locale[] locales = { localeId, Locale.ENGLISH, Locale.getDefault() };
        for (Locale loc : locales) {
            for (String p : patterns) {
                try {
                    Date d = new SimpleDateFormat(p, loc).parse(t.tanggal.trim());
                    if (d != null) return d.getTime();
                } catch (ParseException ignored) {}
            }
        }
        return 0;
    }

    private void prosesAccPesanan(Transaksi transaksi) {
        // Jika stok sudah dikurangi saat checkout, langsung set selesai tanpa mengurangi dua kali
        if (transaksi.stokSudahDikurangi) {
            updateStatus(transaksi.idTransaksi, Transaksi.STATUS_SELESAI);
            return;
        }

        // Fallback untuk transaksi lama: kurangi stok produk menggunakan Transaction
        DatabaseReference produkStokRef = mDatabase.child("Produk").child(transaksi.idProduk).child("stok");

        produkStokRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Integer stokSekarang = currentData.getValue(Integer.class);
                if (stokSekarang == null) {
                    return Transaction.success(currentData);
                }

                if (stokSekarang >= transaksi.jumlah) {
                    currentData.setValue(stokSekarang - transaksi.jumlah);
                    return Transaction.success(currentData);
                } else {
                    return Transaction.abort(); // Stok tidak cukup
                }
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {
                if (committed) {
                    // 2. Jika stok berhasil dikurangi, update status transaksi jadi Selesai
                    updateStatus(transaksi.idTransaksi, Transaksi.STATUS_SELESAI);

                    // Cek jika stok jadi 0, otomatis set Sold Out
                    if (currentData != null) {
                        Integer s = currentData.getValue(Integer.class);
                        if (s != null && s <= 0) {
                            mDatabase.child("Produk").child(transaksi.idProduk).child("status").setValue("Sold Out");
                        }
                    }
                } else {
                    Toast.makeText(PesananMasukActivity.this, "Gagal ACC: Stok tidak mencukupi!", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void tolakPesanan(Transaksi transaksi) {
        updateStatus(transaksi.idTransaksi, Transaksi.STATUS_DIBATALKAN);
        if (transaksi.stokSudahDikurangi && transaksi.idProduk != null && transaksi.jumlah > 0) {
            StokHelper.ubahStok(mDatabase.child("Produk").child(transaksi.idProduk),
                    transaksi.jumlah, null);
        }
    }

    private void updateStatus(String idTransaksi, String statusBaru) {
        mDatabase.child("Transaksi").child(idTransaksi).child("status").setValue(statusBaru)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String msg = Transaksi.isSelesai(statusBaru) ? "Pesanan berhasil di-ACC" : "Pesanan ditolak";
                        Toast.makeText(PesananMasukActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
