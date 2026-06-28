package com.example.myjournal.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.example.myjournal.ui.analytics.AnalyticsFragment;
import com.example.myjournal.ui.home.HomeFragment;
import com.example.myjournal.ui.profile.ProfileFragment;
import com.example.myjournal.ui.search.SearchFragment;
import com.example.myjournal.ui.write.WriteFragment;

public class MainViewPagerAdapter extends FragmentStateAdapter {

    public MainViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        // Check if user is authenticated
        if (FirebaseAuthHelper.getInstance().getCurrentUser() == null) {
            // Return empty fragment or handle unauthenticated state
            return new Fragment(); // Return empty fragment for unauthenticated users
        }
        
        switch (position) {
            case 0:
                return new HomeFragment();
            case 1:
                return new AnalyticsFragment();
            case 2:
                return new WriteFragment();
            case 3:
                return new SearchFragment();
            case 4:
                return new ProfileFragment();
            default:
                return new HomeFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 5; // Home, Analytics, Write, Search, Profile
    }
    
    @Override
    public long getItemId(int position) {
        return position;
    }
    
    @Override
    public boolean containsItem(long itemId) {
        return itemId >= 0 && itemId < getItemCount();
    }
}
