package com.example.cart_1.ui.need_to_buy;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.cart_1.databinding.FragmentNeedToBuyBinding;
import com.example.cart_1.model.InventoryItem;
import com.example.cart_1.ui.inventory.InventoryAdapter;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class NeedToBuyFragment extends Fragment {

    private FragmentNeedToBuyBinding binding;
    private InventoryAdapter adapter;
    private FirebaseFirestore db;
    private final String currentGroupId = "home_1";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentNeedToBuyBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new InventoryAdapter(new ArrayList<>());
        binding.recyclerViewNeedToBuy.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewNeedToBuy.setAdapter(adapter);

        listenToNeedToBuyUpdates();
    }

    private void listenToNeedToBuyUpdates() {
        db.collection("items")
                .whereEqualTo("groupId", currentGroupId)
                .whereEqualTo("status", "Out")
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    
                    List<InventoryItem> items = new ArrayList<>();
                    if (value != null) {
                        for (QueryDocumentSnapshot doc : value) {
                            items.add(doc.toObject(InventoryItem.class));
                        }
                    }
                    adapter.setItems(items);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
