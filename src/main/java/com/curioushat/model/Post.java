package com.curioushat.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class Post {

    private String id;

    @SerializedName("author_id")
    private String authorId;

    @SerializedName("is_anonymous")
    private boolean anonimo;

    @SerializedName("is_mine")
    private boolean meu;

    @SerializedName("display_name")
    private String displayName;

    @SerializedName("author_handle")
    private String authorHandle;

    private String title;

    private String content;

    @SerializedName("community_name")
    private String communityName;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("expires_at")
    private String expiresAt;

    @SerializedName("likes_count")
    private int likes;

    @SerializedName("replies_count")
    private int repliesCount;

    @SerializedName("liked_by_me")
    private boolean likedByMe;

    private List<String> tags = new ArrayList<>();

    @SerializedName("duration_hours")
    private int duracaoHoras = 24;

    public Post() {
    }

    public Post(String id, String displayName, String authorHandle, String content,
                boolean anonimo, boolean meu, String communityName, int likes, int repliesCount, String expiresAt) {
        this.id = id;
        this.displayName = displayName;
        this.authorHandle = authorHandle;
        this.content = content;
        this.anonimo = anonimo;
        this.meu = meu;
        this.communityName = communityName;
        this.likes = likes;
        this.repliesCount = repliesCount;
        this.expiresAt = expiresAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public boolean isAnonimo() { return anonimo; }
    public void setAnonimo(boolean anonimo) { this.anonimo = anonimo; }

    public boolean isMeu() { return meu; }
    public void setMeu(boolean meu) { this.meu = meu; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getAuthorHandle() { return authorHandle; }
    public void setAuthorHandle(String authorHandle) { this.authorHandle = authorHandle; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getCommunityName() { return communityName; }
    public void setCommunityName(String communityName) { this.communityName = communityName; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getExpiresAt() { return expiresAt; }
    public void setExpiresAt(String expiresAt) { this.expiresAt = expiresAt; }

    public int getLikes() { return likes; }
    public void setLikes(int likes) { this.likes = likes; }

    public int getRepliesCount() { return repliesCount; }
    public void setRepliesCount(int repliesCount) { this.repliesCount = repliesCount; }

    public boolean isLikedByMe() { return likedByMe; }
    public void setLikedByMe(boolean likedByMe) { this.likedByMe = likedByMe; }

    public List<String> getTags() { return tags != null ? tags : new ArrayList<>(); }
    public void setTags(List<String> tags) { this.tags = tags; }

    public int getDuracaoHoras() { return duracaoHoras; }
    public void setDuracaoHoras(int duracaoHoras) { this.duracaoHoras = duracaoHoras; }
}
