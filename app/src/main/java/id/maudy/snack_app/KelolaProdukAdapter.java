package id.maudy.snack_app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class KelolaProdukAdapter extends RecyclerView.Adapter<KelolaProdukAdapter.ViewHolder> {

    private List<Produk> produkList;
    private OnProdukClickListener listener;

    public interface OnProdukClickListener {
        void onEditClick(Produk produk);
        void onHapusClick(Produk produk);
        void onTambahStokClick(Produk produk);
        void onKurangStokClick(Produk produk);
    }

    public KelolaProdukAdapter(List<Produk> produkList, OnProdukClickListener listener) {
        this.produkList = produkList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_produk_kelola, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Produk produk = produkList.get(position);
        holder.tvNama.setText(produk.getNama());
        holder.tvHarga.setText(holder.itemView.getContext().getString(R.string.label_harga_rp, produk.getHarga()));
        holder.tvStatus.setText(holder.itemView.getContext().getString(R.string.label_status_produk, produk.getStatus()));
        holder.tvStok.setText("Stok: " + produk.getStok());

        String base64Image = produk.getGambarBase64();
        if (base64Image != null && !base64Image.isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(base64Image, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                holder.imgProduk.setImageBitmap(bitmap);
            } catch (Exception e) {
                holder.imgProduk.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        }

        holder.btnEdit.setOnClickListener(v -> listener.onEditClick(produk));
        holder.btnHapus.setOnClickListener(v -> listener.onHapusClick(produk));
        holder.btnTambahStok.setOnClickListener(v -> listener.onTambahStokClick(produk));
        holder.btnKurangStok.setOnClickListener(v -> listener.onKurangStokClick(produk));
    }

    @Override
    public int getItemCount() {
        return produkList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduk;
        TextView tvNama, tvHarga, tvStatus, tvStok;
        Button btnEdit, btnHapus, btnTambahStok, btnKurangStok;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduk     = itemView.findViewById(R.id.imgKelolaProduk);
            tvNama        = itemView.findViewById(R.id.tvKelolaNama);
            tvHarga       = itemView.findViewById(R.id.tvKelolaHarga);
            tvStatus      = itemView.findViewById(R.id.tvKelolaStatus);
            tvStok        = itemView.findViewById(R.id.tvKelolaStok);
            btnEdit       = itemView.findViewById(R.id.btnKelolaEdit);
            btnHapus      = itemView.findViewById(R.id.btnKelolaHapus);
            btnTambahStok = itemView.findViewById(R.id.btnKelolaTambahStok);
            btnKurangStok = itemView.findViewById(R.id.btnKelolaKurangStok);
        }
    }
}