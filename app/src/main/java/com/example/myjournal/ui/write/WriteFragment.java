package com.example.myjournal.ui.write;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.example.myjournal.BuildConfig;
import com.example.myjournal.R;
import com.example.myjournal.ai.GeminiHelper;
import com.example.myjournal.firebase.FirestoreHelper;
import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.example.myjournal.model.Journal;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class WriteFragment extends Fragment {

    private static final int REQUEST_IMAGE_PICK = 1001;
    private static final int MAX_IMAGES = 3;
    
    private TextInputEditText titleInput;
    private TextInputEditText contentInput;
    private MaterialButton moodHappy, moodNeutral, moodSad, moodExcited, moodCalm, moodAnxious, moodGrateful;
    private MaterialButton saveButton;
    private MaterialButton addImageButton;
    private LinearLayout imagesContainer;
    
    private String selectedMood = "happy";
    private List<String> selectedImagesBase64 = new ArrayList<>();
    private FirebaseFirestore db;
    private MaterialButton analyzeMoodButton;
    private GeminiHelper geminiHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_write, container, false);

        titleInput = view.findViewById(R.id.title_input);
        contentInput = view.findViewById(R.id.content_input);
        moodHappy = view.findViewById(R.id.mood_happy);
        moodNeutral = view.findViewById(R.id.mood_neutral);
        moodSad = view.findViewById(R.id.mood_sad);
        moodExcited = view.findViewById(R.id.mood_excited);
        moodCalm = view.findViewById(R.id.mood_calm);
        moodAnxious = view.findViewById(R.id.mood_anxious);
        moodGrateful = view.findViewById(R.id.mood_grateful);
        saveButton = view.findViewById(R.id.save_button);
        addImageButton = view.findViewById(R.id.add_image_button);
        imagesContainer = view.findViewById(R.id.images_container);

        // Setup Firestore
        db = FirebaseFirestore.getInstance();

        // Setup AI button
        analyzeMoodButton = view.findViewById(R.id.analyze_mood_button);
        geminiHelper = new GeminiHelper(BuildConfig.GEMINI_API_KEY);
        analyzeMoodButton.setOnClickListener(v -> analyzeWithAI());
        
        setupMoodButtons();
        setupImageUpload();
        
        saveButton.setOnClickListener(v -> saveJournal());

        return view;
    }
    
    private void analyzeWithAI() {
        String content = contentInput.getText() != null ? contentInput.getText().toString().trim() : "";
        if (content.isEmpty()) {
            Toast.makeText(getContext(), "Tulis jurnal terlebih dahulu sebelum dianalisis.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (BuildConfig.GEMINI_API_KEY == null || BuildConfig.GEMINI_API_KEY.isEmpty()) {
            Toast.makeText(getContext(), "Gemini API key belum diset. Tambahkan GEMINI_API_KEY di local.properties.", Toast.LENGTH_LONG).show();
            return;
        }

        analyzeMoodButton.setEnabled(false);
        analyzeMoodButton.setText("Analyzing...");

        geminiHelper.analyzeMood(content, new GeminiHelper.GeminiCallback() {
            @Override
            public void onSuccess(String suggestedMood, String insight) {
                if (getActivity() == null || !isAdded()) return;
                analyzeMoodButton.setEnabled(true);
                analyzeMoodButton.setText("✨ Analyze Mood with AI");
                showAIResultDialog(suggestedMood, insight);
            }

            @Override
            public void onError(String errorMessage) {
                if (getActivity() == null || !isAdded()) return;
                analyzeMoodButton.setEnabled(true);
                analyzeMoodButton.setText("✨ Analyze Mood with AI");
                Toast.makeText(getContext(), "AI Error: " + errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showAIResultDialog(String suggestedMood, String insight) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_ai_mood_result, null);

        TextView moodEmoji = dialogView.findViewById(R.id.ai_mood_emoji);
        TextView moodName = dialogView.findViewById(R.id.ai_mood_name);
        TextView insightText = dialogView.findViewById(R.id.ai_insight_text);
        MaterialButton btnDismiss = dialogView.findViewById(R.id.btn_dismiss);
        MaterialButton btnApplyMood = dialogView.findViewById(R.id.btn_apply_mood);

        moodEmoji.setText(getMoodEmoji(suggestedMood));
        moodName.setText(suggestedMood.substring(0, 1).toUpperCase() + suggestedMood.substring(1));
        insightText.setText(insight);

        btnDismiss.setOnClickListener(v -> dialog.dismiss());
        btnApplyMood.setOnClickListener(v -> {
            selectedMood = suggestedMood;
            selectMoodButton(suggestedMood);
            dialog.dismiss();
            Toast.makeText(getContext(), "Mood updated to " + suggestedMood, Toast.LENGTH_SHORT).show();
        });

        dialog.setContentView(dialogView);
        dialog.show();
    }

    private String getMoodEmoji(String mood) {
        if (mood == null) return "😊";
        switch (mood.toLowerCase()) {
            case "happy":    return "😊";
            case "sad":      return "😢";
            case "excited":  return "🤗";
            case "calm":     return "😌";
            case "anxious":  return "😰";
            case "grateful": return "🙏";
            case "neutral":  return "😐";
            default:         return "😊";
        }
    }

    private void setupMoodButtons() {
        // Set default selection
        selectMoodButton("happy");
        
        View.OnClickListener moodListener = v -> {
            resetMoodButtons();
            MaterialButton clickedButton = (MaterialButton) v;
            clickedButton.setBackgroundTintList(getResources().getColorStateList(R.color.primary));
            clickedButton.setTextColor(getResources().getColor(android.R.color.white));
            
            if (v == moodHappy) selectedMood = "happy";
            else if (v == moodNeutral) selectedMood = "neutral";
            else if (v == moodSad) selectedMood = "sad";
            else if (v == moodExcited) selectedMood = "excited";
            else if (v == moodCalm) selectedMood = "calm";
            else if (v == moodAnxious) selectedMood = "anxious";
            else if (v == moodGrateful) selectedMood = "grateful";
        };
        
        moodHappy.setOnClickListener(moodListener);
        moodNeutral.setOnClickListener(moodListener);
        moodSad.setOnClickListener(moodListener);
        moodExcited.setOnClickListener(moodListener);
        moodCalm.setOnClickListener(moodListener);
        moodAnxious.setOnClickListener(moodListener);
        moodGrateful.setOnClickListener(moodListener);
    }
    
    private void selectMoodButton(String mood) {
        resetMoodButtons();
        
        MaterialButton selectedButton = null;
        switch (mood.toLowerCase()) {
            case "happy":
                selectedButton = moodHappy;
                break;
            case "neutral":
                selectedButton = moodNeutral;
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
        MaterialButton[] moodButtons = {moodHappy, moodNeutral, moodSad, moodExcited, moodCalm, moodAnxious, moodGrateful};
        for (MaterialButton button : moodButtons) {
            button.setBackgroundTintList(getResources().getColorStateList(android.R.color.transparent));
            button.setTextColor(getResources().getColor(R.color.text_primary));
        }
    }
    
    private void setupImageUpload() {
        addImageButton.setOnClickListener(v -> {
            if (selectedImagesBase64.size() >= MAX_IMAGES) {
                Toast.makeText(getContext(), "Maximum 3 images allowed", Toast.LENGTH_SHORT).show();
                return;
            }
            openImagePicker();
        });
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
    
    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_IMAGE_PICK);
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_PICK && resultCode == getActivity().RESULT_OK && data != null) {
            try {
                android.net.Uri imageUri = data.getData();
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getActivity().getContentResolver(), imageUri);
                
                // Convert to base64
                String base64Image = bitmapToBase64(bitmap);
                
                // Add to list
                selectedImagesBase64.add(base64Image);
                
                // Add image thumbnail to UI
                addImageThumbnail(bitmap, selectedImagesBase64.size() - 1);
                
                // Update add button visibility
                updateAddButtonVisibility();
                
            } catch (Exception e) {
                Toast.makeText(getContext(), "Failed to load image", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void addImageThumbnail(Bitmap bitmap, int position) {
        // Create image thumbnail view
        FrameLayout imageContainer = new FrameLayout(getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(200, 200);
        params.setMargins(0, 0, 12, 0);
        imageContainer.setLayoutParams(params);

        // Make the container rounded
        imageContainer.setClipToOutline(true);
        imageContainer.setBackground(getResources().getDrawable(R.drawable.image_upload_background));
        
        // ImageView
        ImageView imageView = new ImageView(getContext());
        imageView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setImageBitmap(bitmap);
        imageView.setClipToOutline(true);
        
        // Remove button
        MaterialButton removeButton = new MaterialButton(getContext());
        FrameLayout.LayoutParams removeParams = new FrameLayout.LayoutParams(
                24, 24);
        removeParams.setMargins(4, 4, 4, 4);
        removeButton.setLayoutParams(removeParams);
        removeButton.setText("×");
        removeButton.setTextSize(16f);
        removeButton.setTextColor(getResources().getColor(android.R.color.white));
        removeButton.setBackground(getResources().getDrawable(R.drawable.remove_image_background));
        removeButton.setGravity(android.view.Gravity.CENTER);
        removeButton.setOnClickListener(v -> removeImage(position, imageContainer));
        
        imageContainer.addView(imageView);
        imageContainer.addView(removeButton);
        
        // Add before the add button
        View addButtonContainer = getView().findViewById(R.id.add_image_container);
        int addButtonIndex = imagesContainer.indexOfChild(addButtonContainer);
        imagesContainer.addView(imageContainer, addButtonIndex);
    }
    
    private void removeImage(int position, View imageContainer) {
        selectedImagesBase64.remove(position);
        imagesContainer.removeView(imageContainer);
        
        // Rebuild thumbnails to update positions
        rebuildImageThumbnails();
        
        // Update add button visibility
        updateAddButtonVisibility();
    }
    
    private void rebuildImageThumbnails() {
        // Remove all image thumbnails (keep only the add button)
        int childCount = imagesContainer.getChildCount();
        for (int i = childCount - 1; i >= 0; i--) {
            View child = imagesContainer.getChildAt(i);
            if (child.getId() != R.id.add_image_container) {
                imagesContainer.removeViewAt(i);
            }
        }
        
        // Re-add thumbnails with updated positions
        for (int i = 0; i < selectedImagesBase64.size(); i++) {
            String base64Image = selectedImagesBase64.get(i);
            Bitmap bitmap = base64ToBitmap(base64Image);
            if (bitmap != null) {
                addImageThumbnail(bitmap, i);
            }
        }
    }
    
    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return "data:image/jpeg;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP);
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

    private void saveJournal() {
        String title = titleInput.getText() != null ? titleInput.getText().toString().trim() : "";
        String content = contentInput.getText() != null ? contentInput.getText().toString().trim() : "";

        if (TextUtils.isEmpty(title)) {
            Toast.makeText(getContext(), "Please enter a title", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(content)) {
            Toast.makeText(getContext(), "Please write something", Toast.LENGTH_SHORT).show();
            return;
        }

        String moodType = selectedMood;

        String userId = FirebaseAuthHelper.getInstance().getCurrentUserId();
        if (userId == null) {
            Toast.makeText(getContext(), "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        // Debug log untuk memastikan userId ter-set

        Journal journal = new Journal(
            null, // id (UUID will be generated automatically)
            userId,
            new Date(),
            title,
            content,
            moodType
        );

        FirestoreHelper.getInstance().saveJournal(journal, new FirestoreHelper.FirestoreCallback<String>() {
            @Override
            public void onSuccess(String journalId) {
                
                // Save images if any were selected
                if (!selectedImagesBase64.isEmpty()) {
                    saveImagesToFirestore(journalId, selectedImagesBase64, 0);
                } else {
                    Toast.makeText(getContext(), "Journal saved successfully!", Toast.LENGTH_SHORT).show();
                    clearForm();
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(getContext(), "Failed to save journal: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void saveImagesToFirestore(String journalId, List<String> base64Images, int currentIndex) {
        
        if (currentIndex >= base64Images.size()) {
            Toast.makeText(getContext(), "Journal saved successfully!", Toast.LENGTH_SHORT).show();
            clearForm();
            return;
        }
        
        String imageId = UUID.randomUUID().toString();
        String base64Image = base64Images.get(currentIndex);
        
        
        Map<String, Object> imageData = new HashMap<>();
        imageData.put("id", imageId);
        imageData.put("image", base64Image);
        imageData.put("journalId", journalId);
        
        db.collection("images")
                .document(imageId)
                .set(imageData)
                .addOnSuccessListener(aVoid -> {
                    // Save next image
                    saveImagesToFirestore(journalId, base64Images, currentIndex + 1);
                })
                .addOnFailureListener(e -> {
                    // Continue saving remaining images
                    saveImagesToFirestore(journalId, base64Images, currentIndex + 1);
                });
    }

    private void clearForm() {
        titleInput.setText("");
        contentInput.setText("");
        selectedMood = "happy";
        selectMoodButton("happy");
        
        // Clear all images
        selectedImagesBase64.clear();
        rebuildImageThumbnails();
        addImageButton.setVisibility(View.VISIBLE);
    }
}
