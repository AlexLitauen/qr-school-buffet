package com.example.mudis;

/**
 * Represents a complaint submitted by a user.
 * This class holds information about the complaint, including the answer, date,
 * photo URL, text, title, type, and the user ID of the submitter.
 */
public class Complaint {
    private String answer; // Answer to the complaint
    private String date; // Date when the complaint was submitted
    private String photoUrl; // URL of the photo associated with the complaint
    private String text; // Text content of the complaint
    private String title; // Title of the complaint
    private String type; // Type of the complaint
    private String userID; // User ID of the submitter
    private String complaintId;

    /**
     * Constructs a new Complaint object with the specified details.
     *
     * @param answer   The answer to the complaint.
     * @param date     The date the complaint was filed.
     * @param photoUrl The URL of the photo associated with the complaint.
     * @param text     The text content of the complaint.
     * @param title    The title of the complaint.
     * @param type     The type or category of the complaint.
     * @param userID   The ID of the user who filed the complaint.
     */
    public Complaint(String answer, String date, String photoUrl, String text, String title, String type, String userID) {
        this.answer = answer;
        this.date = date;
        this.photoUrl = photoUrl;
        this.text = text;
        this.title = title;
        this.type = type;
        this.userID = userID;
    }

    // Default constructor for Firebase
    public Complaint() {
    }

    // Getters and setters for the Complaint class
    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getUserID() { return userID; }

    public void setUserID(String userID) { this.userID = userID; }
    public String getComplaintId() {return complaintId;}
    public void setComplaintId(String complaintId) {this.complaintId = complaintId;}
}
