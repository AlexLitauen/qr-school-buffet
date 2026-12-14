package com.example.mudis;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a comment made by a user on a dish.
 * This class holds information about the comment, including its content, author, associated dish, date, and likes.
 */
public class Comment {

    private String id; // Unique identifier for the comment
    private String userId; // ID of the user who made the comment
    private String dishId; // ID of the dish associated with the comment
    private String commentText; // Text content of the comment
    private String commentDate; // Date and time when the comment was made
    private int likeCount; // Number of likes the comment has received
    private Map<String, Boolean> userLikes = new HashMap<>(); // Tracks which users have liked this comment

    // Required empty constructor for Firebase
    public Comment(){}

    /**
     * Constructs a new Comment object with the specified details.
     *
     * @param id The unique identifier for the comment.
     * @param userId The ID of the user who posted the comment.
     * @param dishId The ID of the dish the comment is associated with.
     * @param commentText The text content of the comment.
     * @param likeCount The number of likes the comment has received.
     * @param commentDate The date the comment was posted.
     * @param userLikes A map tracking which users have liked this comment (User ID -> Boolean).
     */
    public Comment(String id, String userId, String dishId, String commentText, int likeCount, String commentDate, Map<String, Boolean> userLikes) {
        this.id = id;
        this.userId = userId;
        this.dishId = dishId;
        this.commentText = commentText;
        this.likeCount = likeCount;
        this.commentDate = commentDate;
        this.userLikes = userLikes;
    }

    // Getters and setters for the comment properties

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

    public String getCommentText() {
        return commentText;
    }

    public void setCommentText(String commentText) {
        this.commentText = commentText;
    }

    public String getCommentDate() {
        return commentDate;
    }

    public void setCommentDate(String commentDate) {
        this.commentDate = commentDate;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public Map<String, Boolean> getUserLikes() {
        return userLikes;
    }

    public void setUserLikes(Map<String, Boolean> userLikes) {
        this.userLikes = userLikes;
    }

    public String getDishId() { return dishId; }

    public void setDishId(String dishId) { this.dishId = dishId; }
}