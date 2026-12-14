package com.example.mudis;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

/**
 * A {@link FragmentStateAdapter} that provides the fragments for the Profile screen's ViewPager2.
 * This adapter manages the "Commentaries" and "Complaints" tabs.
 */
public class ProfilePagerAdapter extends FragmentStateAdapter {

    /**
     * Constructs a new ProfilePagerAdapter.
     *
     * @param fragment The parent fragment for this adapter. This is typically the fragment
     *                 containing the ViewPager2.
     */
    public ProfilePagerAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    /**
     * Creates a new fragment based on the given position.
     *
     * @param position The position of the fragment to create (0 for MyCommentariesFragment, 1 for MyComplaintsFragment).
     * @return The created Fragment.
     */
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 0) {
            return new MyCommentariesFragment();
        } else {
            return new MyComplaintsFragment();
        }
    }

    /**
     * Returns the total number of items in the adapter.
     * This represents the number of tabs in the ViewPager2.
     *
     * @return The total number of items available for display.
     */
    @Override
    public int getItemCount() {
        return 2;  // We have two tabs: Commentaries and Complaints
    }
}