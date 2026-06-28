package com.example.myjournal.ui.search;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.myjournal.R;
import com.example.myjournal.adapter.JournalAdapter;
import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.example.myjournal.model.Journal;
import com.example.myjournal.ui.journal.JournalDetailFragment;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

public class SearchFragment extends Fragment {

    private EditText searchEditText;
    private RecyclerView searchResultsRecyclerView;
    private ProgressBar progressBar;
    private JournalAdapter journalAdapter;
    private FirebaseFirestore db;
    private List<Journal> searchResults;
    
    // Debounce search
    private Handler searchHandler;
    private Runnable searchRunnable;
    private static final int SEARCH_DELAY_MS = 500; // 500ms delay
    
    // Empty state
    private LinearLayout emptyStateLayout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_search, container, false);

        // Initialize views
        searchEditText = view.findViewById(R.id.search_edit_text);
        searchResultsRecyclerView = view.findViewById(R.id.search_results_recycler);
        progressBar = view.findViewById(R.id.progress_bar);
        emptyStateLayout = view.findViewById(R.id.empty_state_layout);

        // Initialize Firestore with error handling
        try {
            db = FirebaseFirestore.getInstance();
        } catch (Exception e) {
            return view;
        }

        // Setup RecyclerView with error handling
        try {
            searchResults = new ArrayList<>();
            journalAdapter = new JournalAdapter(searchResults);
            searchResultsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            searchResultsRecyclerView.setAdapter(journalAdapter);
            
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
                                .addToBackStack("search_to_detail")
                                .commit();
                    }
                }
                
                @Override
                public void onJournalDelete(Journal journal) {
                    // Delete journal from Firestore
                    deleteJournal(journal);
                }
            });
        } catch (Exception e) {
            return view;
        }

        // Initialize search handler
        searchHandler = new Handler(Looper.getMainLooper());
        
        // Setup search functionality
        setupSearchListener();

        return view;
    }

    private void setupSearchListener() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                
                // Cancel previous search if exists
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                
                // Create new search runnable with delay
                searchRunnable = new Runnable() {
                    @Override
                    public void run() {
                        if (query.length() >= 2) {
                            searchJournals(query);
                        } else if (query.length() == 0) {
                            clearResults();
                        }
                    }
                };
                
                // Execute search after delay
                searchHandler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void searchJournals(String query) {
        // Check if user is authenticated first
        FirebaseUser currentUser = FirebaseAuthHelper.getInstance().getCurrentUser();
        if (currentUser == null) {
            return;
        }

        // Check if Firestore is initialized
        if (db == null) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        

        // Clear previous results to save memory
        if (searchResults != null) {
            searchResults.clear();
        }

        // Get all journals for this user without complex query to avoid index issues
        Query searchQuery = db.collection("journals")
                .whereEqualTo("userId", currentUser.getUid())
                .limit(50); // Increased limit for better search results

        searchQuery.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    try {
                        searchResults.clear();
                        
                        
                        for (com.google.firebase.firestore.DocumentSnapshot doc : queryDocumentSnapshots) {
                            Journal journal = doc.toObject(Journal.class);
                            if (journal != null) {
                                if (journalMatchesQuery(journal, query)) {
                                    searchResults.add(journal);
                                }
                            }
                        }


                        // Sort by relevance (title matches first, then content)
                        searchResults.sort((j1, j2) -> {
                            boolean j1TitleMatch = j1.getTitle() != null && 
                                    j1.getTitle().toLowerCase().contains(query.toLowerCase());
                            boolean j2TitleMatch = j2.getTitle() != null && 
                                    j2.getTitle().toLowerCase().contains(query.toLowerCase());
                            
                            if (j1TitleMatch && !j2TitleMatch) return -1;
                            if (!j1TitleMatch && j2TitleMatch) return 1;
                            return 0;
                        });

                        if (journalAdapter != null) {
                            journalAdapter.notifyDataSetChanged();
                        } else {
                        }
                        
                        // Show/hide empty state based on results
                        if (searchResults.isEmpty()) {
                            searchResultsRecyclerView.setVisibility(View.GONE);
                            emptyStateLayout.setVisibility(View.VISIBLE);
                        } else {
                            searchResultsRecyclerView.setVisibility(View.VISIBLE);
                            emptyStateLayout.setVisibility(View.GONE);
                        }
                        
                        progressBar.setVisibility(View.GONE);
                    } catch (Exception e) {
                        progressBar.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                });
    }

    private boolean journalMatchesQuery(Journal journal, String query) {
        String lowerQuery = query.toLowerCase();
        
        
        // Check title
        if (journal.getTitle() != null) {
            String titleLower = journal.getTitle().toLowerCase();
            boolean titleMatch = titleLower.contains(lowerQuery);
            if (titleMatch) {
                return true;
            }
        }
        
        // Check content
        if (journal.getContent() != null) {
            String contentLower = journal.getContent().toLowerCase();
            boolean contentMatch = contentLower.contains(lowerQuery);
            if (contentMatch) {
                return true;
            }
        }
        
        // Check mood type
        if (journal.getMoodType() != null) {
            String moodLower = journal.getMoodType().toLowerCase();
            boolean moodMatch = moodLower.contains(lowerQuery);
            if (moodMatch) {
                return true;
            }
        }
        
        return false;
    }

    private void clearResults() {
        searchResults.clear();
        journalAdapter.notifyDataSetChanged();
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
                                    
                                    // Remove from search results
                                    searchResults.remove(journal);
                                    journalAdapter.notifyDataSetChanged();
                                    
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

    @Override
    public void onDestroyView() {
        // Clear search results to free memory
        if (searchResults != null) {
            searchResults.clear();
        }
        if (journalAdapter != null) {
            journalAdapter.notifyDataSetChanged();
        }
        
        // Cancel pending search
        if (searchHandler != null && searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        
        super.onDestroyView();
    }
}
