package com.videostreaming.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "search_history")
public class SearchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "search_id")
    private Integer searchId;

    @Column(name = "profile_id", nullable = false)
    private Integer profileId;

    @Column(name = "search_text", nullable = false)
    private String searchText;

    @Column(name = "searched_at", insertable = false, updatable = false)
    private LocalDateTime searchedAt;

    public Integer getSearchId() { return searchId; }
    public void setSearchId(Integer searchId) { this.searchId = searchId; }
    public Integer getProfileId() { return profileId; }
    public void setProfileId(Integer profileId) { this.profileId = profileId; }
    public String getSearchText() { return searchText; }
    public void setSearchText(String searchText) { this.searchText = searchText; }
    public LocalDateTime getSearchedAt() { return searchedAt; }
    public void setSearchedAt(LocalDateTime searchedAt) { this.searchedAt = searchedAt; }
}
