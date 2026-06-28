package com.example.myjournal.ui.home;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.myjournal.R;
import com.example.myjournal.adapter.JournalAdapter;
import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.example.myjournal.model.Journal;
import com.example.myjournal.ui.journal.JournalDetailFragment;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import android.os.Handler;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";
    private static final int JOURNAL_LIMIT = 20;
    
    private LinearLayout dateContainer;
    private ImageView profileImageView;
    private ImageView mainCardBackground;
    private RecyclerView journalsRecyclerView;
    private JournalAdapter journalAdapter;
    private FirebaseFirestore db;
    private TextView greetingTextView;
    private TextView emptyStateText;
    private DocumentSnapshot lastDocument;
    private boolean isLoading = false;
    
    // Clock views
    private TextView clockHour;
    private TextView clockMinute;
    private TextView clockPeriod;
    private Handler clockHandler;
    
    // Date filtering
    private String selectedDate;
    private SimpleDateFormat dateFormat;
    private Calendar currentCalendar;
    
    // Refresh functionality
    private SwipeRefreshLayout swipeRefreshLayout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate layout baru
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        
        // Inisialisasi views
        dateContainer = view.findViewById(R.id.date_container);
        
        // Find profile image view (perlu ditambah ID di layout)
        profileImageView = view.findViewById(R.id.profile_image);
        
        // Find greeting text view
        greetingTextView = view.findViewById(R.id.greeting_text);
        
        // Find main card background
        mainCardBackground = view.findViewById(R.id.main_card_background);
        
        // Find journals RecyclerView
        journalsRecyclerView = view.findViewById(R.id.journals_recycler_view);
        
        // Find empty state text
        emptyStateText = view.findViewById(R.id.empty_state_text);
        
        // Initialize JournalAdapter
        journalAdapter = new JournalAdapter(new ArrayList<>());
        journalsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        journalsRecyclerView.setAdapter(journalAdapter);

        // Set click listener for journal items
        journalAdapter.setOnJournalClickListener(new JournalAdapter.OnJournalClickListener() {
            @Override
            public void onJournalClick(Journal journal) {
                // Navigate to journal detail using ViewPager2 approach
                if (getActivity() != null) {
                    JournalDetailFragment detailFragment = JournalDetailFragment.newInstance(journal);
                    
                    // Hide ViewPager2 and show NavHost for detail view
                    ViewPager2 viewPager = getActivity().findViewById(R.id.view_pager);
                    if (viewPager != null) {
                        viewPager.setVisibility(View.GONE);
                    }
                    
                    // Show NavHost and add detail fragment
                    androidx.fragment.app.FragmentContainerView navHost = getActivity().findViewById(R.id.nav_host_fragment);
                    if (navHost != null) {
                        navHost.setVisibility(View.VISIBLE);
                    }
                    
                    getActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.nav_host_fragment, detailFragment)
                            .addToBackStack("home_to_detail")
                            .commit();
                }
            }
            
            @Override
            public void onJournalDelete(Journal journal) {
                // Delete journal from Firestore
                deleteJournal(journal);
            }
        });

        // Setup Firestore (must be before setupProfilePhoto which uses db)
        db = FirebaseFirestore.getInstance();
        
        // Setup profile photo
        setupProfilePhoto();
        
        // Setup time-based background
        setupTimeBasedBackground();
        
        // Initialize clock views
        clockHour = view.findViewById(R.id.clock_hour);
        clockMinute = view.findViewById(R.id.clock_minute);
        clockPeriod = view.findViewById(R.id.clock_period);
        
        // Initialize swipe refresh
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
        
        // Setup clock
        setupClock();
        
        // Setup swipe refresh
        setupSwipeRefresh();
        
        // Initialize date filtering
        currentCalendar = Calendar.getInstance();
        dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        selectedDate = dateFormat.format(currentCalendar.getTime());
        
        // Setup journals RecyclerView
        setupJournalsRecyclerView();
        
        // Load journals for current date
        loadJournals();
        
        // Panggil fungsi setup kalender
        setupDatePicker();
        
        return view;
    }

    private void setupDatePicker() {
        Calendar calendar = Calendar.getInstance();
        // Menggunakan Locale.ENGLISH agar nama hari formatnya "Mon, Tue, Wed"
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.ENGLISH);
        SimpleDateFormat displayDateFormat = new SimpleDateFormat("dd", Locale.getDefault());
        
        // Bersihkan container jika method ini dipanggil ulang
        dateContainer.removeAllViews();
        // Pastikan weight sum adalah 7 agar terbagi rata
        dateContainer.setWeightSum(7f); 

        // Tambahkan tanggal untuk 7 hari (misal: 3 hari ke belakang, hari ini, 3 hari ke depan)
        for (int i = -3; i <= 3; i++) {
            Calendar dateCalendar = (Calendar) calendar.clone();
            dateCalendar.add(Calendar.DAY_OF_MONTH, i);
            
            String dayName = dayFormat.format(dateCalendar.getTime());
            String dateNumber = displayDateFormat.format(dateCalendar.getTime());
            String fullDate = dateFormat.format(dateCalendar.getTime());
            
            // Buat view untuk setiap tanggal
            View dateView = createDateView(dayName, dateNumber, fullDate, dateCalendar);
            dateContainer.addView(dateView);
        }
    }

    private View createDateView(String day, String date, String fullDate, Calendar dateCalendar) {
        LinearLayout wrapper = new LinearLayout(getContext());
        wrapper.setOrientation(LinearLayout.VERTICAL);
        
        // Membagi rata 7 kolom
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        wrapper.setLayoutParams(params);
        wrapper.setGravity(android.view.Gravity.CENTER);

        // Check if this is the selected date
        boolean isSelected = fullDate.equals(selectedDate);
        boolean isToday = fullDate.equals(dateFormat.format(Calendar.getInstance().getTime()));

        // 1. Teks Hari (Mon, Tue)
        TextView dayText = new TextView(getContext());
        dayText.setText(day);
        dayText.setTextSize(12);
        dayText.setTextColor(isSelected ? getResources().getColor(android.R.color.holo_blue_dark) : 
                            getResources().getColor(android.R.color.darker_gray));
        dayText.setGravity(android.view.Gravity.CENTER);
        dayText.setPadding(0, 0, 0, 8); // Jarak antara nama hari dan lingkaran angka

        // 2. Lingkaran Angka Tanggal
        TextView dateNumberText = new TextView(getContext());
        dateNumberText.setText(date);
        dateNumberText.setTextSize(14);
        dateNumberText.setTypeface(null, android.graphics.Typeface.BOLD);
        dateNumberText.setGravity(android.view.Gravity.CENTER);
        
        // Atur ukuran lingkaran fix 40dp
        int circleSize = (int) (40 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(circleSize, circleSize);
        dateNumberText.setLayoutParams(circleParams);

        // Pewarnaan berdasarkan status pilihan (Dipilih = Kuning, Tidak = Putih)
        if (isSelected) {
            dateNumberText.setBackgroundResource(R.drawable.bg_circle_yellow);
            dateNumberText.setTextColor(getResources().getColor(android.R.color.white));
            dayText.setTextColor(getResources().getColor(R.color.primary));
        } else {
            dateNumberText.setBackgroundResource(R.drawable.bg_circle_white);
            dateNumberText.setTextColor(getResources().getColor(android.R.color.black));
        }

        wrapper.addView(dayText);
        wrapper.addView(dateNumberText);

        // Logika Klik (Mengganti tanggal yang aktif)
        wrapper.setOnClickListener(v -> {
            // Update selected date
            selectedDate = fullDate;
            
            // Refresh calendar to show new selection
            setupDatePicker();
            
            // Load journals for selected date
            loadJournals();
        });

        return wrapper;
    }

    private void setupProfilePhoto() {
        FirebaseUser currentUser = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (currentUser != null) {
            // Get user's name for greeting
            String userName = currentUser.getDisplayName();
            String email = currentUser.getEmail();
            
            if (userName != null && !userName.isEmpty()) {
                // Use display name
                if (greetingTextView != null) {
                    greetingTextView.setText("Hi, " + userName);
                }
            } else if (email != null && !email.isEmpty()) {
                // Extract name from email (before @)
                String nameFromEmail = email.substring(0, email.indexOf("@"));
                nameFromEmail = nameFromEmail.substring(0, 1).toUpperCase() + nameFromEmail.substring(1).toLowerCase();
                if (greetingTextView != null) {
                    greetingTextView.setText("Hi, " + nameFromEmail);
                }
            }
            
            // Load profile photo
            loadProfilePhoto(currentUser);
        } else {
            // User not logged in, show default
            profileImageView.setBackgroundResource(R.drawable.bg_circle_yellow);
        }
    }
    
    private void loadProfilePhoto(FirebaseUser user) {
        // First check Firebase Auth photo URL (for Google sign-in users)
        android.net.Uri photoUri = user.getPhotoUrl();
        if (photoUri != null) {
            // Load photo using Glide
            Glide.with(this)
                    .load(photoUri)
                    .placeholder(R.drawable.bg_circle_yellow)
                    .error(R.drawable.bg_circle_yellow)
                    .circleCrop()
                    .into(profileImageView);
        } else {
            // Check Firestore for uploaded profile photo (for email/password users)
            db.collection("images")
                    .whereEqualTo("userId", user.getUid())
                    .whereEqualTo("type", "profile")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            String base64Image = querySnapshot.getDocuments().get(0).getString("image");
                            if (base64Image != null && !base64Image.isEmpty()) {
                                // Decode base64 and load with Glide for proper circle crop
                                try {
                                    byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
                                    Glide.with(this)
                                            .load(imageBytes)
                                            .placeholder(R.drawable.bg_circle_yellow)
                                            .error(R.drawable.bg_circle_yellow)
                                            .circleCrop()
                                            .into(profileImageView);
                                } catch (Exception e) {
                                    profileImageView.setImageResource(R.drawable.bg_circle_yellow);
                                }
                            } else {
                                profileImageView.setImageResource(R.drawable.bg_circle_yellow);
                            }
                        } else {
                            profileImageView.setImageResource(R.drawable.bg_circle_yellow);
                        }
                    })
                    .addOnFailureListener(e -> {
                        profileImageView.setImageResource(R.drawable.bg_circle_yellow);
                    });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh time-based content when fragment becomes active
        setupTimeBasedBackground();
    }

    private void setupTimeBasedBackground() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        
        
        int backgroundImage;
        String greeting;
        String subtext;
        
        if (hour >= 5 && hour < 12) {
            // Pagi: 05:00 - 11:59
            backgroundImage = R.mipmap.pagi;
            greeting = "Let's start your day";
            subtext = "Begin with a mindful morning reflection.";
        } else if (hour >= 12 && hour < 15) {
            // Siang: 12:00 - 14:59
            backgroundImage = R.mipmap.siang;
            greeting = "Have a productive afternoon";
            subtext = "Take a moment to reflect on your day.";
        } else if (hour >= 15 && hour < 18) {
            // Sore: 15:00 - 17:59
            backgroundImage = R.mipmap.sore;
            greeting = "Enjoy your evening";
            subtext = "Wind down and capture your thoughts.";
        } else {
            // Malam: 18:00 - 04:59
            backgroundImage = R.mipmap.malam;
            greeting = "Have a peaceful night";
            subtext = "Reflect on today's journey before rest.";
        }
        
        // Set background image
        if (mainCardBackground != null) {
            mainCardBackground.setImageResource(backgroundImage);
        }
        
        // Update greeting and subtext based on time
        View view = getView();
        if (view != null) {
            TextView welcomeGreetingText = view.findViewById(R.id.welcome_greeting_text);
            if (welcomeGreetingText != null) {
                welcomeGreetingText.setText(greeting);
            }
            
            TextView subtextText = view.findViewById(R.id.subtext_text);
            if (subtextText != null) {
                subtextText.setText(subtext);
            }
        }
    }

    private void setupJournalsRecyclerView() {
        // Setup infinite scroll
        journalsRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                
                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null && !isLoading) {
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();
                    
                    if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount
                            && firstVisibleItemPosition >= 0
                            && totalItemCount >= JOURNAL_LIMIT) {
                        loadMoreJournals();
                    }
                }
            }
        });
    }

    private void loadJournals() {
        if (isLoading) return;
        
        isLoading = true;
        FirebaseUser currentUser = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (currentUser == null) {
            isLoading = false;
            return;
        }
        
        if (db == null) {
            isLoading = false;
            return;
        }
        
        if (journalAdapter == null) {
            isLoading = false;
            return;
        }
        
        // Get journals for this user (temporarily without date filter to test data loading)
        Query query = db.collection("journals")
                .whereEqualTo("userId", currentUser.getUid())
                .limit(JOURNAL_LIMIT);
        
        query.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        List<Journal> journals = new ArrayList<>();
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            Journal journal = doc.toObject(Journal.class);
                            if (journal != null) {
                                journal.setId(doc.getId());
                                journals.add(journal);
                            }
                        }
                        
                        // Filter journals by selected date and sort by date in descending order
                        List<Journal> filteredJournals = new ArrayList<>();
                        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        
                        for (Journal journal : journals) {
                            boolean shouldInclude = false;
                            
                            // Log journal details for debugging
                            
                            // Check if journal has date field and matches selected date
                            if (journal.getDate() != null) {
                                String journalDate = dateFormat.format(journal.getDate());
                                if (journalDate.equals(selectedDate)) {
                                    shouldInclude = true;
                                }
                            } else {
                                // If no date field, include all for now (temporarily)
                                shouldInclude = true;
                            }
                            
                            if (shouldInclude) {
                                filteredJournals.add(journal);
                            }
                        }
                        
                        
                        // Sort filtered journals by date in descending order
                        filteredJournals.sort((j1, j2) -> {
                            if (j1.getDate() != null && j2.getDate() != null) {
                                return j2.getDate().compareTo(j1.getDate());
                            }
                            return 0;
                        });
                        
                        journalAdapter.updateJournals(filteredJournals);
                        
                        // Show/hide empty state
                        if (filteredJournals.isEmpty()) {
                            journalsRecyclerView.setVisibility(View.GONE);
                            emptyStateText.setVisibility(View.VISIBLE);
                        } else {
                            journalsRecyclerView.setVisibility(View.VISIBLE);
                            emptyStateText.setVisibility(View.GONE);
                        }
                        
                        if (!queryDocumentSnapshots.isEmpty()) {
                            lastDocument = queryDocumentSnapshots.getDocuments()
                                    .get(queryDocumentSnapshots.size() - 1);
                        }
                    } else {
                    }
                    isLoading = false;
                    
                    // Stop refreshing
                    if (swipeRefreshLayout != null) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                })
                .addOnFailureListener(e -> {
                    isLoading = false;
                    
                    // Stop refreshing on error
                    if (swipeRefreshLayout != null) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                });
    }

    private void loadMoreJournals() {
        // Disable pagination for now to avoid complexity
        isLoading = false;
    }

    private void setupClock() {
        clockHandler = new Handler();
        updateClock();
        
        // Update clock every second
        clockHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                updateClock();
                clockHandler.postDelayed(this, 1000);
            }
        }, 1000);
    }
    
    private void updateClock() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR);
        int minute = calendar.get(Calendar.MINUTE);
        int amPm = calendar.get(Calendar.AM_PM);
        
        // Handle 12-hour format (0 should be 12)
        if (hour == 0) {
            hour = 12;
        }
        
        String hourStr = String.format("%02d", hour);
        String minuteStr = String.format("%02d", minute);
        String periodStr = (amPm == Calendar.AM) ? "AM" : "PM";
        
        if (clockHour != null) {
            clockHour.setText(hourStr);
        }
        if (clockMinute != null) {
            clockMinute.setText(minuteStr);
        }
        if (clockPeriod != null) {
            clockPeriod.setText(periodStr);
        }
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(() -> {
            // Refresh journals for current selected date
            loadJournals();
            
            // Refresh calendar
            setupDatePicker();
        });
        
        // Configure refresh colors
        swipeRefreshLayout.setColorSchemeColors(
                getResources().getColor(android.R.color.holo_blue_dark),
                getResources().getColor(android.R.color.holo_green_dark),
                getResources().getColor(android.R.color.holo_orange_dark),
                getResources().getColor(android.R.color.holo_red_dark)
        );
    }

    @Override
    public void onDestroyView() {
        // Stop clock updates
        if (clockHandler != null) {
            clockHandler.removeCallbacksAndMessages(null);
        }
        
        // Clear journals list to free memory
        if (journalAdapter != null) {
            journalAdapter.notifyDataSetChanged();
        }
        super.onDestroyView();
    }
    
    private void deleteJournal(Journal journal) {
        if (getActivity() != null) {
            // Show confirmation dialog
            new androidx.appcompat.app.AlertDialog.Builder(getActivity())
                    .setTitle("Delete Journal")
                    .setMessage("Are you sure you want to delete this journal?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        // Delete from Firestore
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("journals")
                                .document(journal.getId())
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    // Also delete associated images
                                    com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                            .collection("images")
                                            .whereEqualTo("journalId", journal.getId())
                                            .get()
                                            .addOnSuccessListener(queryDocumentSnapshots -> {
                                                for (com.google.firebase.firestore.QueryDocumentSnapshot document : queryDocumentSnapshots) {
                                                    document.getReference().delete();
                                                }
                                            });
                                    
                                    // Refresh journals list
                                    loadJournals();
                                    
                                    if (getActivity() != null) {
                                        android.widget.Toast.makeText(getActivity(), "Journal deleted", android.widget.Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (getActivity() != null) {
                                        android.widget.Toast.makeText(getActivity(), "Failed to delete journal", android.widget.Toast.LENGTH_SHORT).show();
                                    }
                                });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }
}