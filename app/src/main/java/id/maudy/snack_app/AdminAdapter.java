package id.maudy.snack_app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AdminAdapter extends RecyclerView.Adapter<AdminAdapter.ViewHolder> {

    private List<User> userList;
    private OnAccClickListener listener;

    public interface OnAccClickListener {
        void onAccClick(User user);
    }

    public AdminAdapter(List<User> userList, OnAccClickListener listener) {
        this.userList = userList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user_admin, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = userList.get(position);
        holder.tvNama.setText(user.nama);
        holder.tvNim.setText(holder.itemView.getContext().getString(R.string.label_nim, user.nim));
        
        if (user.isSellerConfirmed) {
            holder.tvStatus.setText(holder.itemView.getContext().getString(R.string.status_confirmed));
            holder.tvStatus.setTextColor(0xFF4CAF50); // Hijau
            holder.btnAcc.setVisibility(View.GONE);
        } else if (user.isRequestingSeller) {
            holder.tvStatus.setText("Status: Menunggu ACC (Mengajukan)");
            holder.tvStatus.setTextColor(0xFF2196F3); // Biru
            holder.btnAcc.setVisibility(View.VISIBLE);
        } else {
            holder.tvStatus.setText(holder.itemView.getContext().getString(R.string.status_pending));
            holder.tvStatus.setTextColor(0xFFFF9800); // Orange
            holder.btnAcc.setVisibility(View.VISIBLE);
        }

        holder.btnAcc.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAccClick(user);
            }
        });
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNama, tvNim, tvStatus;
        Button btnAcc;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNama = itemView.findViewById(R.id.tvAdminItemNama);
            tvNim = itemView.findViewById(R.id.tvAdminItemNim);
            tvStatus = itemView.findViewById(R.id.tvAdminItemStatus);
            btnAcc = itemView.findViewById(R.id.btnAdminAcc);
        }
    }
}