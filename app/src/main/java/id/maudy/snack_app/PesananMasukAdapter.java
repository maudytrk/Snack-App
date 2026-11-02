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
        holder.tvStatus.setText(transaksi.status);
        holder.tvTanggal.setText(transaksi.tanggal);
        holder.tvPembeli.setText(holder.itemView.getContext().getString(R.string.label_transaksi_pembeli, transaksi.namaPembeli));
        
        String detail = "Ruangan: " + transaksi.ruangan;
        if (transaksi.catatan != null && !transaksi.catatan.isEmpty()) {
            detail += " | Note: " + transaksi.catatan;
        }
        holder.tvDetail.setText(detail);

        holder.tvHarga.setText("Penghasilan (" + transaksi.jumlah + "x): " + 
                holder.itemView.getContext().getString(R.string.label_harga_rp, String.valueOf(transaksi.hargaProduk)));

        // Tampilkan tombol hanya jika status "Menunggu Pembayaran"
        if ("Menunggu Pembayaran".equals(transaksi.status)) {
            holder.layoutAksi.setVisibility(View.VISIBLE);
        } else {
            holder.layoutAksi.setVisibility(View.GONE);
        }

        holder.btnAcc.setOnClickListener(v -> listener.onAccClick(transaksi));
        holder.btnTolak.setOnClickListener(v -> listener.onTolakClick(transaksi));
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