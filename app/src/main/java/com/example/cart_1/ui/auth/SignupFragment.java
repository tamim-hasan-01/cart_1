package com.example.cart_1.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.example.cart_1.R;
import com.example.cart_1.databinding.FragmentSignupBinding;
import com.google.firebase.auth.FirebaseAuth;

public class SignupFragment extends Fragment {

    private FragmentSignupBinding binding;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSignupBinding.inflate(inflater, container, false);
        mAuth = FirebaseAuth.getInstance();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.loginText.setOnClickListener(v -> 
            Navigation.findNavController(v).popBackStack());

        binding.signupButton.setOnClickListener(v -> signupUser());
    }

    private void signupUser() {
        String name = binding.nameEditText.getText().toString().trim();
        String email = binding.emailEditText.getText().toString().trim();
        String password = binding.passwordEditText.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            binding.nameLayout.setError("Name is required");
            return;
        } else {
            binding.nameLayout.setError(null);
        }

        if (TextUtils.isEmpty(email)) {
            binding.emailLayout.setError("Email is required");
            return;
        } else {
            binding.emailLayout.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            binding.passwordLayout.setError("Password is required");
            return;
        } else if (password.length() < 6) {
            binding.passwordLayout.setError("Password must be at least 6 characters");
            return;
        } else {
            binding.passwordLayout.setError(null);
        }

        binding.signupButton.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();
                        java.util.Map<String, Object> user = new java.util.HashMap<>();
                        user.put("uid", uid);
                        user.put("name", name);
                        user.put("email", email);

                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("users").document(uid).set(user)
                                .addOnCompleteListener(dbTask -> {
                                    binding.signupButton.setEnabled(true);
                                    Toast.makeText(getContext(), "Registration successful!", Toast.LENGTH_SHORT).show();
                                    Navigation.findNavController(requireView()).navigate(R.id.action_signupFragment_to_navigation_inventory);
                                });
                    } else {
                        binding.signupButton.setEnabled(true);
                        Toast.makeText(getContext(), "Registration failed: " + (task.getException() != null ? task.getException().getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}