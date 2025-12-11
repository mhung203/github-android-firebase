package com.example.firebase;

import android.media.MediaPlayer;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private List<Video> videoList;
    private FirebaseFirestore mDb;

    public VideoAdapter(List<Video> videoList) {
        this.videoList = videoList;
        this.mDb = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_video, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        holder.setVideoData(videoList.get(position));
    }

    @Override
    public int getItemCount() {
        return videoList.size();
    }

    class VideoViewHolder extends RecyclerView.ViewHolder {

        VideoView videoView;
        TextView userEmail, videoTitle, likeCount;
        ImageView likeIcon;
        ProgressBar progressBar;

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            videoView = itemView.findViewById(R.id.videoView);
            userEmail = itemView.findViewById(R.id.userEmail);
            videoTitle = itemView.findViewById(R.id.videoTitle);
            likeCount = itemView.findViewById(R.id.likeCount);
            likeIcon = itemView.findViewById(R.id.likeIcon);
            progressBar = itemView.findViewById(R.id.progressBar);
        }

        void setVideoData(Video video) {
            userEmail.setText(video.userEmail);
            videoTitle.setText(video.videoTitle);
            videoView.setVideoURI(Uri.parse(video.videoUrl));

            DocumentReference videoDocRef = mDb.collection("videos").document(video.videoId);

            videoDocRef.addSnapshotListener((snapshot, e) -> {
                if (e != null) {
                    return;
                }
                if (snapshot != null && snapshot.exists()) {
                    Long likes = snapshot.getLong("likes");
                    if (likes != null) {
                        likeCount.setText(String.valueOf(likes));
                    }
                } else {
                    likeCount.setText("0");
                }
            });

            likeIcon.setOnClickListener(v -> {
                videoDocRef.update("likes", FieldValue.increment(1));
            });

            videoView.setOnPreparedListener(mp -> {
                progressBar.setVisibility(View.GONE);
                mp.start();
                float videoRatio = mp.getVideoWidth() / (float) mp.getVideoHeight();
                float screenRatio = videoView.getWidth() / (float) videoView.getHeight();
                float scale = videoRatio / screenRatio;
                if (scale >= 1f) {
                    videoView.setScaleX(scale);
                } else {
                    videoView.setScaleY(1f / scale);
                }
            });

            videoView.setOnCompletionListener(MediaPlayer::start);
        }
    }
}