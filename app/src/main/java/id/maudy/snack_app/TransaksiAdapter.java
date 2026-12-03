package id.maudy.snack_app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class TransaksiAdapter extends RecyclerView.Adapter<TransaksiAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onClick(Transaksi transaksi);
    }

    private final List<Transaksi> transaksiList;
    private boolean isAdminView;
    private OnItemClickListener listener;

    public TransaksiAdapter(List<Transaksi> transaksiList) {
        this.transaksiList = transaksiList;
    }

    public TransaksiAdapter(List<Transaksi> transaksiList, OnItemClickListener listener) {
        this.transaksiList = transaksiList;
        this.listener      = listener;
    }

    public void setAdminView(boolean adminView) { isAdminView = adminView; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaksi, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        Transaksi t = transaksiList.get(pos);

        h.tvNamaProduk.setText(t.namaProduk);
        // Tampilkan label status yang bersih dengan warna sesuai status
        h.tvStatus.setText(Transaksi.labelStatus(t.status));
        if (Transaksi.isDibatalkan(t.status)) {
            h.tvStatus.setTextColor(0xFFF44336);
        } else if (Transaksi.isSelesai(t.status)) {
            h.tvStatus.setTextColor(0xFF2E7D32);
        } else {
            h.tvStatus.setTextColor(0xFFFF9800);
        }
        h.tvTanggal.setText(t.tanggal);
        h.tvPembeli.setText(h.itemView.getContext()
                .getString(R.string.label_transaksi_pembeli, t.namaPembeli));

        String detail = "Ruangan: " + t.ruangan;
        if (t.catatan != null && !t.catatan.isEmpty()) detail += " | Note: " + t.catatan;
        h.tvDetail.setText(detail);

        h.tvHarga.setText("Total (" + t.jumlah + "x): " +
                h.itemView.getContext().getString(R.string.label_harga_rp,
                        String.valueOf(t.totalBayar)));

        if (isAdminView) {
            h.tvAdminFee.setVisibility(View.VISIBLE);
            if (Transaksi.isDibatalkan(t.status)) {
                h.tvAdminFee.setText("Admin: Rp 0 (Dibatalkan)");
                h.tvAdminFee.setTextColor(0xFFF44336);
            } else if (Transaksi.isSelesai(t.status)) {
                h.tvAdminFee.setText(h.itemView.getContext()
                        .getString(R.string.label_admin_fee_rp, String.valueOf(t.biayaAdmin)));
                h.tvAdminFee.setTextColor(0xFF2E7D32);
            } else {
                h.tvAdminFee.setText("Admin (Proses): Rp " + t.biayaAdmin);
                h.tvAdminFee.setTextColor(0xFF757575);
            }
        } else {
            h.tvAdminFee.setVisibility(View.GONE);
        }

        // Klik item → buka detail transaksi
        if (listener != null) {
            h.itemView.setOnClickListener(v -> listener.onClick(t));
        }
    }

    @Override
    public int getItemCount() { return transaksiList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNamaProduk, tvStatus, tvPembeli, tvHarga, tvAdminFee, tvTanggal, tvDetail;

        public ViewHolder(@NonNull View v) {
            super(v);
            tvNamaProduk = v.findViewById(R.id.tvItemTransNamaProduk);
            tvStatus     = v.findViewById(R.id.tvItemTransStatus);
            tvPembeli    = v.findViewById(R.id.tvItemTransPembeli);
            tvHarga      = v.findViewById(R.id.tvItemTransHarga);
            tvAdminFee   = v.findViewById(R.id.tvItemTransAdminFee);
            tvTanggal    = v.findViewById(R.id.tvItemTransTanggal);
            tvDetail     = v.findViewById(R.id.tvItemTransDetail);
        }
    }
}