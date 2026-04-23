package com.example.cart_1.ui.groups;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import com.example.cart_1.model.Group;
import java.util.List;

public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.GroupViewHolder> {

    private List<Group> groups;
    private OnGroupClickListener listener;

    public interface OnGroupClickListener {
        void onAddItemClick(Group group);
        void onInfoClick(Group group);
        void onLogsClick(Group group);
        void onItemsClick(Group group);
    }

    public GroupAdapter(List<Group> groups, OnGroupClickListener listener) {
        this.groups = groups;
        this.listener = listener;
    }

    public void setGroups(List<Group> groups) {
        this.groups = groups;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        Group group = groups.get(position);
        holder.textGroupName.setText(group.getName());
        holder.buttonAddItem.setOnClickListener(v -> listener.onAddItemClick(group));
        holder.buttonInfo.setOnClickListener(v -> listener.onInfoClick(group));
        holder.buttonLogs.setOnClickListener(v -> listener.onLogsClick(group));
        holder.buttonItems.setOnClickListener(v -> listener.onItemsClick(group));
    }

    @Override
    public int getItemCount() {
        return groups.size();
    }

    static class GroupViewHolder extends RecyclerView.ViewHolder {
        TextView textGroupName;
        View buttonInfo;
        View buttonAddItem;
        View buttonLogs;
        View buttonItems;

        public GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            textGroupName = itemView.findViewById(R.id.textGroupName);
            buttonInfo = itemView.findViewById(R.id.buttonGroupInfo);
            buttonAddItem = itemView.findViewById(R.id.buttonAddItemToGroup);
            buttonLogs = itemView.findViewById(R.id.buttonGroupLogs);
            buttonItems = itemView.findViewById(R.id.buttonGroupItems);
        }
    }
}
