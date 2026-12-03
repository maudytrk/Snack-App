package id.maudy.snack_app;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;

/** Helper terpusat untuk menambah/mengurangi stok produk di Firebase secara atomik */
public class StokHelper {

    public interface StokCallback {
        void onComplete(boolean sukses, int stokBaru);
    }

    public static void ubahStok(DatabaseReference produkRef, int delta, @Nullable StokCallback callback) {
        if (produkRef == null) {
            if (callback != null) callback.onComplete(false, -1);
            return;
        }
        produkRef.child("stok").runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Integer stokSekarang = currentData.getValue(Integer.class);
                int sekarang = (stokSekarang != null) ? stokSekarang : 0;
                int hasil = sekarang + delta;
                if (hasil < 0) {
                    return Transaction.abort();
                }
                currentData.setValue(hasil);
                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed,
                                   @Nullable DataSnapshot currentData) {
                if (committed && currentData != null) {
                    Integer val = currentData.getValue(Integer.class);
                    int stokBaru = (val != null) ? val : 0;
                    produkRef.child("status").setValue(stokBaru <= 0 ? "Sold Out" : "Tersedia");
                    if (callback != null) callback.onComplete(true, stokBaru);
                } else {
                    if (callback != null) callback.onComplete(false, -1);
                }
            }
        });
    }

    /** Helper praktis untuk tombol +/- stok penjual */
    public static void ubahStokDenganPesan(Context ctx, DatabaseReference produkRef, int delta) {
        ubahStok(produkRef, delta, (sukses, stokBaru) -> {
            if (ctx == null) return;
            if (sukses) {
                Toast.makeText(ctx, "Stok diperbarui: " + stokBaru, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(ctx, delta < 0 ? "Stok sudah 0" : "Gagal memperbarui stok",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
