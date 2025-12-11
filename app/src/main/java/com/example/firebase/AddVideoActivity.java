package com.example.firebase;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AddVideoActivity extends AppCompatActivity {

    private VideoView videoViewPreview;
    private EditText editTextVideoTitle;
    private Button buttonSelectVideo, buttonUploadVideo;
    private Uri videoUri = null;

    private StorageReference mStorageRef;
    private FirebaseAuth mAuth;
    private FirebaseFirestore mDb;

    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    openVideoPicker();
                } else {
                    Toast.makeText(this, "Permission denied to read your External storage", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<Intent> videoPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    videoUri = result.getData().getData();
                    videoViewPreview.setVideoURI(videoUri);
                    videoViewPreview.start();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_video);

        mStorageRef = FirebaseStorage.getInstance().getReference();
        mAuth = FirebaseAuth.getInstance();
        mDb = FirebaseFirestore.getInstance();

        videoViewPreview = findViewById(R.id.videoViewPreview);
        editTextVideoTitle = findViewById(R.id.editTextVideoTitle);
        buttonSelectVideo = findViewById(R.id.buttonSelectVideo);
        buttonUploadVideo = findViewById(R.id.buttonUploadVideo);

        buttonSelectVideo.setOnClickListener(v -> checkPermissionAndOpenVideoPicker());
        buttonUploadVideo.setOnClickListener(v -> uploadVideoToFirebase());
    }

    private void checkPermissionAndOpenVideoPicker() {
        String permission;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_VIDEO;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            openVideoPicker();
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    private void openVideoPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
        videoPickerLauncher.launch(intent);
    }

    private void uploadVideoToFirebase() {
        String title = editTextVideoTitle.getText().toString().trim();
        if (videoUri == null) {
            Toast.makeText(this, "Please select a video first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(title)) {
            editTextVideoTitle.setError("Title cannot be empty");
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            final String videoId = UUID.randomUUID().toString();
            StorageReference videoRef = mStorageRef.child("videos/" + user.getUid() + "/" + videoId);

            StorageMetadata metadata = new StorageMetadata.Builder()
                .setCustomMetadata("videoId", videoId)
                .setCustomMetadata("videoTitle", title)
                .setCustomMetadata("userEmail", user.getEmail())
                .build();

            videoRef.putFile(videoUri, metadata)
                    .addOnSuccessListener(taskSnapshot -> {
                        Map<String, Object> videoData = new HashMap<>();
                        videoData.put("likes", 0);
                        mDb.collection("videos").document(videoId).set(videoData)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(AddVideoActivity.this, "Video uploaded successfully", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e -> Toast.makeText(AddVideoActivity.this, "Failed to create video record", Toast.LENGTH_SHORT).show());
                    })
                    .addOnFailureListener(e -> Toast.makeText(AddVideoActivity.this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }
}