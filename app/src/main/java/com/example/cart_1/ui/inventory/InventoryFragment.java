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
    private final String currentGroupId = "home_1"; // Placeholder until Auth is implemented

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

        listenToInventoryUpdates();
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

    private void addNewItemToFirestore(String name) {
        String id = UUID.randomUUID().toString();
        InventoryItem item = new InventoryItem(id, name, "Stocked", currentGroupId);
        
        db.collection("items").document(id)
                .set(item)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Item added", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void listenToInventoryUpdates() {
        db.collection("items")
                .whereEqualTo("groupId", currentGroupId)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    
                    List<InventoryItem> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : value) {
                        items.add(doc.toObject(InventoryItem.class));
                    }
                    
                    // Sort items: Out > Low > Stocked
                    Collections.sort(items, (item1, item2) -> {
                        return getPriority(item1.getStatus()) - getPriority(item2.getStatus());
                    });
                    
                    adapter.setItems(items);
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
        binding = null;
    }
}
