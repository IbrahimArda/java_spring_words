package com.rafaSilva27.wordyApp.dto;


import java.time.LocalDateTime;

public class UserResponseDto {

    private Long id;
    private String username;
    private String email;
    private boolean isActive;
    private int gamesPlayed;
    private int gamesWon;
    private double successRate;
    private LocalDateTime createdAt;

    public UserResponseDto(Long id, String username, String email, boolean isActive, int gamesPlayed, int gamesWon, double successRate, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.isActive = isActive;
        this.gamesPlayed = gamesPlayed;
        this.gamesWon = gamesWon;
        this.successRate = successRate;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return isActive;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public int getGamesWon() {
        return gamesWon;
    }

    public double getSuccessRate() {
        return successRate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
