package id.maudy.snack_app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotifikasiAdapter extends RecyclerView.Adapter<NotifikasiAdapter.VH> {

    public interface OnClickListener {
        void onClick(Notifikasi notif);
    }

    private final Context context;
    private final List<Notifikasi> list;
    private final OnClickListener listener;
    private final SimpleDateFormat sdf =
            new SimpleDateFormat("dd MMM, HH:mm", new Locale("id", "ID"));

    public NotifikasiAdapter(Context context, List<Notifikasi> list, OnClickListener listener) {
        this.context  = context;
        this.list     = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_notifikasi, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Notifikasi n = list.get(pos);

        h.tvJudul.setText(n.getJudul());
        h.tvIsi.setText(n.getIsi());
        h.tvWaktu.setText(n.getTimestamp() > 0 ? sdf.format(new Date(n.getTimestamp())) : "");
        h.viewUnread.setVisibility(n.isSudahDibaca() ? View.GONE : View.VISIBLE);

        // Ikon berdasarkan tipe
        String ikon = "🔔";
        if ("chat".equals(n.getTipe()))        ikon = "💬";
        else if ("pesanan".equals(n.getTipe())) ikon = "🛒";
        else if ("ulasan".equals(n.getTipe()))  ikon = "⭐";
        h.tvIkon.setText(ikon);

        // Background beda untuk unread
        h.itemView.setBackgroundColor(n.isSudahDibaca() ? 0xFFFFFFFF : 0xFFFFF8F0);

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(n);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class VH extends RecyclerView.ViewHolder {
        TextView tvIkon, tvJudul, tvIsi, tvWaktu;
        View viewUnread;

        public VH(@NonNull View v) {
            super(v);
            tvIkon    = v.findViewById(R.id.tvNotifIkon);
            tvJudul   = v.findViewById(R.id.tvNotifJudul);
            tvIsi     = v.findViewById(R.id.tvNotifIsi);
            tvWaktu   = v.findViewById(R.id.tvNotifWaktu);
            viewUnread = v.findViewById(R.id.viewUnread);
        }
    }
}
