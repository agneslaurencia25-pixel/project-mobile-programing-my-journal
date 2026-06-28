package com.example.myjournal.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.myjournal.R;
import com.example.myjournal.model.Journal;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class JournalAdapter extends RecyclerView.Adapter<JournalAdapter.JournalViewHolder> {

    private List<Journal> journals;
    private OnJournalClickListener listener;

    public interface OnJournalClickListener {
        void onJournalClick(Journal journal);
        void onJournalDelete(Journal journal);
    }

    public JournalAdapter(List<Journal> journals) {
        this.journals = journals;
    }

    public void setOnJournalClickListener(OnJournalClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public JournalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_journal_entry, parent, false);
        return new JournalViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull JournalViewHolder holder, int position) {
        Journal journal = journals.get(position);
        
        // Set date with null check
        if (journal.getDate() != null) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
            
            String dateStr = dateFormat.format(journal.getDate());
            String timeStr = timeFormat.format(journal.getDate());
            holder.dateTextView.setText(dateStr + ", " + timeStr);
        } else {
            holder.dateTextView.setText("No date");
        }
        
        // Set emotion
        String emotion = getEmotionDisplay(journal.getMoodType());
        holder.emotionTextView.setText(emotion);
        
        // Set title with null check
        if (journal.getTitle() != null) {
            holder.titleTextView.setText(journal.getTitle());
        } else {
            holder.titleTextView.setText("Untitled Journal");
        }
        
        // Set content with null check
        String content = journal.getContent();
        if (content != null) {
            if (content.length() > 100) {
                content = content.substring(0, 100) + "...";
            }
            holder.contentTextView.setText(content);
        } else {
            holder.contentTextView.setText("No content available");
        }
        
        // Set image if exists
        if (journal.getImageUrl() != null && !journal.getImageUrl().isEmpty()) {
            holder.imageView.setVisibility(View.VISIBLE);
            Glide.with(holder.itemView.getContext())
                    .load(journal.getImageUrl())
                    .centerCrop()
                    .into(holder.imageView);
        } else {
            holder.imageView.setVisibility(View.GONE);
        }
        
        // Set click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onJournalClick(journal);
            }
        });
        
        // Set delete button listener
        holder.deleteButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onJournalDelete(journal);
            }
        });
    }

    @Override
    public int getItemCount() {
        return journals.size();
    }

    public void updateJournals(List<Journal> newJournals) {
        this.journals = newJournals;
        notifyDataSetChanged();
    }

    static class JournalViewHolder extends RecyclerView.ViewHolder {
        TextView dateTextView, titleTextView, contentTextView, emotionTextView;
        ImageView imageView;
        ImageButton deleteButton;

        JournalViewHolder(@NonNull View itemView) {
            super(itemView);
            dateTextView = itemView.findViewById(R.id.journal_date);
            titleTextView = itemView.findViewById(R.id.journal_title);
            contentTextView = itemView.findViewById(R.id.journal_content);
            emotionTextView = itemView.findViewById(R.id.journal_emotion);
            imageView = itemView.findViewById(R.id.journal_image);
            deleteButton = itemView.findViewById(R.id.delete_button);
        }
    }
    
    private String getEmotionDisplay(String moodType) {
        if (moodType == null) return "😊 Happy";
        
        switch (moodType.toLowerCase()) {
            case "happy":
                return "😊 Happy";
            case "sad":
                return "😢 Sad";
            case "excited":
                return "🤗 Excited";
            case "anxious":
                return "😰 Anxious";
            case "calm":
                return "😌 Calm";
            case "grateful":
                return "🙏 Grateful";
            case "neutral":
                return "😐 Neutral";
            default:
                return "😊 " + moodType.substring(0, 1).toUpperCase() + moodType.substring(1);
        }
    }
}
