package id.maudy.snack_app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.ViewHolder> {

    private List<User> userList;
    private OnUserActionListener listener;

    public interface OnUserActionListener {
        void onAccClick(User user);
        void onBatalkanClick(User user);
    }

    public AdminUserAdapter(List<User> userList, OnUserActionListener listener) {
        this.userList = userList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user_admin_action, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = userList.get(position);
        holder.tvNama.setText(user.nama);
        holder.tvNim.setText("NIM: " + user.nim);
        
        if (user.isSellerConfirmed) {
            holder.tvStatus.setText("Status: Penjual");
            holder.tvStatus.setTextColor(0xFF4CAF50);
            holder.btnAcc.setVisibility(View.GONE);
            holder.btnBatalkan.setVisibility(View.VISIBLE);
        } else if (user.isRequestingSeller) {
            holder.tvStatus.setText("Status: Menunggu ACC");
            holder.tvStatus.setTextColor(0xFF2196F3);
            holder.btnAcc.setVisibility(View.VISIBLE);
            holder.btnBatalkan.setVisibility(View.GONE);
        } else {
            holder.tvStatus.setText("Status: User Biasa");
            holder.tvStatus.setTextColor(0xFF757575);
            holder.btnAcc.setVisibility(View.VISIBLE);
            holder.btnBatalkan.setVisibility(View.GONE);
        }

        holder.btnAcc.setOnClickListener(v -> listener.onAccClick(user));
        holder.btnBatalkan.setOnClickListener(v -> listener.onBatalkanClick(user));
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNama, tvNim, tvStatus;
        Button btnAcc, btnBatalkan;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNama = itemView.findViewById(R.id.tvAdminItemNama);
            tvNim = itemView.findViewById(R.id.tvAdminItemNim);
            tvStatus = itemView.findViewById(R.id.tvAdminItemStatus);
            btnAcc = itemView.findViewById(R.id.btnAdminAcc);
            btnBatalkan = itemView.findViewById(R.id.btnAdminBatalkan);
        }
    }
}