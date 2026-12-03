package id.maudy.snack_app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PesananMasukAdapter extends RecyclerView.Adapter<PesananMasukAdapter.ViewHolder> {

    private List<Transaksi> transaksiList;
    private OnPesananClickListener listener;

    public interface OnPesananClickListener {
        void onAccClick(Transaksi transaksi);
        void onTolakClick(Transaksi transaksi);
        void onItemClick(Transaksi transaksi);
    }

    public PesananMasukAdapter(List<Transaksi> transaksiList, OnPesananClickListener listener) {
        this.transaksiList = transaksiList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pesanan_masuk, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaksi transaksi = transaksiList.get(position);
        holder.tvNamaProduk.setText(transaksi.namaProduk);
        holder.tvStatus.setText(Transaksi.labelStatus(transaksi.status));
        if (Transaksi.isDibatalkan(transaksi.status)) {
            holder.tvStatus.setTextColor(0xFFF44336);
        } else if (Transaksi.isSelesai(transaksi.status)) {
            holder.tvStatus.setTextColor(0xFF2E7D32);
        } else {
            holder.tvStatus.setTextColor(0xFFFF9800);
        }
        holder.tvTanggal.setText(transaksi.tanggal);
        holder.tvPembeli.setText(holder.itemView.getContext().getString(R.string.label_transaksi_pembeli, transaksi.namaPembeli));
        
        String detail = "Ruangan: " + transaksi.ruangan;
        if (transaksi.catatan != null && !transaksi.catatan.isEmpty()) {
            detail += " | Note: " + transaksi.catatan;
        }
        holder.tvDetail.setText(detail);

        long bersih = transaksi.hargaProduk > 0
                ? transaksi.hargaProduk
                : Math.max(0, transaksi.totalBayar - transaksi.biayaAdmin);
        if (Transaksi.isDibatalkan(transaksi.status)) {
            holder.tvHarga.setText("Penghasilan Bersih: Rp 0 (Dibatalkan)");
            holder.tvHarga.setTextColor(0xFFF44336);
        } else if (Transaksi.isSelesai(transaksi.status)) {
            holder.tvHarga.setText("Penghasilan Bersih (" + transaksi.jumlah + "x): " +
                    holder.itemView.getContext().getString(R.string.label_harga_rp, String.valueOf(bersih)));
            holder.tvHarga.setTextColor(0xFF2E7D32);
        } else {
            holder.tvHarga.setText("Estimasi Bersih (" + transaksi.jumlah + "x): " +
                    holder.itemView.getContext().getString(R.string.label_harga_rp, String.valueOf(bersih)));
            holder.tvHarga.setTextColor(0xFF757575);
        }

        // Tampilkan tombol ACC/Tolak saat status masih menunggu pembayaran
        if (Transaksi.isMenungguBayar(transaksi.status)) {
            holder.layoutAksi.setVisibility(View.VISIBLE);
        } else {
            holder.layoutAksi.setVisibility(View.GONE);
        }

        holder.btnAcc.setOnClickListener(v -> listener.onAccClick(transaksi));
        holder.btnTolak.setOnClickListener(v -> listener.onTolakClick(transaksi));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(transaksi));
    }

    @Override
    public int getItemCount() {
        return transaksiList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNamaProduk, tvStatus, tvPembeli, tvHarga, tvTanggal, tvDetail;
        Button btnAcc, btnTolak;
        LinearLayout layoutAksi;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNamaProduk = itemView.findViewById(R.id.tvPesananNamaProduk);
            tvStatus = itemView.findViewById(R.id.tvPesananStatus);
            tvPembeli = itemView.findViewById(R.id.tvPesananPembeli);
            tvHarga = itemView.findViewById(R.id.tvPesananHarga);
            tvTanggal = itemView.findViewById(R.id.tvPesananTanggal);
            tvDetail = itemView.findViewById(R.id.tvPesananDetail);
            btnAcc = itemView.findViewById(R.id.btnPesananAcc);
            btnTolak = itemView.findViewById(R.id.btnPesananTolak);
            layoutAksi = itemView.findViewById(R.id.layoutAksiPesanan);
        }
    }
}