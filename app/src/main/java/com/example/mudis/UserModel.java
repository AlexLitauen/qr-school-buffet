package com.example.mudis;

/**
 * Represents a user in the Mudis application.
 * This model class holds information about a user, including their email, password, and nickname.
 */
public class UserModel {
    private String email; // Email address of the user
    private String password; // Password of the user
    private String nickname; // Nickname of the user

    public UserModel(String email, String password) {
        this.email = email;
        this.password = password;
        this.nickname = null;
    }

    // Getter and setter methods for email, password, and nickname
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {return nickname;}

    public void setNickname(String nickname) {this.nickname = nickname;}
}
