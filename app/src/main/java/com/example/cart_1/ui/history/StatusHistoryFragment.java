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
import com.example.cart_1.model.LogEntry;
import com.google.firebase.firestore.FirebaseFirestore;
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
        adapter = new HistoryAdapter();
        recyclerView.setAdapter(adapter);
        return recyclerView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        fetchStatusHistory();
    }

    private void fetchStatusHistory() {
        FirebaseFirestore.getInstance().collection("logs")
                .whereEqualTo("groupId", groupId)
                .whereEqualTo("type", "STATUS")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        android.util.Log.e("StatusHistory", "Error fetching logs: " + error.getMessage());
                        return;
                    }
                    if (value == null) return;

                    List<LogEntry> logs = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : value) {
                        logs.add(doc.toObject(LogEntry.class));
                    }
                    
                    // Sort locally by timestamp descending to avoid composite index requirement
                    java.util.Collections.sort(logs, (l1, l2) -> {
                        if (l1.getTimestamp() == null || l2.getTimestamp() == null) return 0;
                        return l2.getTimestamp().compareTo(l1.getTimestamp());
                    });

                    adapter.setLogs(logs);
                });
    }

    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private final List<LogEntry> logs = new ArrayList<>();

        public void setLogs(List<LogEntry> newLogs) {
            logs.clear();
            logs.addAll(newLogs);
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
            LogEntry log = logs.get(position);
            holder.textItemName.setText(log.getItemName());
            holder.textActionInfo.setText("Last updated by: " + log.getUserName() + " as: " + log.getStatus());
        }

        @Override
        public int getItemCount() {
            return logs.size();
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
