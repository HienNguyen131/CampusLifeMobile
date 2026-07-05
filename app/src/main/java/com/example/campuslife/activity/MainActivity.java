package com.example.campuslife.activity;


import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.campuslife.R;

import com.example.campuslife.fragment.HomeFragment;
import com.example.campuslife.fragment.PostsFragment;
import com.example.campuslife.fragment.ProfileFragment;
import com.example.campuslife.fragment.TasksFragment;
import com.example.campuslife.fragment.TicketFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    public static final String CHANNEL_ID = "activity_reminder_channel";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        BottomNavigationView bottomBar = findViewById(R.id.bottomBar);

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
            bottomBar.setSelectedItemId(R.id.nav_home);
        }
        bottomBar.setOnItemSelectedListener(item -> {
            Fragment fragment = null;
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                fragment = new HomeFragment();
            } else if (id == R.id.nav_profile) {
                fragment = new ProfileFragment();
            } else if (id == R.id.nav_ticket) {
                fragment = new TicketFragment();
            }
//            else if (id == R.id.nav_score) {
//                fragment = new ScoreFragment();
//            }
            else if (id==R.id.nav_tasks){
                fragment = new TasksFragment();
            }else if (id==R.id.nav_feeds){
                fragment = new PostsFragment();
            }
            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }
            return false;
        });

    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}