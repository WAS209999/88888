package com.gaiji.app.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class MainPagerAdapter extends FragmentStateAdapter {

    public MainPagerAdapter(FragmentActivity fa) {
        super(fa);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0: return new ModifierFragment();
            case 1: return new BackupFragment();
            case 2: return new SettingsFragment();
            default: return new ModifierFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 3;
    }
}
