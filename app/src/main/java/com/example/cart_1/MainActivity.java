package com.example.cart_1;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.example.cart_1.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NavController navController;
    private static final String PREFS_NAME = "theme_prefs";
    private static final String KEY_IS_DARK_MODE = "is_dark_mode";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Load theme preference before super.onCreate
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean(KEY_IS_DARK_MODE, true); // Default to true (Dark Mode)
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();

            // Set dynamic start destination based on auth state
            NavGraph navGraph = navController.getNavInflater().inflate(R.navigation.mobile_navigation);
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                navGraph.setStartDestination(R.id.navigation_inventory);
            } else {
                navGraph.setStartDestination(R.id.loginFragment);
            }
            navController.setGraph(navGraph);

            NavigationUI.setupWithNavController(binding.navView, navController);

            binding.navView.setOnItemSelectedListener(item -> {
                if (item.getItemId() == R.id.navigation_profile) {
                    if (binding.drawerLayout.isDrawerOpen(GravityCompat.END)) {
                        binding.drawerLayout.closeDrawer(GravityCompat.END);
                    } else {
                        setupProfileDrawer();
                        binding.drawerLayout.openDrawer(GravityCompat.END);
                    }
                    return false;
                }

                // Force reset to the top-level fragment of the tab
                NavOptions options = new NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(navController.getGraph().getStartDestinationId(), false)
                        .setRestoreState(false) // Disable state restoration to always show the root fragment
                        .build();

                try {
                    navController.navigate(item.getItemId(), null, options);
                    return true;
                } catch (IllegalArgumentException e) {
                    return NavigationUI.onNavDestinationSelected(item, navController);
                }
            });

            // Handle back button behavior
            getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    if (binding.drawerLayout.isDrawerOpen(GravityCompat.END)) {
                        binding.drawerLayout.closeDrawer(GravityCompat.END);
                        return;
                    }

                    if (navController == null || navController.getCurrentDestination() == null) return;

                    int currentId = navController.getCurrentDestination().getId();
                    int startId = navController.getGraph().getStartDestinationId();

                    if (currentId == startId) {
                        // We are at the start destination
                        if (currentId == R.id.navigation_inventory) {
                            // Push to background instead of finishing
                            moveTaskToBack(true);
                        } else {
                            // Likely login screen or similar
                            finish();
                        }
                    } else if (currentId == R.id.navigation_groups || currentId == R.id.navigation_need_to_buy) {
                        // From main tabs, always go back to Inventory (start destination)
                        navController.popBackStack(startId, false);
                    } else {
                        // For sub-pages (Info, Logs, etc.), use default pop behavior
                        if (!navController.popBackStack()) {
                            finish();
                        }
                    }
                }
            });

            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                if (destination.getId() == R.id.loginFragment || 
                    destination.getId() == R.id.signupFragment || 
                    destination.getId() == R.id.forgotPasswordFragment) {
                    binding.navView.setVisibility(View.GONE);
                    binding.navViewSeparator.setVisibility(View.GONE);
                } else {
                    binding.navView.setVisibility(View.VISIBLE);
                    binding.navViewSeparator.setVisibility(View.VISIBLE);
                }
            });

            // Re-setup drawer if it was open during recreation (e.g., theme change)
            if (binding.drawerLayout.isDrawerOpen(GravityCompat.END)) {
                setupProfileDrawer();
            }
        }
    }

    private void setupProfileDrawer() {
        View drawerView = binding.sideNavView.findViewById(R.id.profile_drawer_content);
        if (drawerView == null) return;
        
        com.example.cart_1.databinding.DrawerProfileBinding profileBinding = com.example.cart_1.databinding.DrawerProfileBinding.bind(drawerView);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            profileBinding.textProfileName.setText(user.getDisplayName() != null ? user.getDisplayName() : "No Name");
            profileBinding.textProfileEmail.setText(user.getEmail());
        }

        profileBinding.btnRename.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.END);
            showRenameDialog();
        });

        profileBinding.btnToggleTheme.setOnClickListener(v -> {
            toggleTheme();
        });

        profileBinding.btnLogout.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.END);
            logoutUser();
        });
    }

    private void toggleTheme() {
        // Close drawer first to ensure a clean state before activity recreation
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.END)) {
            binding.drawerLayout.closeDrawer(GravityCompat.END);
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean(KEY_IS_DARK_MODE, true);
        boolean newDarkMode = !isDarkMode;

        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_DARK_MODE, newDarkMode);
        editor.apply();

        // Delay slightly to let the drawer close animation start or complete
        binding.drawerLayout.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;

            if (newDarkMode) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        }, 200);
    }

    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();
        navController.navigate(R.id.loginFragment, null, new NavOptions.Builder()
                .setPopUpTo(navController.getGraph().getStartDestinationId(), true)
                .build());
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
    }

    private void showRenameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Rename Profile");

        final EditText input = new EditText(this);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && user.getDisplayName() != null) {
            input.setText(user.getDisplayName());
        }
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                updateProfileName(newName);
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void updateProfileName(String newName) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                    .setDisplayName(newName)
                    .build();

            user.updateProfile(profileUpdates)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Also update Firestore so other users can see the change
                            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                    .collection("users").document(user.getUid())
                                    .update("name", newName)
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(MainActivity.this, "Profile updated", Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e -> {
                                        // If document doesn't exist, create it
                                        java.util.Map<String, Object> userData = new java.util.HashMap<>();
                                        userData.put("uid", user.getUid());
                                        userData.put("name", newName);
                                        userData.put("email", user.getEmail());
                                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                .collection("users").document(user.getUid())
                                                .set(userData);
                                        Toast.makeText(MainActivity.this, "Profile updated", Toast.LENGTH_SHORT).show();
                                    });
                        } else {
                            Toast.makeText(MainActivity.this, "Update failed", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }
}