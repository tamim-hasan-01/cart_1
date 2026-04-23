package com.example.cart_1.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.model.InventoryItem;
import com.example.cart_1.ui.inventory.InventoryAdapter;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GroupItemsFragment extends Fragment {

    private String groupId;
    private InventoryAdapter adapter;

    public static GroupItemsFragment newInstance(String groupId) {
        GroupItemsFragment fragment = new GroupItemsFragment();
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
        adapter = new InventoryAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);
        return recyclerView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        listenToGroupItems();
    }

    private void listenToGroupItems() {
        FirebaseFirestore.getInstance().collection("items")
                .whereEqualTo("groupId", groupId)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    List<InventoryItem> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : value) {
                        items.add(doc.toObject(InventoryItem.class));
                    }
                    Collections.sort(items, (i1, i2) -> getPriority(i1.getStatus()) - getPriority(i2.getStatus()));
                    adapter.setItems(items);
                });
    }

    private int getPriority(String status) {
        if (status == null) return 4;
        switch (status) {
            case "Out": return 1;
            case "Low": return 2;
            case "Stocked": return 3;
            default: return 4;
        }
    }
}
