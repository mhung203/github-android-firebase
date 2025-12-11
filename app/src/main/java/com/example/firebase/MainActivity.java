package com.example.firebase;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private ViewPager2 viewPagerVideos;
    private VideoAdapter adapter;
    private List<Video> videoList = new ArrayList<>();
    private FloatingActionButton fabAddVideo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        viewPagerVideos = findViewById(R.id.viewPagerVideos);
        fabAddVideo = findViewById(R.id.fab_add_video);

        adapter = new VideoAdapter(videoList);
        viewPagerVideos.setAdapter(adapter);

        fabAddVideo.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AddVideoActivity.class));
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        } else {
            fetchVideosFromFirebase();
        }
    }

    private void fetchVideosFromFirebase() {
        videoList.clear();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            StorageReference videosRef = FirebaseStorage.getInstance().getReference().child("videos");
            videosRef.listAll()
                    .addOnSuccessListener(listResult -> {
                        if (listResult.getPrefixes().isEmpty() && listResult.getItems().isEmpty()) {
                            // No videos uploaded yet, do nothing or show a message
                            return;
                        }
                        for (StorageReference prefix : listResult.getPrefixes()) {
                            prefix.listAll().addOnSuccessListener(userVideosResult -> {
                                for (StorageReference item : userVideosResult.getItems()) {
                                    item.getDownloadUrl().addOnSuccessListener(uri -> {
                                        item.getMetadata().addOnSuccessListener(storageMetadata -> {
                                            String videoId = storageMetadata.getCustomMetadata("videoId");
                                            String videoTitle = storageMetadata.getCustomMetadata("videoTitle");
                                            String userEmail = storageMetadata.getCustomMetadata("userEmail");
                                            videoList.add(new Video(videoId, uri.toString(), videoTitle, userEmail));
                                            adapter.notifyDataSetChanged();
                                        });
                                    });
                                }
                            });
                        }
                    })
                    .addOnFailureListener(e -> {
                        // This can happen if the /videos directory doesn't exist yet.
                        // We can safely ignore this error, as it will be resolved once a video is uploaded.
                    });
        }
    }
}