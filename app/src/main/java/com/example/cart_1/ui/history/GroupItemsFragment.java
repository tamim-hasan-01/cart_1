package com.example.cart_1.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.cart_1.databinding.FragmentGroupItemsBinding;
import com.example.cart_1.model.InventoryItem;
import com.example.cart_1.ui.inventory.InventoryAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class GroupItemsFragment extends Fragment {

    private String groupId;
    private InventoryAdapter adapter;
    private FragmentGroupItemsBinding binding;
    private ListenerRegistration itemsListener;
    private final List<InventoryItem> allItems = new ArrayList<>();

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
        binding = FragmentGroupItemsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        adapter = new InventoryAdapter(new ArrayList<>());
        binding.recyclerViewGroupItems.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewGroupItems.setAdapter(adapter);

        binding.fabAddGroupItem.setOnClickListener(v -> showAddItemDialog());

        binding.searchView.setOnQueryTextListener(new androidx.appcompat.widget.SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filter(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filter(newText);
                return true;
            }
        });
        
        listenToGroupItems();
    }

    private void filter(String query) {
        List<InventoryItem> filteredList = new ArrayList<>();
        String lowerCaseQuery = query.toLowerCase().trim();

        for (InventoryItem item : allItems) {
            if (item.getName().toLowerCase().contains(lowerCaseQuery)) {
                filteredList.add(item);
            }
        }
        adapter.setItems(filteredList);
    }

    private void showAddItemDialog() {
        EditText taskEditText = new EditText(getContext());
        new AlertDialog.Builder(requireContext())
                .setTitle("Add Item to Group")
                .setMessage("What do you need to track in this group?")
                .setView(taskEditText)
                .setPositiveButton("Add", (dialog, which) -> {
                    String itemName = String.valueOf(taskEditText.getText());
                    if (!itemName.isEmpty()) {
                        addNewItemToFirestore(itemName);
                    }
                })
                .setNegativeButton("Cancel", null)
                .create()
                .show();
    }

    private void addNewItemToFirestore(String name) {
        String id = UUID.randomUUID().toString();
        InventoryItem item = new InventoryItem(id, name, "Stocked", groupId);
        
        com.google.firebase.auth.FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            item.setLastUpdatedBy(user.getUid());
            item.setLastUpdatedByName(user.getDisplayName() != null ? user.getDisplayName() : user.getEmail());
        }

        FirebaseFirestore.getInstance().collection("items").document(id)
                .set(item)
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Item added to group", Toast.LENGTH_SHORT).show();
                    }
                    // Add initial status log
                    if (user != null) {
                        String logId = UUID.randomUUID().toString();
                        com.example.cart_1.model.LogEntry log = new com.example.cart_1.model.LogEntry(
                                logId, id, name, groupId,
                                user.getUid(),
                                user.getDisplayName() != null ? user.getDisplayName() : user.getEmail(),
                                "Stocked", "STATUS"
                        );
                        FirebaseFirestore.getInstance().collection("logs").document(logId).set(log);
                    }
                });
    }

    private void listenToGroupItems() {
        itemsListener = FirebaseFirestore.getInstance().collection("items")
                .whereEqualTo("groupId", groupId)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        android.util.Log.e("GroupItemsFragment", "Error listening to items: " + error.getMessage());
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Sync Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                        return;
                    }
                    if (value == null || binding == null) return;
                    allItems.clear();
                    for (QueryDocumentSnapshot doc : value) {
                        allItems.add(doc.toObject(InventoryItem.class));
                    }
                    Collections.sort(allItems, (i1, i2) -> getPriority(i1.getStatus()) - getPriority(i2.getStatus()));
                    
                    if (binding != null) {
                        String currentQuery = binding.searchView.getQuery().toString();
                        filter(currentQuery);
                    }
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (itemsListener != null) {
            itemsListener.remove();
        }
        binding = null;
    }
}
