package com.example.myjournal.adapter;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myjournal.R;

import java.util.List;
import java.util.Map;

public class EmotionStatsAdapter extends RecyclerView.Adapter<EmotionStatsAdapter.EmotionViewHolder> {

    private List<Map.Entry<String, Integer>> emotions;

    public EmotionStatsAdapter(List<Map.Entry<String, Integer>> emotions) {
        this.emotions = emotions;
    }

    public void updateEmotions(List<Map.Entry<String, Integer>> newEmotions) {
        this.emotions.clear();
        this.emotions.addAll(newEmotions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EmotionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_emotion_stat, parent, false);
        return new EmotionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EmotionViewHolder holder, int position) {
        Map.Entry<String, Integer> entry = emotions.get(position);
        String emotion = entry.getKey();
        int count = entry.getValue();
        
        // Set icon
        holder.emojiTextView.setText(getEmotionEmoji(emotion));
        
        // Set name
        holder.nameTextView.setText(emotion.substring(0, 1).toUpperCase() + emotion.substring(1));
        
        // Set count
        holder.countTextView.setText(String.valueOf(count));
    }

    @Override
    public int getItemCount() {
        return emotions.size();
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
                return "😐";
        }
    }

    static class EmotionViewHolder extends RecyclerView.ViewHolder {
        TextView emojiTextView;
        TextView nameTextView;
        TextView countTextView;

        public EmotionViewHolder(@NonNull View itemView) {
            super(itemView);
            emojiTextView = itemView.findViewById(R.id.emotion_emoji);
            nameTextView = itemView.findViewById(R.id.emotion_name);
            countTextView = itemView.findViewById(R.id.emotion_count);
        }
    }
}
