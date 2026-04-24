package com.example.cart_1.ui.groups;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.cart_1.databinding.FragmentGroupInfoBinding;
import com.example.cart_1.model.Group;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GroupInfoFragment extends Fragment {

    private FragmentGroupInfoBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String currentUserId;
    private String groupId;
    private MemberAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupInfoBinding.inflate(inflater, container, false);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUserId = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;
        
        if (getArguments() != null) {
            groupId = getArguments().getString("groupId");
        }
        
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new MemberAdapter(new ArrayList<>());
        binding.recyclerViewMembers.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewMembers.setAdapter(adapter);

        fetchGroupDetails();

        binding.buttonCopyCode.setOnClickListener(v -> copyToClipboard());
    }

    private void fetchGroupDetails() {
        if (groupId == null) return;

        db.collection("groups").document(groupId).addSnapshotListener((value, error) -> {
            if (error != null || value == null || !value.exists()) return;

            Group group = value.toObject(Group.class);
            if (group != null) {
                updateUI(group);
            }
        });
    }

    private void updateUI(Group group) {
        binding.textGroupName.setText(group.getName());
        binding.textGroupCode.setText("Invite Code: " + group.getInviteCode());

        boolean isAdmin = group.getAdminId().equals(currentUserId);
        if (isAdmin) {
            binding.buttonDeleteGroup.setVisibility(View.VISIBLE);
            binding.buttonLeaveGroup.setVisibility(View.GONE);
        } else {
            binding.buttonDeleteGroup.setVisibility(View.GONE);
            binding.buttonLeaveGroup.setVisibility(View.VISIBLE);
        }

        binding.buttonLeaveGroup.setOnClickListener(v -> leaveGroup(group));
        binding.buttonDeleteGroup.setOnClickListener(v -> deleteGroup(group));

        fetchMembers(group.getMemberIds(), group.getAdminId());
    }

    private void fetchMembers(List<String> memberIds, String adminId) {
        if (memberIds == null || memberIds.isEmpty()) return;

        List<MemberAdapter.Member> members = new java.util.concurrent.CopyOnWriteArrayList<>();
        final int totalMembers = memberIds.size();
        
        for (String uid : memberIds) {
            db.collection("users").document(uid).get().addOnCompleteListener(task -> {
                String memberName = "Unknown User";
                
                if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                    DocumentSnapshot doc = task.getResult();
                    memberName = doc.getString("name");
                    if (memberName == null || memberName.isEmpty()) {
                        memberName = doc.getString("email");
                    }
                } else if (uid.equals(currentUserId)) {
                    // Self-repair: If current user document is missing, use Auth data
                    com.google.firebase.auth.FirebaseUser user = mAuth.getCurrentUser();
                    if (user != null) {
                        memberName = user.getDisplayName() != null ? user.getDisplayName() : user.getEmail();
                        // Sync to Firestore for others to see
                        java.util.Map<String, Object> userData = new java.util.HashMap<>();
                        userData.put("uid", uid);
                        userData.put("name", memberName);
                        userData.put("email", user.getEmail());
                        db.collection("users").document(uid).set(userData);
                    }
                }

                boolean isAdmin = uid.equals(adminId);
                members.add(new MemberAdapter.Member(uid, memberName != null ? memberName : "Unknown User", isAdmin));
                
                if (members.size() == totalMembers) {
                    // Create a sorted list to maintain consistent order if desired
                    List<MemberAdapter.Member> sortedMembers = new ArrayList<>(members);
                    // Sort admin to top
                    Collections.sort(sortedMembers, (m1, m2) -> Boolean.compare(m2.isAdmin(), m1.isAdmin()));
                    adapter.setMembers(sortedMembers);
                }
            });
        }
    }

    private void copyToClipboard() {
        String codeText = binding.textGroupCode.getText().toString();
        String code = codeText.replace("Invite Code: ", "");
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Group Invite Code", code);
        clipboard.setPrimaryClip(clip);
        Toast.makeText(getContext(), "Code copied to clipboard", Toast.LENGTH_SHORT).show();
    }

    private void leaveGroup(Group group) {
        db.collection("groups").document(group.getId())
                .update("memberIds", FieldValue.arrayRemove(currentUserId))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Left group", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).popBackStack();
                });
    }

    private void deleteGroup(Group group) {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Group")
                .setMessage("Are you sure you want to delete this group and all its items and logs?")
                .setPositiveButton("Delete", (d, w) -> {
                    String gId = group.getId();
                    com.google.firebase.firestore.WriteBatch batch = db.batch();

                    // Step 1: Query and add items to batch
                    db.collection("items").whereEqualTo("groupId", gId).get()
                            .addOnSuccessListener(itemSnapshots -> {
                                for (DocumentSnapshot doc : itemSnapshots) {
                                    batch.delete(doc.getReference());
                                }

                                // Step 2: Query and add logs to batch
                                db.collection("logs").whereEqualTo("groupId", gId).get()
                                        .addOnSuccessListener(logSnapshots -> {
                                            for (DocumentSnapshot doc : logSnapshots) {
                                                batch.delete(doc.getReference());
                                            }

                                            // Step 3: Delete group document
                                            batch.delete(db.collection("groups").document(gId));

                                            // Step 4: Commit everything
                                            batch.commit().addOnSuccessListener(aVoid -> {
                                                Toast.makeText(getContext(), "Group and all data deleted", Toast.LENGTH_SHORT).show();
                                                if (isAdded()) {
                                                    Navigation.findNavController(requireView()).popBackStack();
                                                }
                                            }).addOnFailureListener(e -> {
                                                Toast.makeText(getContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                            });
                                        });
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
