package com.example.myjournal.firebase;

import android.util.Log;
import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

public class FirebaseAuthHelper {
    private static final String TAG = "FirebaseAuthHelper";
    private static FirebaseAuthHelper instance;
    private FirebaseAuth mAuth;

    private FirebaseAuthHelper() {
        mAuth = FirebaseAuth.getInstance();
    }

    public static synchronized FirebaseAuthHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseAuthHelper();
        }
        return instance;
    }

    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    public String getCurrentUserId() {
        FirebaseUser user = mAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public void signIn(String email, String password, final AuthCallback callback) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            callback.onSuccess(task.getResult().getUser());
                        } else {
                            String errorMessage = getHumanReadableErrorMessage(task.getException());
                            callback.onFailure(errorMessage);
                        }
                    }
                });
    }

    public void signUp(String email, String password, final AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            callback.onSuccess(task.getResult().getUser());
                        } else {
                            String errorMessage = getHumanReadableErrorMessage(task.getException());
                            callback.onFailure(errorMessage);
                        }
                    }
                });
    }

    public void signOut() {
        mAuth.signOut();
    }

    public FirebaseAuth getFirebaseAuth() {
        return mAuth;
    }

    public interface AuthCallback {
        void onSuccess(FirebaseUser user);
        void onFailure(String errorMessage);
    }
    
    private String getHumanReadableErrorMessage(Exception exception) {
        if (exception == null) {
            return "Terjadi kesalahan. Silakan coba lagi.";
        }
        
        String errorMessage = exception.getMessage();
        
        // Check for specific Firebase Auth exceptions
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            // Wrong password or invalid email format
            return "Email atau kata sandi salah. Silakan periksa kembali.";
        } else if (exception instanceof FirebaseAuthInvalidUserException) {
            String errorCode = ((FirebaseAuthInvalidUserException) exception).getErrorCode();
            if ("ERROR_USER_NOT_FOUND".equals(errorCode)) {
                return "Akun tidak ditemukan. Silakan daftar terlebih dahulu.";
            } else if ("ERROR_USER_DISABLED".equals(errorCode)) {
                return "Akun ini telah dinonaktifkan. Hubungi admin untuk bantuan.";
            }
        }
        
        // Check for common error messages in the exception
        if (errorMessage != null) {
            if (errorMessage.contains("There is no user record")) {
                return "Akun tidak ditemukan. Silakan daftar terlebih dahulu.";
            } else if (errorMessage.contains("password is invalid") || 
                       errorMessage.contains("The password is invalid")) {
                return "Email atau kata sandi salah. Silakan periksa kembali.";
            } else if (errorMessage.contains("email address is badly formatted")) {
                return "Format email tidak valid. Silakan periksa kembali.";
            } else if (errorMessage.contains("email address is already in use")) {
                return "Email ini sudah terdaftar. Silakan gunakan email lain atau login.";
            } else if (errorMessage.contains("Password should be at least")) {
                return "Kata sandi terlalu pendek. Minimal 6 karakter.";
            } else if (errorMessage.contains("WEAK_PASSWORD")) {
                return "Kata sandi terlalu lemah. Gunakan kombinasi huruf dan angka.";
            } else if (errorMessage.contains("too many unsuccessful login attempts")) {
                return "Terlalu banyak percobaan login gagal. Silakan coba lagi nanti.";
            } else if (errorMessage.contains("network error")) {
                return "Gagal terhubung ke internet. Periksa koneksi Anda.";
            }
        }
        
        // Default message
        return "Terjadi kesalahan. Silakan coba lagi.";
    }
}
