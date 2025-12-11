package com.example.firebase;

public class Video {
    public String videoId, videoUrl, videoTitle, userEmail;

    // Add a default constructor for Firestore
    public Video() {}

    public Video(String videoId, String videoUrl, String videoTitle, String userEmail) {
        this.videoId = videoId;
        this.videoUrl = videoUrl;
        this.videoTitle = videoTitle;
        this.userEmail = userEmail;
    }
}
