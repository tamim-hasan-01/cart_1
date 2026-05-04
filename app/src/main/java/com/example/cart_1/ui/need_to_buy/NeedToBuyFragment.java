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
import com.example.cart_1.model.Group;
import com.example.cart_1.model.InventoryItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NeedToBuyFragment extends Fragment {

    private FragmentNeedToBuyBinding binding;
    private CartGroupAdapter adapter;
    private FirebaseFirestore db;
    private com.google.firebase.firestore.ListenerRegistration itemsListener;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentNeedToBuyBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new CartGroupAdapter(new HashMap<>());
        binding.recyclerViewNeedToBuy.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewNeedToBuy.setAdapter(adapter);

        listenToNeedToBuyUpdates();
    }

    private void listenToNeedToBuyUpdates() {
        if (currentUserId == null) return;

        // Listen for all items with status "Out"
        itemsListener = db.collection("items")
                .whereEqualTo("status", "Out")
                .addSnapshotListener((itemsSnapshot, error) -> {
                    if (error != null || itemsSnapshot == null || binding == null) return;

                    List<InventoryItem> allOutItems = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : itemsSnapshot) {
                        allOutItems.add(doc.toObject(InventoryItem.class));
                    }

                    // Fetch groups to filter items and get group names
                    db.collection("groups")
                            .whereArrayContains("memberIds", currentUserId)
                            .get()
                            .addOnSuccessListener(groupsSnapshot -> {
                                if (binding == null) return;
                                
                                Map<String, String> groupIdToName = new HashMap<>();
                                groupIdToName.put(currentUserId, "Personal"); // Map personal items

                                for (QueryDocumentSnapshot doc : groupsSnapshot) {
                                    Group group = doc.toObject(Group.class);
                                    groupIdToName.put(group.getId(), group.getName());
                                }

                                Map<String, List<InventoryItem>> groupedItems = new HashMap<>();
                                for (InventoryItem item : allOutItems) {
                                    if (groupIdToName.containsKey(item.getGroupId())) {
                                        String groupName = groupIdToName.get(item.getGroupId());
                                        if (!groupedItems.containsKey(groupName)) {
                                            groupedItems.put(groupName, new ArrayList<>());
                                        }
                                        groupedItems.get(groupName).add(item);
                                    }
                                }
                                adapter.setData(groupedItems);
                            });
                });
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
