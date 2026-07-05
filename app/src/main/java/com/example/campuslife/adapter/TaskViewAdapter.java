package com.example.campuslife.adapter;

import com.example.campuslife.fragment.PostEventReportsFragment;
import com.example.campuslife.fragment.StudentPreparationFragment;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import androidx.viewpager2.adapter.FragmentStateAdapter;

public class TaskViewAdapter extends FragmentStateAdapter {


    public TaskViewAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new StudentPreparationFragment();
            case 1:
                return new PostEventReportsFragment();
            default:
                return new StudentPreparationFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 2 ;
    }
}
