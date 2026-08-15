package com.videostreaming.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "watchlists")
public class Watchlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "watchlist_id")
    private Integer watchlistId;

    @Column(name = "profile_id", nullable = false)
    private Integer profileId;

    @Column(name = "video_id", nullable = false)
    private Integer videoId;

    @Column(name = "added_at", insertable = false, updatable = false)
    private LocalDateTime addedAt;

    public Integer getWatchlistId() { return watchlistId; }
    public void setWatchlistId(Integer watchlistId) { this.watchlistId = watchlistId; }
    public Integer getProfileId() { return profileId; }
    public void setProfileId(Integer profileId) { this.profileId = profileId; }
    public Integer getVideoId() { return videoId; }
    public void setVideoId(Integer videoId) { this.videoId = videoId; }
    public LocalDateTime getAddedAt() { return addedAt; }
    public void setAddedAt(LocalDateTime addedAt) { this.addedAt = addedAt; }
}
