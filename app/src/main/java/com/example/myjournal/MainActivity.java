package com.example.myjournal;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.bumptech.glide.Glide;
import com.example.myjournal.adapter.MainViewPagerAdapter;
import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import androidx.viewpager2.widget.ViewPager2;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private AppBarConfiguration mAppBarConfiguration;
    private NavController navController;
        private ViewPager2 viewPager;
    private MainViewPagerAdapter viewPagerAdapter;

    @Override
    protected void attachBaseContext(Context base) {
        SharedPreferences prefs = base.getSharedPreferences("accessibility_prefs", Context.MODE_PRIVATE);
        float fontScale = prefs.getFloat("font_scale", 1.0f);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.fontScale = fontScale;
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // 2. Inisialisasi View
        DrawerLayout drawer = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);

        mAppBarConfiguration = new AppBarConfiguration.Builder(
                R.id.nav_home, R.id.nav_write, R.id.nav_analytics)
                .setOpenableLayout(drawer)
                .build();

        // 4. Setup NavController dengan cara yang aman untuk Java
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();

            // Hubungkan ActionBar, Drawer, dan BottomNav dengan NavController
            NavigationUI.setupActionBarWithNavController(this, navController, mAppBarConfiguration);
            NavigationUI.setupWithNavController(navigationView, navController);
            NavigationUI.setupWithNavController(bottomNavigationView, navController);
            
            // Load profile photo in navigation drawer header
            loadProfilePhotoInNavHeader(navigationView);

            // Handle navigation item clicks
            navigationView.setNavigationItemSelectedListener(item -> {
                int itemId = item.getItemId();
                
                if (itemId == R.id.nav_logout) {
                    handleLogout();
                    return true;
                } else if (itemId == R.id.nav_settings) {
                    navController.navigate(R.id.nav_settings);
                    drawer.closeDrawers();
                    return true;
                } else if (itemId == R.id.nav_accessibility) {
                    navController.navigate(R.id.nav_accessibility);
                    drawer.closeDrawers();
                    return true;
                } else if (itemId == R.id.nav_home) {
                    // Navigate to ViewPager2 home tab
                    if (viewPager != null) {
                        viewPager.setCurrentItem(0, true);
                    }
                    drawer.closeDrawers();
                    return true;
                } else if (itemId == R.id.nav_write) {
                    // Navigate to ViewPager2 write tab
                    if (viewPager != null) {
                        viewPager.setCurrentItem(2, true);
                    }
                    drawer.closeDrawers();
                    return true;
                } else if (itemId == R.id.nav_analytics) {
                    // Navigate to ViewPager2 analytics tab
                    if (viewPager != null) {
                        viewPager.setCurrentItem(1, true);
                    }
                    drawer.closeDrawers();
                    return true;
                } else if (itemId == R.id.nav_profile) {
                    // Navigate to ViewPager2 profile tab
                    if (viewPager != null) {
                        viewPager.setCurrentItem(4, true);
                    }
                    drawer.closeDrawers();
                    return true;
                } else if (itemId == R.id.nav_search) {
                    // Navigate to ViewPager2 search tab
                    if (viewPager != null) {
                        viewPager.setCurrentItem(3, true);
                    }
                    drawer.closeDrawers();
                    return true;
                } else {
                    // Handle other navigation items
                    NavigationUI.onNavDestinationSelected(item, navController);
                    drawer.closeDrawers();
                    return true;
                }
            });

            // Listen for destination changes to show/hide navigation components
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int destId = destination.getId();
                
                // Check if nav_host_fragment has custom fragments (not part of NavController)
                androidx.fragment.app.FragmentContainerView navHost = findViewById(R.id.nav_host_fragment);
                boolean hasCustomFragment = false;
                if (navHost != null && navHost.getVisibility() == View.VISIBLE) {
                    androidx.fragment.app.Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
                    if (currentFragment != null && !(currentFragment instanceof androidx.navigation.fragment.NavHostFragment)) {
                        hasCustomFragment = true;
                    }
                }
                
                // Only apply visibility changes if no custom fragment is present
                if (!hasCustomFragment) {
                    if (destId == R.id.nav_login || destId == R.id.nav_register) {
                        // Hide navigation components on auth screens
                        bottomNavigationView.setVisibility(View.GONE);
                        drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
                        // Hide ViewPager2 on auth screens (with null check)
                        if (viewPager != null) {
                            viewPager.setVisibility(View.GONE);
                        }
                        // Show NavHost on auth screens
                        findViewById(R.id.nav_host_fragment).setVisibility(View.VISIBLE);
                        // Hide toolbar on auth screens
                        Toolbar authToolbar = findViewById(R.id.toolbar);
                        if (authToolbar != null) {
                            authToolbar.setVisibility(View.GONE);
                        }
                    } else if (destId == R.id.nav_settings || destId == R.id.nav_accessibility || destId == R.id.nav_about) {
                        // Full-screen NavController destinations — hide ViewPager, show NavHost
                        bottomNavigationView.setVisibility(View.GONE);
                        if (viewPager != null) viewPager.setVisibility(View.GONE);
                        findViewById(R.id.nav_host_fragment).setVisibility(View.VISIBLE);
                        // Update NavHost constraints to take full screen
                        if (navHost != null) {
                            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) navHost.getLayoutParams();
                            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
                            params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
                            navHost.setLayoutParams(params);
                        }
                    } else {
                        // Show navigation components on other screens
                        bottomNavigationView.setVisibility(View.VISIBLE);
                        drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
                        // Show ViewPager2 on other screens (with null check)
                        if (viewPager != null) {
                            viewPager.setVisibility(View.VISIBLE);
                        }
                        // Hide NavHost on main screens
                        findViewById(R.id.nav_host_fragment).setVisibility(View.GONE);
                        // Show toolbar on main screens
                        Toolbar mainToolbar = findViewById(R.id.toolbar);
                        if (mainToolbar != null) {
                            mainToolbar.setVisibility(View.VISIBLE);
                        }
                    }
                }
            });
            
            // Add back stack listener to restore navigation components when returning from custom fragments
            getSupportFragmentManager().addOnBackStackChangedListener(() -> {
                androidx.fragment.app.Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
                // If no custom fragment is present (back to main screens), restore navigation
                if (currentFragment == null || currentFragment instanceof androidx.navigation.fragment.NavHostFragment) {
                    if (navController.getCurrentDestination() != null) {
                        int destId = navController.getCurrentDestination().getId();
                        if (destId != R.id.nav_login && destId != R.id.nav_register) {
                            // Restore navigation components
                            bottomNavigationView.setVisibility(View.VISIBLE);
                            drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
                            if (viewPager != null) {
                                viewPager.setVisibility(View.VISIBLE);
                            }
                            findViewById(R.id.nav_host_fragment).setVisibility(View.GONE);
                            Toolbar mainToolbar = findViewById(R.id.toolbar);
                            if (mainToolbar != null) {
                                mainToolbar.setVisibility(View.VISIBLE);
                            }
                            // Restore NavHost constraints
                            androidx.fragment.app.FragmentContainerView navHostView = findViewById(R.id.nav_host_fragment);
                            if (navHostView != null) {
                                ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) navHostView.getLayoutParams();
                                params.topToBottom = R.id.toolbar;
                                params.bottomToTop = R.id.bottom_navigation;
                                navHostView.setLayoutParams(params);
                            }
                        }
                    }
                }
            });
        }

        // Setup ViewPager2 for TikTok-style swipe navigation
        setupViewPager();
        
        // Setup bottom navigation with ViewPager2
        setupBottomNavigation();
        
        // Check Firebase user status
        checkFirebaseUser();
        
        // Initial visibility setup based on authentication state
        if (FirebaseAuthHelper.getInstance().getCurrentUser() == null) {
            // User not logged in - show login screen
            if (viewPager != null) {
                viewPager.setVisibility(View.GONE);
            }
            findViewById(R.id.nav_host_fragment).setVisibility(View.VISIBLE);
            bottomNavigationView.setVisibility(View.GONE);
            drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
            // Hide toolbar on auth screens
            Toolbar authToolbar = findViewById(R.id.toolbar);
            if (authToolbar != null) {
                authToolbar.setVisibility(View.GONE);
            }
            // Update NavHost constraints to take full screen
            androidx.fragment.app.FragmentContainerView navHost = findViewById(R.id.nav_host_fragment);
            if (navHost != null) {
                ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) navHost.getLayoutParams();
                params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
                params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
                navHost.setLayoutParams(params);
            }
        } else {
            // User logged in - show main app
            if (viewPager != null) {
                viewPager.setVisibility(View.VISIBLE);
            }
            findViewById(R.id.nav_host_fragment).setVisibility(View.GONE);
            bottomNavigationView.setVisibility(View.VISIBLE);
            drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
            // Show toolbar on main screens
            Toolbar mainToolbar = findViewById(R.id.toolbar);
            if (mainToolbar != null) {
                mainToolbar.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh profile photo in sidebar when returning to MainActivity
        NavigationView navigationView = findViewById(R.id.nav_view);
        if (navigationView != null) {
            loadProfilePhotoInNavHeader(navigationView);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        // Biar tombol burger dan back di toolbar berfungsi
        return NavigationUI.navigateUp(navController, mAppBarConfiguration)
                || super.onSupportNavigateUp();
    }

    // Swipe gesture setup removed since ViewPager2 handles swipe automatically

    
    private void setupViewPager() {
        viewPager = findViewById(R.id.view_pager);
        viewPagerAdapter = new MainViewPagerAdapter(this);
        viewPager.setAdapter(viewPagerAdapter);
        
        // Set orientation for horizontal swipe
        viewPager.setOrientation(ViewPager2.ORIENTATION_HORIZONTAL);
        
        // Reduce offscreen page limit to save memory
        viewPager.setOffscreenPageLimit(2);
        
        // Enable smooth scrolling
        viewPager.setCurrentItem(0, false);
        
        // Update toolbar title when page changes
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                String title = "My Journal";
                switch (position) {
                    case 0:
                        title = "Home";
                        break;
                    case 1:
                        title = "Analytics";
                        break;
                    case 2:
                        title = "Write";
                        break;
                    case 3:
                        title = "Search";
                        break;
                    case 4:
                        title = "Profile";
                        break;
                }
                getSupportActionBar().setTitle(title);
            }
        });
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                viewPager.setCurrentItem(0, true);
                return true;
            } else if (itemId == R.id.nav_analytics) {
                viewPager.setCurrentItem(1, true);
                return true;
            } else if (itemId == R.id.nav_write) {
                viewPager.setCurrentItem(2, true);
                return true;
            } else if (itemId == R.id.nav_search) {
                viewPager.setCurrentItem(3, true);
                return true;
            } else if (itemId == R.id.nav_profile) {
                viewPager.setCurrentItem(4, true);
                return true;
            }
            return false;
        });
        
        // Sync bottom navigation with ViewPager2
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                switch (position) {
                    case 0:
                        bottomNavigationView.setSelectedItemId(R.id.nav_home);
                        break;
                    case 1:
                        bottomNavigationView.setSelectedItemId(R.id.nav_analytics);
                        break;
                    case 2:
                        bottomNavigationView.setSelectedItemId(R.id.nav_write);
                        break;
                    case 3:
                        bottomNavigationView.setSelectedItemId(R.id.nav_search);
                        break;
                    case 4:
                        bottomNavigationView.setSelectedItemId(R.id.nav_profile);
                        break;
                }
            }
        });
    }

    private void checkFirebaseUser() {
        FirebaseUser user = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (user != null) {
            // Navigate to home if user is already logged in
            if (navController != null) {
                // Check if current destination is login, then navigate to home
                if (navController.getCurrentDestination() != null && 
                    navController.getCurrentDestination().getId() == R.id.nav_login) {
                    navController.navigate(R.id.nav_login_to_home);
                }
            }
        } else {
            // Ensure we're on login screen if not logged in
            if (navController != null) {
                if (navController.getCurrentDestination() != null && 
                    navController.getCurrentDestination().getId() != R.id.nav_login) {
                    navController.navigate(R.id.nav_home_to_login);
                }
            }
        }
    }
    
    private void loadProfilePhotoInNavHeader(NavigationView navigationView) {
        FirebaseUser user = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (user == null) return;
        
        // Get header view
        View headerView = navigationView.getHeaderView(0);
        if (headerView == null) return;
        
        ImageView profileImageView = headerView.findViewById(R.id.imageView);
        TextView userNameTextView = headerView.findViewById(R.id.userNameText);
        TextView emailTextView = headerView.findViewById(R.id.textView);
        
        // Set user name
        if (userNameTextView != null) {
            String displayName = user.getDisplayName();
            if (displayName != null && !displayName.isEmpty()) {
                userNameTextView.setText(displayName);
            } else if (user.getEmail() != null) {
                // Use email prefix as name
                String email = user.getEmail();
                String nameFromEmail = email.substring(0, email.indexOf("@"));
                nameFromEmail = nameFromEmail.substring(0, 1).toUpperCase() + nameFromEmail.substring(1).toLowerCase();
                userNameTextView.setText(nameFromEmail);
            } else {
                userNameTextView.setText("User");
            }
        }
        
        // Set email
        if (emailTextView != null && user.getEmail() != null) {
            emailTextView.setText(user.getEmail());
        }
        
        if (profileImageView == null) return;
        
        // Check Firebase Auth photo URL (Google sign-in)
        android.net.Uri photoUri = user.getPhotoUrl();
        if (photoUri != null) {
            Glide.with(this)
                    .load(photoUri)
                    .placeholder(R.mipmap.ic_launcher_round)
                    .error(R.mipmap.ic_launcher_round)
                    .circleCrop()
                    .into(profileImageView);
        } else {
            // Check Firestore for base64 image (email/password users)
            FirebaseFirestore.getInstance()
                    .collection("images")
                    .whereEqualTo("userId", user.getUid())
                    .whereEqualTo("type", "profile")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            String base64Image = querySnapshot.getDocuments().get(0).getString("image");
                            if (base64Image != null && !base64Image.isEmpty()) {
                                try {
                                    byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
                                    Glide.with(this)
                                            .load(imageBytes)
                                            .placeholder(R.mipmap.ic_launcher_round)
                                            .error(R.mipmap.ic_launcher_round)
                                            .circleCrop()
                                            .into(profileImageView);
                                } catch (Exception e) {
                                    profileImageView.setImageResource(R.mipmap.ic_launcher_round);
                                }
                            } else {
                                profileImageView.setImageResource(R.mipmap.ic_launcher_round);
                            }
                        } else {
                            profileImageView.setImageResource(R.mipmap.ic_launcher_round);
                        }
                    })
                    .addOnFailureListener(e -> {
                        profileImageView.setImageResource(R.mipmap.ic_launcher_round);
                    });
        }
    }

    private void handleLogout() {
        FirebaseAuthHelper.getInstance().signOut();
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        
        // Restart activity to ensure login screen appears
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}