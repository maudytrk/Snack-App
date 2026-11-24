package id.maudy.snack_app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MsgViewHolder> {
    private static final int MSG_TYPE_LEFT  = 0;
    private static final int MSG_TYPE_RIGHT = 1;

    private final Context      context;
    private final List<Message> messageList;
    private final String       currentUid;
    private final SimpleDateFormat sdf =
            new SimpleDateFormat("HH:mm", new Locale("id", "ID"));

    public MessageAdapter(Context context, List<Message> messageList) {
        this.context     = context;
        this.messageList = messageList;
        this.currentUid  = (FirebaseAuth.getInstance().getCurrentUser() != null)
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";
    }

    @NonNull
    @Override
    public MsgViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == MSG_TYPE_RIGHT) {
            View v = LayoutInflater.from(context).inflate(R.layout.item_message_right, parent, false);
            return new MsgViewHolder(v, true);
        } else {
            View v = LayoutInflater.from(context).inflate(R.layout.item_message_left, parent, false);
            return new MsgViewHolder(v, false);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull MsgViewHolder holder, int position) {
        Message msg = messageList.get(position);

        // Set teks pesan
        holder.tvText.setText(msg.getText() != null ? msg.getText() : "");

        // Set waktu
        if (holder.tvTime != null && msg.getTimestamp() > 0) {
            holder.tvTime.setText(sdf.format(new Date(msg.getTimestamp())));
        }
    }

    @Override
    public int getItemCount() { return messageList.size(); }

    @Override
    public int getItemViewType(int position) {
        Message msg = messageList.get(position);
        if (msg != null && msg.getSenderId() != null && msg.getSenderId().equals(currentUid)) {
            return MSG_TYPE_RIGHT;
        }
        return MSG_TYPE_LEFT;
    }

    public static class MsgViewHolder extends RecyclerView.ViewHolder {
        TextView tvText, tvTime;

        public MsgViewHolder(@NonNull View itemView, boolean isRight) {
            super(itemView);
            if (isRight) {
                tvText = itemView.findViewById(R.id.tvMessageTextRight);
                tvTime = itemView.findViewById(R.id.tvMessageTimeRight);
            } else {
                tvText = itemView.findViewById(R.id.tvMessageTextLeft);
                tvTime = itemView.findViewById(R.id.tvMessageTimeLeft);
            }
        }
    }
}