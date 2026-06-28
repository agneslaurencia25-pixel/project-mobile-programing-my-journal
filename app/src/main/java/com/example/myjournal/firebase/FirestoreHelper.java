package com.example.myjournal.firebase;

import android.util.Log;
import androidx.annotation.NonNull;
import com.example.myjournal.model.Journal;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class FirestoreHelper {
    private static final String TAG = "FirestoreHelper";
    private static final String COLLECTION_JOURNALS = "journals";
    private static FirestoreHelper instance;
    private FirebaseFirestore db;

    private FirestoreHelper() {
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized FirestoreHelper getInstance() {
        if (instance == null) {
            instance = new FirestoreHelper();
        }
        return instance;
    }

    public void saveJournal(Journal journal, final FirestoreCallback<String> callback) {
        if (journal.getUserId() == null) {
            callback.onFailure("User ID is null. User must be logged in.");
            return;
        }

        // Use the UUID from the journal object as document ID
        String journalId = journal.getId();
        
        db.collection(COLLECTION_JOURNALS)
                .document(journalId)
                .set(journal)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        callback.onSuccess(journalId);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        callback.onFailure(e.getMessage());
                    }
                });
    }

    public void getJournalList(String userId, final FirestoreCallback<List<Journal>> callback) {
        if (userId == null) {
            callback.onFailure("User ID is null. User must be logged in.");
            return;
        }

        db.collection(COLLECTION_JOURNALS)
                .whereEqualTo("userId", userId)
                .orderBy("date", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<Journal> journalList = new ArrayList<>();
                            for (QueryDocumentSnapshot document : task.getResult()) {
                                Journal journal = document.toObject(Journal.class);
                                journal.setId(document.getId());
                                journalList.add(journal);
                            }
                            callback.onSuccess(journalList);
                        } else {
                            callback.onFailure(task.getException().getMessage());
                        }
                    }
                });
    }

    public interface FirestoreCallback<T> {
        void onSuccess(T result);
        void onFailure(String errorMessage);
    }
}
