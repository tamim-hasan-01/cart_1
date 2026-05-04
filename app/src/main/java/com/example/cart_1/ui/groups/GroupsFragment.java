package com.example.cart_1.ui.groups;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import com.example.cart_1.databinding.FragmentGroupsBinding;
import com.example.cart_1.model.Group;
import com.example.cart_1.model.InventoryItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class GroupsFragment extends Fragment implements GroupAdapter.OnGroupClickListener {

    private FragmentGroupsBinding binding;
    private GroupAdapter adapter;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private com.google.firebase.firestore.ListenerRegistration groupsListener;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupsBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUserId = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new GroupAdapter(new ArrayList<>(), this);
        binding.recyclerViewGroups.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewGroups.setAdapter(adapter);

        binding.fabAddGroup.setOnClickListener(this::showAddGroupMenu);

        listenToGroups();
    }

    private void showAddGroupMenu(View view) {
        PopupMenu popup = new PopupMenu(getContext(), view);
        popup.getMenuInflater().inflate(R.menu.groups_popup_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_create_group) {
                showCreateGroupDialog();
                return true;
            } else if (id == R.id.action_join_group) {
                showJoinGroupDialog();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void showCreateGroupDialog() {
        EditText input = new EditText(getContext());
        input.setHint("Group Name");
        new AlertDialog.Builder(getContext())
                .setTitle("Create Group")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) createGroup(name);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createGroup(String name) {
        String groupId = UUID.randomUUID().toString();
        String inviteCode = generateInviteCode();
        Group group = new Group(groupId, name, currentUserId, Arrays.asList(currentUserId), inviteCode);

        db.collection("groups").document(groupId).set(group)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Group created", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private String generateInviteCode() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 6; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void showJoinGroupDialog() {
        EditText input = new EditText(getContext());
        input.setHint("6-digit code");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        new AlertDialog.Builder(getContext())
                .setTitle("Join Group")
                .setMessage("Enter the 6-digit alphanumeric code")
                .setView(input)
                .setPositiveButton("Join", (dialog, which) -> {
                    String code = input.getText().toString().trim().toLowerCase();
                    if (code.length() == 6) joinGroup(code);
                    else Toast.makeText(getContext(), "Code must be 6 characters", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void joinGroup(String code) {
        db.collection("groups").whereEqualTo("inviteCode", code).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        String groupId = queryDocumentSnapshots.getDocuments().get(0).getId();
                        db.collection("groups").document(groupId)
                                .update("memberIds", FieldValue.arrayUnion(currentUserId))
                                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Joined group", Toast.LENGTH_SHORT).show());
                    } else {
                        Toast.makeText(getContext(), "Invalid code", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void listenToGroups() {
        if (currentUserId == null) return;
        groupsListener = db.collection("groups").whereArrayContains("memberIds", currentUserId)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null || binding == null) return;
                    List<Group> groups = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : value) {
                        groups.add(doc.toObject(Group.class));
                    }
                    adapter.setGroups(groups);
                });
    }

    @Override
    public void onAddItemClick(Group group) {
        EditText input = new EditText(getContext());
        input.setHint("Item Name");
        new AlertDialog.Builder(getContext())
                .setTitle("Add Item to " + group.getName())
                .setView(input)
                .setPositiveButton("Add", (dialog, which) -> {
                    String itemName = input.getText().toString().trim();
                    if (!itemName.isEmpty()) addItemToGroup(itemName, group.getId());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addItemToGroup(String name, String groupId) {
        String id = UUID.randomUUID().toString();
        InventoryItem item = new InventoryItem(id, name, "Stocked", groupId);
        
        com.google.firebase.auth.FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            item.setLastUpdatedBy(user.getUid());
            item.setLastUpdatedByName(user.getDisplayName() != null ? user.getDisplayName() : user.getEmail());
        }

        db.collection("items").document(id).set(item)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Item added to group", Toast.LENGTH_SHORT).show();
                    // Add initial status log
                    if (user != null) {
                        String logId = UUID.randomUUID().toString();
                        com.example.cart_1.model.LogEntry log = new com.example.cart_1.model.LogEntry(
                                logId, id, name, groupId,
                                user.getUid(), 
                                user.getDisplayName() != null ? user.getDisplayName() : user.getEmail(),
                                "Stocked", "STATUS"
                        );
                        db.collection("logs").document(logId).set(log);
                    }
                });
    }

    @Override
    public void onInfoClick(Group group) {
        Bundle bundle = new Bundle();
        bundle.putString("groupId", group.getId());
        androidx.navigation.Navigation.findNavController(requireView())
                .navigate(R.id.action_navigation_groups_to_groupInfoFragment, bundle);
    }

    @Override
    public void onLogsClick(Group group) {
        Bundle bundle = new Bundle();
        bundle.putString("groupId", group.getId());
        bundle.putString("startTab", "logs");
        androidx.navigation.Navigation.findNavController(requireView())
                .navigate(R.id.action_navigation_groups_to_groupHistoryFragment, bundle);
    }

    @Override
    public void onItemsClick(Group group) {
        Bundle bundle = new Bundle();
        bundle.putString("groupId", group.getId());
        bundle.putString("startTab", "items");
        androidx.navigation.Navigation.findNavController(requireView())
                .navigate(R.id.action_navigation_groups_to_groupHistoryFragment, bundle);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (groupsListener != null) {
            groupsListener.remove();
        }
        binding = null;
    }
}
