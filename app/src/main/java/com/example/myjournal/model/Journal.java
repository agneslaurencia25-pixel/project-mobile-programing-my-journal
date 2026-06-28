package com.example.myjournal.model;

import com.google.firebase.firestore.ServerTimestamp;
import java.io.Serializable;
import java.util.Date;
import java.util.UUID;

public class Journal implements Serializable {
    private String id;
    private String userId;
    private Date date;
    private String title;
    private String content;
    private String moodType;
    private String imageUrl;

    public Journal() {
        this.id = UUID.randomUUID().toString();
    }

    public Journal(String id, String userId, Date date, String title, String content, String moodType) {
        this.id = id != null ? id : UUID.randomUUID().toString();
        this.userId = userId;
        this.date = date;
        this.title = title;
        this.content = content;
        this.moodType = moodType;
    }

    public Journal(String id, String userId, Date date, String title, String content, String moodType, String imageUrl) {
        this.id = id != null ? id : UUID.randomUUID().toString();
        this.userId = userId;
        this.date = date;
        this.title = title;
        this.content = content;
        this.moodType = moodType;
        this.imageUrl = imageUrl;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getMoodType() {
        return moodType;
    }

    public void setMoodType(String moodType) {
        this.moodType = moodType;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
