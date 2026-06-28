package com.example.myjournal.ui.profile;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.myjournal.R;
import com.example.myjournal.firebase.FirebaseAuthHelper;
import com.example.myjournal.reminder.ReminderManager;
import com.example.myjournal.reminder.ReminderReceiver;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private FirebaseAuthHelper authHelper;
    private ImageView profilePhoto;
    private TextView profileInitial;
    private FirebaseUser currentUser;
    private Uri selectedImageUri;

    // Reminder views
    private SwitchMaterial reminderSwitch;
    private LinearLayout reminderTimeRow;
    private TextView reminderTimeText;
    private MaterialButton changeTimeButton;
    
    // Notification permission launcher (Android 13+)
    private final ActivityResultLauncher<String> notifPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) {
                    ReminderReceiver.createNotificationChannel(requireContext());
                    ReminderReceiver.showNotification(requireContext());
                } else {
                    Toast.makeText(getContext(), "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show();
                }
            }
    );

    // Image picker launcher
    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        // Show preview
                        Glide.with(this)
                                .load(selectedImageUri)
                                .circleCrop()
                                .into(profilePhoto);
                        profilePhoto.setVisibility(View.VISIBLE);
                        profileInitial.setVisibility(View.GONE);
                        
                        // Upload to Firebase
                        uploadProfilePhoto(selectedImageUri);
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        
        authHelper = FirebaseAuthHelper.getInstance();
        
        // Get current user data
        FirebaseUser currentUser = authHelper.getCurrentUser();
        
        TextView nameText = view.findViewById(R.id.name_text);
        TextView emailText = view.findViewById(R.id.email_text);
        TextView userIdText = view.findViewById(R.id.user_id_text);
        profileInitial = view.findViewById(R.id.profile_initial);
        profilePhoto = view.findViewById(R.id.profile_photo);
        MaterialButton logoutButton = view.findViewById(R.id.logout_button);
        SwitchMaterial darkModeSwitch = view.findViewById(R.id.dark_mode_switch);
        
        // Setup dark mode switch
        setupDarkModeSwitch(darkModeSwitch);

        // Setup reminder
        reminderSwitch = view.findViewById(R.id.reminder_switch);
        reminderTimeRow = view.findViewById(R.id.reminder_time_row);
        reminderTimeText = view.findViewById(R.id.reminder_time_text);
        changeTimeButton = view.findViewById(R.id.change_time_button);
        setupReminderSection();
        
        // Setup profile photo click listener for upload
        View profilePhotoContainer = view.findViewById(R.id.profile_photo_container);
        profilePhotoContainer.setOnClickListener(v -> showImagePicker());
        
        if (currentUser != null) {
            this.currentUser = currentUser;
            
            // Display user email
            String email = currentUser.getEmail();
            if (email != null && !email.isEmpty()) {
                emailText.setText(email);
                
                // Extract name from email (before @)
                String name = email.substring(0, email.indexOf("@"));
                name = name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
                nameText.setText(name);
                
                // Set profile initial
                String initial = name.substring(0, 1).toUpperCase();
                profileInitial.setText(initial);
                
                // Load profile photo from Firebase Auth or Firestore
                loadProfilePhoto(currentUser);
            } else {
                emailText.setText("No email");
                nameText.setText("User");
                profileInitial.setText("U");
                profileInitial.setVisibility(View.VISIBLE);
                profilePhoto.setVisibility(View.GONE);
            }
            
            // Display user ID
            if (currentUser.getUid() != null) {
                userIdText.setText("ID: " + currentUser.getUid().substring(0, 8) + "...");
            } else {
                userIdText.setText("No user ID");
            }
            
            // Setup logout button
            logoutButton.setOnClickListener(v -> {
                authHelper.signOut();
                if (getActivity() != null) {
                    getActivity().finish();
                    startActivity(getActivity().getIntent());
                }
            });
            
        } else {
            nameText.setText("Not Logged In");
            emailText.setText("Please login to view profile");
            userIdText.setText("");
            profileInitial.setVisibility(View.GONE);
            profilePhoto.setVisibility(View.GONE);
            logoutButton.setVisibility(View.GONE);
        }
        
        return view;
    }
    
    private void setupReminderSection() {
        boolean enabled = ReminderManager.isReminderEnabled(requireContext());
        int hour = ReminderManager.getReminderHour(requireContext());
        int minute = ReminderManager.getReminderMinute(requireContext());

        reminderSwitch.setChecked(enabled);
        reminderTimeRow.setVisibility(enabled ? View.VISIBLE : View.GONE);
        reminderTimeText.setText(String.format("%02d:%02d", hour, minute));

        reminderSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                showTimePicker();
            } else {
                ReminderManager.cancelReminder(requireContext());
                reminderTimeRow.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Reminder dimatikan", Toast.LENGTH_SHORT).show();
            }
        });

        changeTimeButton.setOnClickListener(v -> showTimePicker());
    }

    private void showTimePicker() {

        int hour = ReminderManager.getReminderHour(requireContext());
        int minute = ReminderManager.getReminderMinute(requireContext());

        TimePickerDialog timePicker = new TimePickerDialog(
                requireContext(),
                (view, selectedHour, selectedMinute) -> {
                    ReminderManager.scheduleReminder(requireContext(), selectedHour, selectedMinute);
                    reminderTimeText.setText(String.format("%02d:%02d", selectedHour, selectedMinute));
                    reminderTimeRow.setVisibility(View.VISIBLE);
                    reminderSwitch.setChecked(true);
                    // Tampilkan notifikasi langsung sebagai konfirmasi
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                                    != PackageManager.PERMISSION_GRANTED) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                    } else {
                        ReminderReceiver.createNotificationChannel(requireContext());
                        ReminderReceiver.showNotification(requireContext());
                    }
                    Toast.makeText(getContext(),
                            "Reminder diset pukul " + String.format("%02d:%02d", selectedHour, selectedMinute),
                            Toast.LENGTH_SHORT).show();
                },
                hour, minute, true
        );
        timePicker.show();
    }

    private void setupDarkModeSwitch(SwitchMaterial darkModeSwitch) {
        // Get current night mode setting
        int currentNightMode = AppCompatDelegate.getDefaultNightMode();
        boolean isDarkMode = currentNightMode == AppCompatDelegate.MODE_NIGHT_YES;
        
        // Set switch state
        darkModeSwitch.setChecked(isDarkMode);
        
        // Set listener
        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Save preference
            SharedPreferences prefs = requireContext().getSharedPreferences("theme_prefs", Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("dark_mode", isChecked);
            editor.apply();
            
            // Apply theme
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
            
            // Restart activity to apply theme
            if (getActivity() != null) {
                getActivity().recreate();
            }
        });
    }
    
    private void showImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }
    
    private void loadProfilePhoto(FirebaseUser user) {
        // First check Firebase Auth photo URL (for Google sign-in users)
        android.net.Uri photoUri = user.getPhotoUrl();
        if (photoUri != null) {
            // Load photo using Glide
            Glide.with(this)
                    .load(photoUri)
                    .placeholder(R.drawable.image_upload_background)
                    .error(R.drawable.image_upload_background)
                    .circleCrop()
                    .into(profilePhoto);
            profilePhoto.setVisibility(View.VISIBLE);
            profileInitial.setVisibility(View.GONE);
        } else {
            // Check Firestore for uploaded profile photo (for email/password users)
            FirebaseFirestore.getInstance()
                    .collection("images")
                    .whereEqualTo("userId", user.getUid())
                    .whereEqualTo("type", "profile")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            String base64Image = querySnapshot.getDocuments().get(0).getString("image");
                            if (base64Image != null && !base64Image.isEmpty()) {
                                // Load base64 image
                                loadProfilePhotoFromBase64(base64Image);
                            } else {
                                showInitial();
                            }
                        } else {
                            showInitial();
                        }
                    })
                    .addOnFailureListener(e -> showInitial());
        }
    }
    
    private void showInitial() {
        // No photo available, show initial
        profileInitial.setVisibility(View.VISIBLE);
        profilePhoto.setVisibility(View.GONE);
    }
    
    private void uploadProfilePhoto(Uri imageUri) {
        if (currentUser == null) return;
        
        String userId = currentUser.getUid();
        
        try {
            // Convert image to base64
            String base64Image = convertImageToBase64(imageUri);
            
            if (base64Image == null) {
                Toast.makeText(getContext(), "Gagal memproses gambar", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Check size limit (Firestore document max 1MB)
            if (base64Image.length() > 900000) { // Leave some room for other fields
                Toast.makeText(getContext(), "Gambar terlalu besar. Pilih gambar yang lebih kecil.", Toast.LENGTH_LONG).show();
                return;
            }
            
            // Save to Firestore
            saveProfilePhotoToFirestore(base64Image, userId);
            
            Toast.makeText(getContext(), "Foto profil berhasil disimpan", Toast.LENGTH_SHORT).show();
            
        } catch (Exception e) {
            Toast.makeText(getContext(), "Gagal mengupload foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private String convertImageToBase64(Uri imageUri) throws IOException {
        InputStream inputStream = getContext().getContentResolver().openInputStream(imageUri);
        if (inputStream == null) return null;
        
        // Decode bitmap
        Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
        inputStream.close();
        
        if (bitmap == null) return null;
        
        // Resize if too large (max 500x500)
        int maxSize = 500;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        
        if (width > maxSize || height > maxSize) {
            float scale = Math.min((float) maxSize / width, (float) maxSize / height);
            int newWidth = Math.round(width * scale);
            int newHeight = Math.round(height * scale);
            bitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
        }
        
        // Compress to JPEG with 80% quality
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream);
        byte[] imageBytes = outputStream.toByteArray();
        
        // Convert to base64
        return Base64.encodeToString(imageBytes, Base64.DEFAULT);
    }
    
    private void saveProfilePhotoToFirestore(String base64Image, String userId) {
        Map<String, Object> imageData = new HashMap<>();
        imageData.put("image", base64Image);
        imageData.put("userId", userId);
        imageData.put("type", "profile");
        imageData.put("timestamp", System.currentTimeMillis());
        
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Check if profile photo already exists for this user
        db.collection("images")
                .whereEqualTo("userId", userId)
                .whereEqualTo("type", "profile")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        // Create new document
                        db.collection("images")
                                .add(imageData)
                                .addOnSuccessListener(documentReference -> {
                                    Toast.makeText(getContext(), "Foto berhasil disimpan", Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        // Update existing document
                        String docId = querySnapshot.getDocuments().get(0).getId();
                        db.collection("images")
                                .document(docId)
                                .update(imageData)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(getContext(), "Foto berhasil diupdate", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    // Create new document if query fails
                    db.collection("images").add(imageData);
                });
    }
    
    private void loadProfilePhotoFromBase64(String base64Image) {
        try {
            // Decode base64 to bytes and load with Glide for circle crop
            byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
            
            Glide.with(this)
                    .load(imageBytes)
                    .placeholder(R.drawable.image_upload_background)
                    .error(R.drawable.image_upload_background)
                    .circleCrop()
                    .into(profilePhoto);
            
            profilePhoto.setVisibility(View.VISIBLE);
            profileInitial.setVisibility(View.GONE);
        } catch (Exception e) {
            showInitial();
        }
    }
}
