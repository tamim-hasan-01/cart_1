package com.example.cart_1.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import com.example.cart_1.databinding.FragmentGroupHistoryBinding;
import com.google.android.material.tabs.TabLayout;

public class GroupHistoryFragment extends Fragment {

    private FragmentGroupHistoryBinding binding;
    private String groupId;
    private String startTab;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGroupHistoryBinding.inflate(inflater, container, false);
        if (getArguments() != null) {
            groupId = getArguments().getString("groupId");
            startTab = getArguments().getString("startTab", "items");
        }
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.viewPager.setAdapter(new HistoryPagerAdapter(this, groupId));

        // Manual setup for Main Tabs to have only two tabs: Items and Logs
        binding.tabLayoutMain.addTab(binding.tabLayoutMain.newTab().setText("Items"));
        binding.tabLayoutMain.addTab(binding.tabLayoutMain.newTab().setText("Logs"));

        binding.tabLayoutMain.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    binding.viewPager.setCurrentItem(0);
                } else if (binding.viewPager.getCurrentItem() == 0) {
                    // If switching from Items to Logs, default to first sub-tab (Status)
                    binding.viewPager.setCurrentItem(1);
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Sub-tabs for Logs: Status (1), Bought (2)
        binding.tabLayoutLogs.addTab(binding.tabLayoutLogs.newTab().setText("Status"));
        binding.tabLayoutLogs.addTab(binding.tabLayoutLogs.newTab().setText("Bought"));

        binding.viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (position == 0) {
                    binding.tabLayoutMain.selectTab(binding.tabLayoutMain.getTabAt(0));
                    binding.tabLayoutLogs.setVisibility(View.GONE);
                } else {
                    binding.tabLayoutMain.selectTab(binding.tabLayoutMain.getTabAt(1));
                    binding.tabLayoutLogs.setVisibility(View.VISIBLE);
                    // Sync sub-tab selection
                    binding.tabLayoutLogs.selectTab(binding.tabLayoutLogs.getTabAt(position - 1));
                }
            }
        });

        binding.tabLayoutLogs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                binding.viewPager.setCurrentItem(tab.getPosition() + 1);
            }
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}
            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Handle start destination
        if ("logs".equals(startTab)) {
            binding.viewPager.setCurrentItem(1, false);
        } else {
            binding.viewPager.setCurrentItem(0, false);
        }
    }

    private static class HistoryPagerAdapter extends FragmentStateAdapter {
        private final String groupId;

        public HistoryPagerAdapter(@NonNull Fragment fragment, String groupId) {
            super(fragment);
            this.groupId = groupId;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return GroupItemsFragment.newInstance(groupId);
                case 1:
                    return StatusHistoryFragment.newInstance(groupId);
                default:
                    return BoughtHistoryFragment.newInstance(groupId);
            }
        }

        @Override
        public int getItemCount() {
            return 3; // Items, Status, Bought
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
