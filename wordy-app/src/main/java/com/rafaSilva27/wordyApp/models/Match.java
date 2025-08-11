package com.rafaSilva27.wordyApp.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "player1_id", nullable = false)
    private User player1;

    @ManyToOne
    @JoinColumn(name = "player2_id", nullable = false)
    private User player2;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GameType gameType;

    @Column(nullable = false)
    private int durationInMinutes;

    @Column(nullable = false)
    private boolean isActive = true;

    @Column(nullable = true)
    private Long winnerUserId;

    @Column(nullable = false)
    private LocalDateTime matchStartTime;

    @ManyToOne
    @JoinColumn(name = "current_turn_player_id") // 🆕 Şu an sıra kimde
    private User currentTurnPlayer;

    @Column(nullable = false)
    private int consecutivePassCount = 0;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL) // 🆕 Bu maça ait MatchUser kayıtları
    private List<MatchUser> matchUsers = new ArrayList<>();

    public Match(Long id, User player1, User player2, GameType gameType, int durationInMinutes, boolean isActive, Long winnerUserId, LocalDateTime matchStartTime, User currentTurnPlayer, List<MatchUser> matchUsers) {
        this.id = id;
        this.player1 = player1;
        this.player2 = player2;
        this.gameType = gameType;
        this.durationInMinutes = durationInMinutes;
        this.isActive = isActive;
        this.winnerUserId = winnerUserId;
        this.matchStartTime = matchStartTime;
        this.currentTurnPlayer = currentTurnPlayer;
        this.matchUsers = matchUsers;
    }

    public Match(){}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getPlayer1() {
        return player1;
    }

    public void setPlayer1(User player1) {
        this.player1 = player1;
    }

    public User getPlayer2() {
        return player2;
    }

    public void setPlayer2(User player2) {
        this.player2 = player2;
    }

    public GameType getGameType() {
        return gameType;
    }

    public void setGameType(GameType gameType) {
        this.gameType = gameType;
    }

    public int getDurationInMinutes() {
        return durationInMinutes;
    }

    public void setDurationInMinutes(int durationInMinutes) {
        this.durationInMinutes = durationInMinutes;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public Long getWinnerUserId() {
        return winnerUserId;
    }

    public void setWinnerUserId(Long winnerUserId) {
        this.winnerUserId = winnerUserId;
    }

    public LocalDateTime getMatchStartTime() {
        return matchStartTime;
    }

    public void setMatchStartTime(LocalDateTime matchStartTime) {
        this.matchStartTime = matchStartTime;
    }

    public User getCurrentTurnPlayer() {
        return currentTurnPlayer;
    }

    public void setCurrentTurnPlayer(User currentTurnPlayer) {
        this.currentTurnPlayer = currentTurnPlayer;
    }

    public List<MatchUser> getMatchUsers() {
        return matchUsers;
    }

    public void setMatchUsers(List<MatchUser> matchUsers) {
        this.matchUsers = matchUsers;
    }

    public int getConsecutivePassCount() {
        return consecutivePassCount;
    }

    public void setConsecutivePassCount(int consecutivePassCount) {
        this.consecutivePassCount = consecutivePassCount;
    }
}

