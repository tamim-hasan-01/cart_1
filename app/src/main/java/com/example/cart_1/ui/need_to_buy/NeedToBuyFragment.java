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
    private com.google.firebase.firestore.ListenerRegistration groupsListener;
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

        // First, listen to which groups the user is in
        groupsListener = db.collection("groups")
                .whereArrayContains("memberIds", currentUserId)
                .addSnapshotListener((groupsSnapshot, groupError) -> {
                    if (groupError != null || groupsSnapshot == null || binding == null) return;

                    Map<String, String> groupIdToName = new HashMap<>();
                    groupIdToName.put(currentUserId, "Personal"); // Map personal items
                    List<String> userGroupIds = new ArrayList<>();
                    userGroupIds.add(currentUserId);

                    for (QueryDocumentSnapshot doc : groupsSnapshot) {
                        Group group = doc.toObject(Group.class);
                        groupIdToName.put(group.getId(), group.getName());
                        userGroupIds.add(group.getId());
                    }

                    // Now, setup or update the items listener to only watch these groups with status "Out"
                    if (itemsListener != null) {
                        itemsListener.remove();
                    }

                    itemsListener = db.collection("items")
                            .whereEqualTo("status", "Out")
                            .whereIn("groupId", userGroupIds)
                            .addSnapshotListener((itemsSnapshot, error) -> {
                                if (error != null) {
                                    android.util.Log.e("NeedToBuyFragment", "Error listening to items: " + error.getMessage());
                                    return;
                                }
                                if (itemsSnapshot == null || binding == null) return;

                                Map<String, List<InventoryItem>> groupedItems = new HashMap<>();
                                for (QueryDocumentSnapshot doc : itemsSnapshot) {
                                    InventoryItem item = doc.toObject(InventoryItem.class);
                                    String groupName = groupIdToName.get(item.getGroupId());
                                    if (groupName != null) {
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
        if (groupsListener != null) {
            groupsListener.remove();
        }
        binding = null;
    }
}
