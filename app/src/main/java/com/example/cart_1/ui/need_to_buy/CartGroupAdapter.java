package com.example.cart_1.ui.need_to_buy;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import com.example.cart_1.model.InventoryItem;
import com.example.cart_1.ui.inventory.InventoryAdapter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CartGroupAdapter extends RecyclerView.Adapter<CartGroupAdapter.GroupViewHolder> {

    private List<String> groupNames;
    private Map<String, List<InventoryItem>> groupedItems;

    public CartGroupAdapter(Map<String, List<InventoryItem>> groupedItems) {
        this.groupedItems = groupedItems;
        this.groupNames = new ArrayList<>(groupedItems.keySet());
    }

    public void setData(Map<String, List<InventoryItem>> groupedItems) {
        this.groupedItems = groupedItems;
        this.groupNames = new ArrayList<>(groupedItems.keySet());
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        String groupName = groupNames.get(position);
        List<InventoryItem> items = groupedItems.get(groupName);

        holder.textGroupName.setText(groupName);
        
        InventoryAdapter itemAdapter = new InventoryAdapter(items != null ? items : new ArrayList<>());
        holder.recyclerViewItems.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext()));
        holder.recyclerViewItems.setAdapter(itemAdapter);
    }

    @Override
    public int getItemCount() {
        return groupNames.size();
    }

    static class GroupViewHolder extends RecyclerView.ViewHolder {
        TextView textGroupName;
        RecyclerView recyclerViewItems;

        public GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            textGroupName = itemView.findViewById(R.id.textGroupName);
            recyclerViewItems = itemView.findViewById(R.id.recyclerViewGroupItems);
        }
    }
}
