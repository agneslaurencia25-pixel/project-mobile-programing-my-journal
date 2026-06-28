package com.example.myjournal.ui.analytics;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.myjournal.R;
import com.example.myjournal.adapter.EmotionStatsAdapter;
import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.example.myjournal.ui.analytics.MoodCalendarView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class AnalyticsFragment extends Fragment {

    private static final String TAG = "AnalyticsFragment";
    
    private TextView journalCountText;
    private TextView streakCountText;
    private TextView periodSelectorText;
    private RecyclerView emotionGridRecycler;
    private EmotionStatsAdapter emotionStatsAdapter;
    
    // Top emotions views
    private LinearLayout topEmotion1, topEmotion2, topEmotion3;
    private TextView topEmotion1Emoji, topEmotion2Emoji, topEmotion3Emoji;
    private TextView topEmotion1Name, topEmotion1Count, topEmotion1Percentage;
    private TextView topEmotion2Name, topEmotion2Count, topEmotion2Percentage;
    private TextView topEmotion3Name, topEmotion3Count, topEmotion3Percentage;
    
    private Button createJournalButton;
    private FirebaseFirestore db;
    private SwipeRefreshLayout swipeRefreshLayout;

    // Mood Calendar
    private MoodCalendarView moodCalendarView;
    private TextView calendarMonthLabel;
    private MaterialButton calendarPrevMonth;
    private MaterialButton calendarNextMonth;
    private int calendarYear;
    private int calendarMonth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);
        
        // Initialize views
        journalCountText = view.findViewById(R.id.journal_count_text);
        streakCountText = view.findViewById(R.id.streak_count_text);
        periodSelectorText = view.findViewById(R.id.period_selector);
        emotionGridRecycler = view.findViewById(R.id.emotion_grid_recycler);
        createJournalButton = view.findViewById(R.id.create_journal_button);
        
        // Top emotions views
        topEmotion1 = view.findViewById(R.id.top_emotion_1);
        topEmotion2 = view.findViewById(R.id.top_emotion_2);
        topEmotion3 = view.findViewById(R.id.top_emotion_3);
        
        topEmotion1Emoji = view.findViewById(R.id.top_emotion_1_emoji);
        topEmotion1Name = view.findViewById(R.id.top_emotion_1_name);
        topEmotion1Count = view.findViewById(R.id.top_emotion_1_count);
        topEmotion1Percentage = view.findViewById(R.id.top_emotion_1_percentage);
        
        topEmotion2Emoji = view.findViewById(R.id.top_emotion_2_emoji);
        topEmotion2Name = view.findViewById(R.id.top_emotion_2_name);
        topEmotion2Count = view.findViewById(R.id.top_emotion_2_count);
        topEmotion2Percentage = view.findViewById(R.id.top_emotion_2_percentage);
        
        topEmotion3Emoji = view.findViewById(R.id.top_emotion_3_emoji);
        topEmotion3Name = view.findViewById(R.id.top_emotion_3_name);
        topEmotion3Count = view.findViewById(R.id.top_emotion_3_count);
        topEmotion3Percentage = view.findViewById(R.id.top_emotion_3_percentage);
        
        // Setup Firestore
        db = FirebaseFirestore.getInstance();
        
        // Setup emotion grid
        emotionStatsAdapter = new EmotionStatsAdapter(new ArrayList<>());
        emotionGridRecycler.setLayoutManager(new GridLayoutManager(getContext(), 3));
        emotionGridRecycler.setAdapter(emotionStatsAdapter);
        
        // Calendar views
        moodCalendarView = view.findViewById(R.id.mood_calendar_view);
        calendarMonthLabel = view.findViewById(R.id.calendar_month_label);
        calendarPrevMonth = view.findViewById(R.id.calendar_prev_month);
        calendarNextMonth = view.findViewById(R.id.calendar_next_month);

        Calendar now = Calendar.getInstance();
        calendarYear = now.get(Calendar.YEAR);
        calendarMonth = now.get(Calendar.MONTH);
        setupCalendarNavigation();

        // Load data
        loadEmotionAnalytics();
        setupCreateJournalButton();
        
        // Initialize and setup SwipeRefreshLayout
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
        setupSwipeRefresh();
        
        return view;
    }

    private void setupCalendarNavigation() {
        updateCalendarLabel();

        calendarPrevMonth.setOnClickListener(v -> {
            calendarMonth--;
            if (calendarMonth < 0) {
                calendarMonth = 11;
                calendarYear--;
            }
            updateCalendarLabel();
            loadMoodCalendarData();
        });

        calendarNextMonth.setOnClickListener(v -> {
            calendarMonth++;
            if (calendarMonth > 11) {
                calendarMonth = 0;
                calendarYear++;
            }
            updateCalendarLabel();
            loadMoodCalendarData();
        });

        loadMoodCalendarData();
    }

    private void updateCalendarLabel() {
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        calendarMonthLabel.setText(months[calendarMonth] + " " + calendarYear);
    }

    private void loadMoodCalendarData() {
        FirebaseUser currentUser = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (currentUser == null) return;

        Calendar startCal = Calendar.getInstance();
        startCal.set(calendarYear, calendarMonth, 1, 0, 0, 0);
        startCal.set(Calendar.MILLISECOND, 0);

        Calendar endCal = Calendar.getInstance();
        endCal.set(calendarYear, calendarMonth, startCal.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59);
        endCal.set(Calendar.MILLISECOND, 999);

        db.collection("journals")
                .whereEqualTo("userId", currentUser.getUid())
                .whereGreaterThanOrEqualTo("date", startCal.getTime())
                .whereLessThanOrEqualTo("date", endCal.getTime())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Map<String, String> moodPerDay = new HashMap<>();
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

                    // For each day, keep the most recent entry's mood
                    Map<String, List<DocumentSnapshot>> docsPerDay = new TreeMap<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Date date = doc.getDate("date");
                        if (date != null) {
                            String dateKey = sdf.format(date);
                            if (!docsPerDay.containsKey(dateKey)) {
                                docsPerDay.put(dateKey, new ArrayList<>());
                            }
                            docsPerDay.get(dateKey).add(doc);
                        }
                    }

                    for (Map.Entry<String, List<DocumentSnapshot>> entry : docsPerDay.entrySet()) {
                        List<DocumentSnapshot> dayDocs = entry.getValue();
                        // Sort by date desc, take most recent
                        dayDocs.sort((a, b) -> {
                            Date da = a.getDate("date");
                            Date db2 = b.getDate("date");
                            if (da != null && db2 != null) return db2.compareTo(da);
                            return 0;
                        });
                        String mood = dayDocs.get(0).getString("moodType");
                        if (mood != null) {
                            moodPerDay.put(entry.getKey(), mood);
                        }
                    }

                    if (moodCalendarView != null) {
                        moodCalendarView.setMonthData(calendarYear, calendarMonth, moodPerDay);
                    }
                });
    }

    private void loadEmotionAnalytics() {
        FirebaseUser currentUser = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (currentUser == null) {
            return;
        }
        
        
        // First, try without date filter to see if we get any documents
        Query query = db.collection("journals")
                .whereEqualTo("userId", currentUser.getUid());
        
        query.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    
                    // Log all document details for debugging
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    }
                    
                    // Count emotions
                    Map<String, Integer> emotionCounts = new HashMap<>();
                    List<Date> journalDates = new ArrayList<>();
                    
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String moodType = doc.getString("moodType");
                        Date date = doc.getDate("date");
                        
                        if (moodType != null) {
                            emotionCounts.put(moodType, emotionCounts.getOrDefault(moodType, 0) + 1);
                        }
                        if (date != null) {
                            journalDates.add(date);
                        }
                    }
                    
                    // Update UI
                    updateJournalCount(queryDocumentSnapshots.size());
                    updateStreak(journalDates);
                    updateEmotionDistribution(emotionCounts);
                    updateTopEmotions(emotionCounts);
                    
                    // Stop swipe refresh indicator
                    if (swipeRefreshLayout != null && swipeRefreshLayout.isRefreshing()) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                })
                .addOnFailureListener(e -> {
                    // Stop swipe refresh indicator on error
                    if (swipeRefreshLayout != null && swipeRefreshLayout.isRefreshing()) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                });
    }

    private void updateJournalCount(int count) {
        journalCountText.setText(String.valueOf(count));
    }

    private void updateStreak(List<Date> journalDates) {
        if (journalDates.isEmpty()) {
            streakCountText.setText("0");
            return;
        }
        
        // Remove duplicates (same day) and sort dates
        Map<String, Date> uniqueDates = new HashMap<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        
        for (Date date : journalDates) {
            String dateKey = dateFormat.format(date);
            uniqueDates.put(dateKey, date);
        }
        
        List<Date> sortedDates = new ArrayList<>(uniqueDates.values());
        Collections.sort(sortedDates, Collections.reverseOrder());
        
        // Calculate streak
        int streak = 0;
        Calendar current = Calendar.getInstance();
        current.set(Calendar.HOUR_OF_DAY, 0);
        current.set(Calendar.MINUTE, 0);
        current.set(Calendar.SECOND, 0);
        current.set(Calendar.MILLISECOND, 0);
        
        Calendar journalCal = Calendar.getInstance();
        
        for (Date date : sortedDates) {
            journalCal.setTime(date);
            journalCal.set(Calendar.HOUR_OF_DAY, 0);
            journalCal.set(Calendar.MINUTE, 0);
            journalCal.set(Calendar.SECOND, 0);
            journalCal.set(Calendar.MILLISECOND, 0);
            
            long diffMillis = current.getTimeInMillis() - journalCal.getTimeInMillis();
            long diffDays = diffMillis / (1000 * 60 * 60 * 24);
            
            if (diffDays == streak) {
                streak++;
            } else {
                break;
            }
        }
        
        streakCountText.setText(String.valueOf(streak));
    }

    private void updateEmotionDistribution(Map<String, Integer> emotionCounts) {
        
        // Convert to list and sort by count
        List<Map.Entry<String, Integer>> sortedEmotions = new ArrayList<>(emotionCounts.entrySet());
        Collections.sort(sortedEmotions, (e1, e2) -> e2.getValue().compareTo(e1.getValue()));
        
        // Debug log all emotions
        for (Map.Entry<String, Integer> entry : sortedEmotions) {
        }
        
        // Update adapter
        emotionStatsAdapter.updateEmotions(sortedEmotions);
        
        // Make sure RecyclerView is visible
        if (emotionGridRecycler != null) {
            emotionGridRecycler.setVisibility(View.VISIBLE);
        }
    }

    private void updateTopEmotions(Map<String, Integer> emotionCounts) {
        topEmotion1.setVisibility(View.VISIBLE);
        topEmotion2.setVisibility(View.VISIBLE);
        topEmotion3.setVisibility(View.VISIBLE);
        
        // Sort emotions by count
        List<Map.Entry<String, Integer>> sortedEmotions = new ArrayList<>(emotionCounts.entrySet());
        Collections.sort(sortedEmotions, (e1, e2) -> e2.getValue().compareTo(e1.getValue()));
        
        int total = emotionCounts.values().stream().mapToInt(Integer::intValue).sum();
        
        // Update top 3 emotions
        for (int i = 0; i < Math.min(3, sortedEmotions.size()); i++) {
            Map.Entry<String, Integer> entry = sortedEmotions.get(i);
            String emotion = entry.getKey();
            int count = entry.getValue();
            int percentage = total > 0 ? (count * 100) / total : 0;
            
            switch (i) {
                case 0:
                    updateTopEmotionView(topEmotion1Emoji, topEmotion1Name, topEmotion1Count, topEmotion1Percentage,
                            emotion, count, percentage);
                    break;
                case 1:
                    updateTopEmotionView(topEmotion2Emoji, topEmotion2Name, topEmotion2Count, topEmotion2Percentage,
                            emotion, count, percentage);
                    break;
                case 2:
                    updateTopEmotionView(topEmotion3Emoji, topEmotion3Name, topEmotion3Count, topEmotion3Percentage,
                            emotion, count, percentage);
                    break;
            }
        }
        
        // Hide empty slots
        if (sortedEmotions.size() < 3) {
            topEmotion3.setVisibility(View.GONE);
        }
        if (sortedEmotions.size() < 2) {
            topEmotion2.setVisibility(View.GONE);
        }
        if (sortedEmotions.size() < 1) {
            topEmotion1.setVisibility(View.GONE);
        }
    }

    private void updateTopEmotionView(TextView emojiView, TextView nameView, TextView countView, 
                                     TextView percentageView, String emotion, int count, int percentage) {
        emojiView.setText(getEmotionEmoji(emotion));
        nameView.setText(emotion.substring(0, 1).toUpperCase() + emotion.substring(1));
        countView.setText(count + " " + (count == 1 ? "entry" : "entries"));
        percentageView.setText(percentage + "%");
    }

    private String getEmotionEmoji(String emotion) {
        if (emotion == null) return "😊";
        
        switch (emotion.toLowerCase()) {
            case "happy":
                return "😊";
            case "sad":
                return "😢";
            case "angry":
                return "😠";
            case "excited":
                return "🤗";
            case "anxious":
                return "😰";
            case "calm":
                return "😌";
            case "grateful":
                return "🙏";
            case "tired":
                return "😴";
            case "love":
                return "😍";
            case "confused":
                return "😕";
            default:
                return "😊";
        }
    }

    private void setupCreateJournalButton() {
        createJournalButton.setOnClickListener(v -> {
            // Navigate to Write fragment
            // TODO: Implement navigation
        });
    }
    
    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(() -> {
            // Refresh analytics data
            loadEmotionAnalytics();
        });
        
        // Configure refresh colors
        swipeRefreshLayout.setColorSchemeColors(
                getResources().getColor(android.R.color.holo_blue_dark),
                getResources().getColor(android.R.color.holo_green_dark),
                getResources().getColor(android.R.color.holo_orange_dark),
                getResources().getColor(android.R.color.holo_red_dark)
        );
    }
}
