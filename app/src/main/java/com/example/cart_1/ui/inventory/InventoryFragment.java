package com.example.cart_1.ui.inventory;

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
import com.example.cart_1.databinding.FragmentInventoryBinding;
import com.example.cart_1.model.InventoryItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class InventoryFragment extends Fragment {

    private FragmentInventoryBinding binding;
    private InventoryAdapter adapter;
    private FirebaseFirestore db;
    private com.google.firebase.firestore.ListenerRegistration itemsListener;
    private com.google.firebase.firestore.ListenerRegistration groupsListener;
    private final List<InventoryItem> allItems = new ArrayList<>();
    private final java.util.Map<String, String> groupIdToName = new java.util.HashMap<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentInventoryBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new InventoryAdapter(new ArrayList<>());
        binding.recyclerViewInventory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewInventory.setAdapter(adapter);

        binding.fabAddItem.setOnClickListener(v -> showAddItemDialog());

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

        listenToInventoryUpdates();
    }

    private void filter(String query) {
        List<InventoryItem> filteredList = new ArrayList<>();
        String lowerCaseQuery = query.toLowerCase().trim();

        for (InventoryItem item : allItems) {
            String itemName = item.getName().toLowerCase();
            String groupName = groupIdToName.get(item.getGroupId());
            if (groupName == null) groupName = "";
            groupName = groupName.toLowerCase();

            if (itemName.contains(lowerCaseQuery) || groupName.contains(lowerCaseQuery)) {
                filteredList.add(item);
            }
        }
        adapter.setItems(filteredList);
    }

    private void showAddItemDialog() {
        EditText taskEditText = new EditText(getContext());
        new AlertDialog.Builder(getContext())
                .setTitle("Add New Item")
                .setMessage("What do you need to track?")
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

    private String getCurrentUserId() {
        return FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
    }

    private void listenToInventoryUpdates() {
        String userId = getCurrentUserId();
        if (userId == null) return;

        // First, listen to which groups the user is in
        groupsListener = db.collection("groups")
                .whereArrayContains("memberIds", userId)
                .addSnapshotListener((groupSnapshots, groupError) -> {
                    if (groupError != null || groupSnapshots == null || binding == null) return;

                    groupIdToName.clear();
                    groupIdToName.put(userId, "Personal");

                    List<String> userGroupIds = new ArrayList<>();
                    userGroupIds.add(userId);
                    for (com.google.firebase.firestore.DocumentSnapshot doc : groupSnapshots) {
                        userGroupIds.add(doc.getId());
                        groupIdToName.put(doc.getId(), doc.getString("name"));
                    }

                    adapter.setGroupNames(groupIdToName);

                    // Now, setup or update the items listener to only watch these groups
                    if (itemsListener != null) {
                        itemsListener.remove();
                    }

                    itemsListener = db.collection("items")
                            .whereIn("groupId", userGroupIds)
                            .addSnapshotListener((value, error) -> {
                                if (error != null) {
                                    android.util.Log.e("InventoryFragment", "Error listening to items: " + error.getMessage());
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

                                Collections.sort(allItems, (item1, item2) -> getPriority(item1.getStatus()) - getPriority(item2.getStatus()));

                                // Apply current filter
                                if (binding != null) {
                                    String currentQuery = binding.searchView.getQuery().toString();
                                    filter(currentQuery);
                                }
                            });
                });
    }

    private void addNewItemToFirestore(String name) {
        String id = UUID.randomUUID().toString();
        String userId = getCurrentUserId();
        // Items added in Inventory Fragment are personal (groupId = userId)
        InventoryItem item = new InventoryItem(id, name, "Stocked", userId);
        
        com.google.firebase.auth.FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            item.setLastUpdatedBy(user.getUid());
            item.setLastUpdatedByName(user.getDisplayName() != null ? user.getDisplayName() : user.getEmail());
        }

        db.collection("items").document(id)
                .set(item)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Personal item added", Toast.LENGTH_SHORT).show();
                    // Add initial status log
                    if (user != null) {
                        String logId = UUID.randomUUID().toString();
                        com.example.cart_1.model.LogEntry log = new com.example.cart_1.model.LogEntry(
                                logId, id, name, userId,
                                user.getUid(),
                                user.getDisplayName() != null ? user.getDisplayName() : user.getEmail(),
                                "Stocked", "STATUS"
                        );
                        db.collection("logs").document(logId).set(log);
                    }
                });
    }

    private int getPriority(String status) {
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
        if (groupsListener != null) {
            groupsListener.remove();
        }
        binding = null;
    }
}
