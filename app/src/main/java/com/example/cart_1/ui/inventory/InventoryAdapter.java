package com.example.cart_1.ui.inventory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import com.example.cart_1.model.InventoryItem;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.ViewHolder> {

    private List<InventoryItem> items;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public InventoryAdapter(List<InventoryItem> items) {
        this.items = items;
    }

    public void setItems(List<InventoryItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_inventory, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        InventoryItem item = items.get(position);
        holder.textViewName.setText(item.getName());
        holder.textViewStatus.setText(item.getStatus());

        int color;
        switch (item.getStatus()) {
            case "Low":
                color = android.R.color.holo_orange_light;
                break;
            case "Out":
                color = android.R.color.holo_red_light;
                break;
            default:
                color = android.R.color.holo_green_dark;
                break;
        }
        holder.statusIndicator.setBackgroundResource(color);

        holder.itemView.setOnClickListener(v -> showStatusDialog(item, holder.itemView));
    }

    private void showStatusDialog(InventoryItem item, View view) {
        String[] statuses = {"Stocked", "Low", "Out"};
        new AlertDialog.Builder(view.getContext())
                .setTitle("Update Status")
                .setItems(statuses, (dialog, which) -> {
                    String newStatus = statuses[which];
                    db.collection("items").document(item.getId())
                            .update("status", newStatus);
                })
                .show();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewName;
        TextView textViewStatus;
        View statusIndicator;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewName = itemView.findViewById(R.id.textViewItemName);
            textViewStatus = itemView.findViewById(R.id.textViewStatus);
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
        }
    }
}
