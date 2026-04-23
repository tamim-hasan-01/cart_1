package com.example.cart_1.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import com.example.cart_1.model.InventoryItem;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class StatusHistoryFragment extends Fragment {

    private String groupId;
    private HistoryAdapter adapter;

    public static StatusHistoryFragment newInstance(String groupId) {
        StatusHistoryFragment fragment = new StatusHistoryFragment();
        Bundle args = new Bundle();
        args.putString("groupId", groupId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            groupId = getArguments().getString("groupId");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        RecyclerView recyclerView = new RecyclerView(requireContext());
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new HistoryAdapter(true);
        recyclerView.setAdapter(adapter);
        return recyclerView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        fetchStatusHistory();
    }

    private void fetchStatusHistory() {
        FirebaseFirestore.getInstance().collection("items")
                .whereEqualTo("groupId", groupId)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    List<InventoryItem> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : value) {
                        items.add(doc.toObject(InventoryItem.class));
                    }
                    adapter.setItems(items);
                });
    }

    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private final List<InventoryItem> items = new ArrayList<>();
        private final boolean isStatus;

        public HistoryAdapter(boolean isStatus) {
            this.isStatus = isStatus;
        }

        public void setItems(List<InventoryItem> newItems) {
            items.clear();
            for (InventoryItem item : newItems) {
                if (isStatus) {
                    if (item.getLastUpdatedByName() != null) items.add(item);
                } else {
                    if (item.getLastBoughtByName() != null) items.add(item);
                }
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            InventoryItem item = items.get(position);
            holder.textItemName.setText(item.getName());
            if (isStatus) {
                holder.textActionInfo.setText("Last status update by: " + item.getLastUpdatedByName());
            } else {
                holder.textActionInfo.setText("Last bought by: " + item.getLastBoughtByName());
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView textItemName, textActionInfo;
            ViewHolder(View v) {
                super(v);
                textItemName = v.findViewById(R.id.textItemName);
                textActionInfo = v.findViewById(R.id.textActionInfo);
            }
        }
    }
}
