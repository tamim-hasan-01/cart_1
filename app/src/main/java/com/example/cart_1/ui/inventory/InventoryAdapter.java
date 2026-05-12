package com.example.cart_1.ui.inventory;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import com.example.cart_1.model.InventoryItem;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.ViewHolder> {

    private List<InventoryItem> items;
    private java.util.Map<String, String> groupNames = new java.util.HashMap<>();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public InventoryAdapter(List<InventoryItem> items) {
        this.items = items;
    }

    public void setItems(List<InventoryItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    public void setGroupNames(java.util.Map<String, String> groupNames) {
        this.groupNames = groupNames;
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

        String groupName = groupNames.get(item.getGroupId());
        if (groupName != null) {
            holder.textViewGroupName.setText(groupName);
            holder.textViewGroupName.setVisibility(View.VISIBLE);
        } else {
            holder.textViewGroupName.setVisibility(View.GONE);
        }

        int color;
        switch (item.getStatus()) {
            case "Low":
                color = ContextCompat.getColor(holder.itemView.getContext(), android.R.color.holo_orange_light);
                break;
            case "Out":
                color = ContextCompat.getColor(holder.itemView.getContext(), android.R.color.holo_red_light);
                break;
            default:
                color = ContextCompat.getColor(holder.itemView.getContext(), android.R.color.holo_green_dark);
                break;
        }

        // Set round indicator color
        GradientDrawable background = (GradientDrawable) holder.statusIndicator.getBackground();
        background.setColor(color);

        // Set card stroke color
        holder.cardView.setStrokeColor(color);

        holder.itemView.setOnClickListener(v -> showStatusDialog(item, holder.itemView));
        holder.itemView.setOnLongClickListener(v -> {
            showItemMenu(item, v);
            return true;
        });
    }

    private void showItemMenu(InventoryItem item, View view) {
        PopupMenu popup = new PopupMenu(view.getContext(), view);
        popup.getMenu().add("Edit");
        popup.getMenu().add("Delete");

        popup.setOnMenuItemClickListener(menuItem -> {
            if (menuItem.getTitle().equals("Edit")) {
                showEditDialog(item, view.getContext());
                return true;
            } else if (menuItem.getTitle().equals("Delete")) {
                showDeleteConfirmation(item, view.getContext());
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void showEditDialog(InventoryItem item, android.content.Context context) {
        EditText editText = new EditText(context);
        editText.setText(item.getName());
        new AlertDialog.Builder(context)
                .setTitle("Edit Item Name")
                .setView(editText)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = editText.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        db.collection("items").document(item.getId())
                                .update("name", newName);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteConfirmation(InventoryItem item, android.content.Context context) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Item")
                .setMessage("Are you sure you want to delete " + item.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("items").document(item.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(context, "Item deleted", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(context, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showStatusDialog(InventoryItem item, View view) {
        String[] statuses = {"Stocked", "Low", "Out"};
        new AlertDialog.Builder(view.getContext())
                .setTitle("Update Status")
                .setItems(statuses, (dialog, which) -> {
                    String newStatus = statuses[which];
                    com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
                    if (user == null) return;

                    String userId = user.getUid();
                    String userName = user.getDisplayName() != null ? user.getDisplayName() : user.getEmail();

                    java.util.Map<String, Object> updates = new java.util.HashMap<>();
                    updates.put("status", newStatus);
                    updates.put("lastUpdatedBy", userId);
                    updates.put("lastUpdatedByName", userName);

                    if ("Stocked".equals(newStatus)) {
                        updates.put("lastBoughtBy", userId);
                        updates.put("lastBoughtByName", userName);
                    }

                    db.collection("items").document(item.getId())
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                if (view.getContext() != null) {
                                    Toast.makeText(view.getContext(), "Status updated", Toast.LENGTH_SHORT).show();
                                }
                                // Add Status Change Log
                                String logId = java.util.UUID.randomUUID().toString();
                                com.example.cart_1.model.LogEntry statusLog = new com.example.cart_1.model.LogEntry(
                                        logId, item.getId(), item.getName(), item.getGroupId(),
                                        userId, userName, newStatus, "STATUS"
                                );
                                db.collection("logs").document(logId).set(statusLog);

                                // Add Bought Log if status is Stocked
                                if ("Stocked".equals(newStatus)) {
                                    String boughtLogId = java.util.UUID.randomUUID().toString();
                                    com.example.cart_1.model.LogEntry boughtLog = new com.example.cart_1.model.LogEntry(
                                            boughtLogId, item.getId(), item.getName(), item.getGroupId(),
                                            userId, userName, newStatus, "BOUGHT"
                                    );
                                    db.collection("logs").document(boughtLogId).set(boughtLog);
                                }
                            });
                })
                .show();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewName;
        TextView textViewGroupName;
        TextView textViewStatus;
        View statusIndicator;
        MaterialCardView cardView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewName = itemView.findViewById(R.id.textViewItemName);
            textViewGroupName = itemView.findViewById(R.id.textViewGroupName);
            textViewStatus = itemView.findViewById(R.id.textViewStatus);
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
            cardView = itemView.findViewById(R.id.cardView);
        }
    }
}
