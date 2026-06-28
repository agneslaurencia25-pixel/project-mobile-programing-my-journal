package com.example.myjournal.ui.journal;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.example.myjournal.R;
import com.example.myjournal.model.Journal;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class JournalDetailFragment extends Fragment {
    
    private static final String TAG = "JournalDetailFragment";
    private static final String ARG_JOURNAL = "journal";
    
    private Journal journal;
    private TextView titleTextView;
    private TextView contentTextView;
    private TextView dateTextView;
    private TextView moodTextView;
    private LinearLayout imagesContainer;
    private View imagesScrollView;
    private MaterialButton backButton;
    private MaterialButton editButton;
    private FloatingActionButton fabEdit;
    private MaterialButton shareButton;
    private FirebaseFirestore db;
    
    public JournalDetailFragment() {
        // Required empty public constructor
    }
    
    public static JournalDetailFragment newInstance(Journal journal) {
        JournalDetailFragment fragment = new JournalDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_JOURNAL, journal);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            journal = (Journal) getArguments().getSerializable(ARG_JOURNAL);
        }
        db = FirebaseFirestore.getInstance();
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_journal_detail, container, false);
        
        initViews(view);
        setupClickListeners();
        displayJournalData();
        
        return view;
    }
    
    private void initViews(View view) {
        titleTextView = view.findViewById(R.id.journal_title);
        contentTextView = view.findViewById(R.id.journal_content);
        dateTextView = view.findViewById(R.id.journal_date);
        moodTextView = view.findViewById(R.id.journal_mood);
        imagesScrollView = view.findViewById(R.id.images_scroll_view);
        imagesContainer = view.findViewById(R.id.images_container);
        backButton = view.findViewById(R.id.back_button);
        editButton = view.findViewById(R.id.edit_button);
        fabEdit = view.findViewById(R.id.fab_edit);
        shareButton = view.findViewById(R.id.share_button);
    }
    
    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> {
            // Show ViewPager2 and hide NavHost when going back
            if (getActivity() != null) {
                ViewPager2 viewPager = getActivity().findViewById(R.id.view_pager);
                if (viewPager != null) {
                    viewPager.setVisibility(View.VISIBLE);
                }
                
                androidx.fragment.app.FragmentContainerView navHost = getActivity().findViewById(R.id.nav_host_fragment);
                if (navHost != null) {
                    navHost.setVisibility(View.GONE);
                }
                
                if (getFragmentManager() != null) {
                    getFragmentManager().popBackStack();
                }
            }
        });
        
        // Edit buttons
        View.OnClickListener editListener = v -> {
            // Navigate to edit journal screen
            if (getActivity() != null) {
                JournalEditFragment editFragment = JournalEditFragment.newInstance(journal);
                getActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.nav_host_fragment, editFragment)
                        .addToBackStack("journal_detail")
                        .commit();
            }
        };
        
        editButton.setOnClickListener(editListener);
        fabEdit.setOnClickListener(editListener);
        
        // Share button
        shareButton.setOnClickListener(v -> {
            shareJournal();
        });
    }
    
    private void displayJournalData() {
        if (journal == null) {
            return;
        }
        
        // Set title
        if (journal.getTitle() != null && !journal.getTitle().isEmpty()) {
            titleTextView.setText(journal.getTitle());
        } else {
            titleTextView.setText("Untitled Journal");
        }
        
        // Set content
        if (journal.getContent() != null && !journal.getContent().isEmpty()) {
            contentTextView.setText(journal.getContent());
        } else {
            contentTextView.setText("No content available");
        }
        
        // Set date
        if (journal.getDate() != null) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
            
            String dateStr = dateFormat.format(journal.getDate());
            String timeStr = timeFormat.format(journal.getDate());
            dateTextView.setText(dateStr + " at " + timeStr);
        } else {
            dateTextView.setText("No date");
        }
        
        // Set mood
        if (journal.getMoodType() != null && !journal.getMoodType().isEmpty()) {
            String moodText = getMoodDisplay(journal.getMoodType());
            moodTextView.setText(moodText);
        } else {
            moodTextView.setVisibility(View.GONE);
        }
        
        // Fetch and display images
        fetchJournalImages();
        
    }
    
    private void fetchJournalImages() {
        if (journal == null || journal.getId() == null) {
            return;
        }
        
        String journalId = journal.getId();
        
        db.collection("images")
                .whereEqualTo("journalId", journalId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    
                    if (!queryDocumentSnapshots.isEmpty()) {
                        imagesScrollView.setVisibility(View.VISIBLE);
                        imagesContainer.removeAllViews();
                        
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            Map<String, Object> imageData = document.getData();
                            String base64Image = (String) imageData.get("image");
                            
                            if (base64Image != null && !base64Image.isEmpty()) {
                                Bitmap bitmap = base64ToBitmap(base64Image);
                                if (bitmap != null) {
                                    addImageToContainer(bitmap);
                                }
                            }
                        }
                    } else {
                        imagesScrollView.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    imagesScrollView.setVisibility(View.GONE);
                });
    }
    
    private Bitmap base64ToBitmap(String base64Image) {
        try {
            String base64Data = base64Image.substring(base64Image.indexOf(",") + 1);
            byte[] decodedString = Base64.decode(base64Data, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
        } catch (Exception e) {
            return null;
        }
    }
    
    private void addImageToContainer(Bitmap bitmap) {
        FrameLayout imageContainer = new FrameLayout(getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                300, 300);
        params.setMargins(0, 0, 12, 0);
        imageContainer.setLayoutParams(params);
        
        ImageView imageView = new ImageView(getContext());
        imageView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setImageBitmap(bitmap);
        imageView.setClipToOutline(true);
        
        imageContainer.addView(imageView);
        imagesContainer.addView(imageContainer);
    }
    
    private String getMoodDisplay(String moodType) {
        switch (moodType.toLowerCase()) {
            case "happy":
                return "😊 Happy";
            case "sad":
                return "😢 Sad";
            case "angry":
                return "😠 Angry";
            case "excited":
                return "🤗 Excited";
            case "anxious":
                return "😰 Anxious";
            case "calm":
                return "😌 Calm";
            case "grateful":
                return "🙏 Grateful";
            case "love":
                return "💝 Love";
            default:
                return "😊 " + moodType;
        }
    }
    
    private void shareJournal() {
        if (journal == null) return;
        
        String shareText = "📔 " + journal.getTitle() + "\n\n" +
                journal.getContent() + "\n\n" +
                "— My Journal App";
        
        android.content.Intent shareIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(android.content.Intent.EXTRA_TEXT, shareText);
        shareIntent.putExtra(android.content.Intent.EXTRA_SUBJECT, journal.getTitle());
        
        startActivity(android.content.Intent.createChooser(shareIntent, "Share Journal"));
        
    }
}
