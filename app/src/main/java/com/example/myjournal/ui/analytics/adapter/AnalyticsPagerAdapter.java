package com.example.myjournal.ui.analytics.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.myjournal.ui.analytics.tabs.MonthlyFragment;
import com.example.myjournal.ui.analytics.tabs.WeeklyFragment;

public class AnalyticsPagerAdapter extends FragmentStateAdapter {

    public AnalyticsPagerAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 0) {
            return new WeeklyFragment();
        } else {
            return new MonthlyFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 2;
    }
}
