package com.example.myjournal.ui.journal;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.myjournal.R;
import com.example.myjournal.model.Journal;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

public class JournalEditFragment extends Fragment {
    
    private static final String TAG = "JournalEditFragment";
    private static final String ARG_JOURNAL = "journal";
    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int MAX_IMAGES = 3;
    
    private Journal journal;
    private TextInputEditText titleInput;
    private TextInputEditText contentInput;
    private MaterialButton backButton;
    private MaterialButton saveButton;
    private MaterialButton moodHappy, moodSad, moodExcited, moodCalm, moodAnxious, moodGrateful;
    private LinearLayout imagesContainer;
    private MaterialButton addImageButton;
    
    private String selectedMood = "happy";
    private FirebaseFirestore db;
    private List<String> selectedImagesBase64 = new ArrayList<>();
    
    public JournalEditFragment() {
        // Required empty public constructor
    }
    
    public static JournalEditFragment newInstance(Journal journal) {
        JournalEditFragment fragment = new JournalEditFragment();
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
        } else {
        }
        
        db = FirebaseFirestore.getInstance();
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_journal_edit, container, false);
        
        initViews(view);
        setupClickListeners();
        loadJournalData();
        
        return view;
    }
    
    private void initViews(View view) {
        titleInput = view.findViewById(R.id.title_input);
        contentInput = view.findViewById(R.id.content_input);
        backButton = view.findViewById(R.id.back_button);
        saveButton = view.findViewById(R.id.save_button);
        
        moodHappy = view.findViewById(R.id.mood_happy);
        moodSad = view.findViewById(R.id.mood_sad);
        moodExcited = view.findViewById(R.id.mood_excited);
        moodCalm = view.findViewById(R.id.mood_calm);
        moodAnxious = view.findViewById(R.id.mood_anxious);
        moodGrateful = view.findViewById(R.id.mood_grateful);
        
        imagesContainer = view.findViewById(R.id.images_container);
        addImageButton = view.findViewById(R.id.add_image_button);
    }
    
    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> {
            if (getFragmentManager() != null) {
                getFragmentManager().popBackStack();
            }
        });
        
        // Save button
        saveButton.setOnClickListener(v -> saveJournal());
        
        // Image upload button
        addImageButton.setOnClickListener(v -> {
            if (selectedImagesBase64.size() >= MAX_IMAGES) {
                Toast.makeText(getContext(), "Maximum 3 images allowed", Toast.LENGTH_SHORT).show();
                return;
            }
            openImagePicker();
        });
        
        // Mood buttons
        View.OnClickListener moodListener = v -> {
            resetMoodButtons();
            MaterialButton clickedButton = (MaterialButton) v;
            clickedButton.setBackgroundTintList(getResources().getColorStateList(R.color.primary));
            clickedButton.setTextColor(getResources().getColor(android.R.color.white));
            
            if (v == moodHappy) selectedMood = "happy";
            else if (v == moodSad) selectedMood = "sad";
            else if (v == moodExcited) selectedMood = "excited";
            else if (v == moodCalm) selectedMood = "calm";
            else if (v == moodAnxious) selectedMood = "anxious";
            else if (v == moodGrateful) selectedMood = "grateful";
        };
        
        moodHappy.setOnClickListener(moodListener);
        moodSad.setOnClickListener(moodListener);
        moodExcited.setOnClickListener(moodListener);
        moodCalm.setOnClickListener(moodListener);
        moodAnxious.setOnClickListener(moodListener);
        moodGrateful.setOnClickListener(moodListener);
    }
    
    private void loadJournalData() {
        if (journal == null) {
            return;
        }
        
        // Set title
        if (journal.getTitle() != null) {
            titleInput.setText(journal.getTitle());
        }
        
        // Set content
        if (journal.getContent() != null) {
            contentInput.setText(journal.getContent());
        }
        
        // Set mood
        if (journal.getMoodType() != null) {
            selectedMood = journal.getMoodType();
            selectMoodButton(selectedMood);
        }
        
        // Load existing images if any
        loadExistingImages();
        
    }
    
    private void loadExistingImages() {
        if (journal == null) {
            return;
        }
        
        if (journal.getId() == null) {
            return;
        }
        
        if (imagesContainer == null) {
            return;
        }
        
        String journalId = journal.getId();
        
        db.collection("images")
                .whereEqualTo("journalId", journalId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        for (com.google.firebase.firestore.DocumentSnapshot document : queryDocumentSnapshots) {
                            String base64Image = (String) document.getData().get("image");
                            if (base64Image != null && !base64Image.isEmpty()) {
                                Bitmap bitmap = base64ToBitmap(base64Image);
                                if (bitmap != null) {
                                    selectedImagesBase64.add(base64Image);
                                    addImageThumbnail(bitmap, selectedImagesBase64.size() - 1);
                                } else {
                                }
                            } else {
                            }
                        }
                        updateAddButtonVisibility();
                    } else {
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Failed to load images: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    
    private Bitmap base64ToBitmap(String base64) {
        try {
            // Remove data URI prefix if present (e.g., "data:image/jpeg;base64,")
            if (base64.contains(",")) {
                base64 = base64.substring(base64.indexOf(",") + 1);
            }
            
            byte[] decodedString = Base64.decode(base64, Base64.DEFAULT);
            
            android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
            options.inSampleSize = 1;
            
            Bitmap bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length, options);
            
            if (bitmap == null) {
                return null;
            }
            
            return bitmap;
        } catch (OutOfMemoryError e) {
            // Try with lower sample size
            try {
                String cleanBase64 = base64;
                if (cleanBase64.contains(",")) {
                    cleanBase64 = cleanBase64.substring(cleanBase64.indexOf(",") + 1);
                }
                byte[] decodedString = Base64.decode(cleanBase64, Base64.DEFAULT);
                android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
                options.inSampleSize = 2;
                Bitmap bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length, options);
                if (bitmap != null) {
                }
                return bitmap;
            } catch (Exception e2) {
                return null;
            }
        } catch (Exception e) {
            return null;
        }
    }
    
    private void selectMoodButton(String mood) {
        resetMoodButtons();
        
        MaterialButton selectedButton = null;
        switch (mood.toLowerCase()) {
            case "happy":
                selectedButton = moodHappy;
                break;
            case "sad":
                selectedButton = moodSad;
                break;
            case "excited":
                selectedButton = moodExcited;
                break;
            case "calm":
                selectedButton = moodCalm;
                break;
            case "anxious":
                selectedButton = moodAnxious;
                break;
            case "grateful":
                selectedButton = moodGrateful;
                break;
        }
        
        if (selectedButton != null) {
            selectedButton.setBackgroundTintList(getResources().getColorStateList(R.color.primary));
            selectedButton.setTextColor(getResources().getColor(android.R.color.white));
        }
    }
    
    private void resetMoodButtons() {
        MaterialButton[] moodButtons = {moodHappy, moodSad, moodExcited, moodCalm, moodAnxious, moodGrateful};
        for (MaterialButton button : moodButtons) {
            button.setBackgroundTintList(getResources().getColorStateList(android.R.color.transparent));
            button.setTextColor(getResources().getColor(R.color.text_primary));
        }
    }
    
    private void saveJournal() {
        String title = titleInput.getText() != null ? titleInput.getText().toString().trim() : "";
        String content = contentInput.getText() != null ? contentInput.getText().toString().trim() : "";
        
        if (title.isEmpty()) {
            titleInput.setError("Title is required");
            return;
        }
        
        if (content.isEmpty()) {
            contentInput.setError("Content is required");
            return;
        }
        
        // Update journal object
        journal.setTitle(title);
        journal.setContent(content);
        journal.setMoodType(selectedMood);
        
        // First save the journal data
        saveToFirestore(journal);
        
        // Then handle images
        saveImagesToFirestore(journal.getId());
    }
    
    private void saveToFirestore(Journal journal) {
        db.collection("journals")
                .document(journal.getId())
                .set(journal)
                .addOnSuccessListener(aVoid -> {
                    // Don't pop back yet, wait for images to save
                })
                .addOnFailureListener(e -> {
                    if (getFragmentManager() != null) {
                        getFragmentManager().popBackStack();
                    }
                });
    }
    
    private void saveImagesToFirestore(String journalId) {
        // First, delete existing images for this journal
        db.collection("images")
                .whereEqualTo("journalId", journalId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        for (com.google.firebase.firestore.DocumentSnapshot document : queryDocumentSnapshots) {
                            document.getReference().delete();
                        }
                    }
                    
                    // Then save new images
                    for (String base64Image : selectedImagesBase64) {
                        java.util.Map<String, Object> imageData = new java.util.HashMap<>();
                        imageData.put("journalId", journalId);
                        imageData.put("image", base64Image);
                        
                        db.collection("images")
                                .add(imageData)
                                .addOnSuccessListener(documentReference -> {
                                })
                                .addOnFailureListener(e -> {
                                });
                    }
                    
                    // Finally, pop back after images are saved
                    if (getFragmentManager() != null) {
                        getFragmentManager().popBackStack();
                    }
                })
                .addOnFailureListener(e -> {
                    if (getFragmentManager() != null) {
                        getFragmentManager().popBackStack();
                    }
                });
    }
    
    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, "Select Picture"), PICK_IMAGE_REQUEST);
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                // Multiple images selected
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    if (selectedImagesBase64.size() >= MAX_IMAGES) break;
                    Uri imageUri = data.getClipData().getItemAt(i).getUri();
                    try {
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(getActivity().getContentResolver(), imageUri);
                        String base64 = bitmapToBase64(bitmap);
                        selectedImagesBase64.add(base64);
                        addImageThumbnail(bitmap, selectedImagesBase64.size() - 1);
                    } catch (Exception e) {
                    }
                }
            } else if (data.getData() != null) {
                // Single image selected
                if (selectedImagesBase64.size() < MAX_IMAGES) {
                    Uri imageUri = data.getData();
                    try {
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(getActivity().getContentResolver(), imageUri);
                        String base64 = bitmapToBase64(bitmap);
                        selectedImagesBase64.add(base64);
                        addImageThumbnail(bitmap, selectedImagesBase64.size() - 1);
                    } catch (Exception e) {
                    }
                }
            }
            updateAddButtonVisibility();
        }
    }
    
    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }
    
    private void addImageThumbnail(Bitmap bitmap) {
        addImageThumbnail(bitmap, selectedImagesBase64.size() - 1);
    }
    
    private void addImageThumbnail(Bitmap bitmap, int index) {
        
        FrameLayout imageContainer = new FrameLayout(getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(200, 200);
        params.setMargins(0, 0, 12, 0);
        imageContainer.setLayoutParams(params);
        
        // Make the container rounded
        imageContainer.setClipToOutline(true);
        imageContainer.setBackground(getResources().getDrawable(R.drawable.image_upload_background));
        
        ImageView imageView = new ImageView(getContext());
        imageView.setLayoutParams(new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setImageBitmap(bitmap);
        imageView.setClipToOutline(true);
        
        // Add remove button
        MaterialButton removeButton = new MaterialButton(getContext());
        removeButton.setLayoutParams(new FrameLayout.LayoutParams(40, 40));
        removeButton.setText("×");
        removeButton.setTextSize(24);
        removeButton.setBackgroundTintList(getResources().getColorStateList(R.color.error));
        removeButton.setTextColor(getResources().getColor(android.R.color.white));
        removeButton.setCornerRadius(20);
        
        final int removeIndex = index;
        removeButton.setOnClickListener(v -> {
            selectedImagesBase64.remove(removeIndex);
            imagesContainer.removeView(imageContainer);
            updateAddButtonVisibility();
        });
        
        imageContainer.addView(imageView);
        imageContainer.addView(removeButton);
        
        // Insert before the add button (which should be the last child)
        int insertPosition = imagesContainer.getChildCount() - 1;
        if (insertPosition < 0) insertPosition = 0;
        imagesContainer.addView(imageContainer, insertPosition);
        
    }
    
    private void updateAddButtonVisibility() {
        View addButtonContainer = imagesContainer.findViewById(R.id.add_image_container);
        if (addButtonContainer != null) {
            if (selectedImagesBase64.size() >= MAX_IMAGES) {
                addButtonContainer.setVisibility(View.GONE);
            } else {
                addButtonContainer.setVisibility(View.VISIBLE);
            }
        }
    }
}
