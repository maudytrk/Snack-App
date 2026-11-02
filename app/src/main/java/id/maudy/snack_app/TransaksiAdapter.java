package id.maudy.snack_app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TransaksiAdapter extends RecyclerView.Adapter<TransaksiAdapter.ViewHolder> {

    private List<Transaksi> transaksiList;
    private boolean isAdminView;

    public TransaksiAdapter(List<Transaksi> transaksiList) {
        this.transaksiList = transaksiList;
        this.isAdminView = false;
    }

    public void setAdminView(boolean adminView) {
        isAdminView = adminView;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaksi, parent, false);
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

        // Menampilkan Total harga dan jumlah item
        holder.tvHarga.setText("Total (" + transaksi.jumlah + "x): " + 
                holder.itemView.getContext().getString(R.string.label_harga_rp, String.valueOf(transaksi.totalBayar)));
        
        if (isAdminView) {
            // Admin melihat rincian biaya admin
            holder.tvAdminFee.setVisibility(View.VISIBLE);
            holder.tvAdminFee.setText(holder.itemView.getContext().getString(R.string.label_admin_fee_rp, String.valueOf(transaksi.biayaAdmin)));
        } else {
            // Pembeli hanya melihat total bayar tanpa rincian biaya admin
            holder.tvAdminFee.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return transaksiList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNamaProduk, tvStatus, tvPembeli, tvHarga, tvAdminFee, tvTanggal, tvDetail;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNamaProduk = itemView.findViewById(R.id.tvItemTransNamaProduk);
            tvStatus = itemView.findViewById(R.id.tvItemTransStatus);
            tvPembeli = itemView.findViewById(R.id.tvItemTransPembeli);
            tvHarga = itemView.findViewById(R.id.tvItemTransHarga);
            tvAdminFee = itemView.findViewById(R.id.tvItemTransAdminFee);
            tvTanggal = itemView.findViewById(R.id.tvItemTransTanggal);
            tvDetail = itemView.findViewById(R.id.tvItemTransDetail);
        }
    }
}