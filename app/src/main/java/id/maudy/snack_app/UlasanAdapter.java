package id.maudy.snack_app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class UlasanAdapter extends RecyclerView.Adapter<UlasanAdapter.ViewHolder> {

    private Context context;
    private List<Ulasan> listUlasan;

    public UlasanAdapter(Context context, List<Ulasan> listUlasan) {
        this.context = context;
        this.listUlasan = listUlasan;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_ulasan, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Ulasan ulasan = listUlasan.get(position);
        holder.tvNamaPembeli.setText(ulasan.getNamaPembeli());
        holder.ratingBar.setRating(ulasan.getRating());
        holder.tvKomentar.setText(ulasan.getKomentar());

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
        holder.tvTanggal.setText(sdf.format(new Date(ulasan.getTimestamp())));
    }

    @Override
    public int getItemCount() {
        return listUlasan.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNamaPembeli, tvKomentar, tvTanggal;
        RatingBar ratingBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNamaPembeli = itemView.findViewById(R.id.tvUlasanNamaPembeli);
            ratingBar = itemView.findViewById(R.id.ratingBarUlasan);
            tvKomentar = itemView.findViewById(R.id.tvUlasanKomentar);
            tvTanggal = itemView.findViewById(R.id.tvUlasanTanggal);
        }
    }
}
