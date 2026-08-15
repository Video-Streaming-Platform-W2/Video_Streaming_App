package com.videostreaming.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "video_categories")
public class VideoCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "video_category_id")
    private Integer videoCategoryId;

    @Column(name = "video_id", nullable = false)
    private Integer videoId;

    @Column(name = "category_id", nullable = false)
    private Integer categoryId;

    public Integer getVideoCategoryId() { return videoCategoryId; }
    public void setVideoCategoryId(Integer videoCategoryId) { this.videoCategoryId = videoCategoryId; }
    public Integer getVideoId() { return videoId; }
    public void setVideoId(Integer videoId) { this.videoId = videoId; }
    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
}
