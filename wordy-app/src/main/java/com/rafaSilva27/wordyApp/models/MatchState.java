package com.rafaSilva27.wordyApp.models;

import jakarta.persistence.*;

@Entity
public class MatchState {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "board_state", columnDefinition = "LONGTEXT", nullable = false)
    private String boardStateJson;

    @Column(name = "player1_tiles", columnDefinition = "LONGTEXT", nullable = false)
    private String player1TilesJson;

    @Column(name = "player2_tiles", columnDefinition = "LONGTEXT", nullable = false)
    private String player2TilesJson;

    @Column(name = "player1_bag", columnDefinition = "LONGTEXT", nullable = false)
    private String player1LetterBagJson;

    @Column(name = "player2_bag", columnDefinition = "LONGTEXT", nullable = false)
    private String player2LetterBagJson;

    @Column(name = "player1_score", nullable = false)
    private int player1Score;

    @Column(name = "player2_score", nullable = false)
    private int player2Score;

    @Column(name = "current_turn_user_id", nullable = false)
    private Long currentTurnUserId;

    // Getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public String getBoardStateJson() {
        return boardStateJson;
    }

    public void setBoardStateJson(String boardStateJson) {
        this.boardStateJson = boardStateJson;
    }

    public String getPlayer1TilesJson() {
        return player1TilesJson;
    }

    public void setPlayer1TilesJson(String player1TilesJson) {
        this.player1TilesJson = player1TilesJson;
    }

    public String getPlayer2TilesJson() {
        return player2TilesJson;
    }

    public void setPlayer2TilesJson(String player2TilesJson) {
        this.player2TilesJson = player2TilesJson;
    }

    public String getPlayer1LetterBagJson() {
        return player1LetterBagJson;
    }

    public void setPlayer1LetterBagJson(String player1LetterBagJson) {
        this.player1LetterBagJson = player1LetterBagJson;
    }

    public String getPlayer2LetterBagJson() {
        return player2LetterBagJson;
    }

    public void setPlayer2LetterBagJson(String player2LetterBagJson) {
        this.player2LetterBagJson = player2LetterBagJson;
    }

    public int getPlayer1Score() {
        return player1Score;
    }

    public void setPlayer1Score(int player1Score) {
        this.player1Score = player1Score;
    }

    public int getPlayer2Score() {
        return player2Score;
    }

    public void setPlayer2Score(int player2Score) {
        this.player2Score = player2Score;
    }

    public Long getCurrentTurnUserId() {
        return currentTurnUserId;
    }

    public void setCurrentTurnUserId(Long currentTurnUserId) {
        this.currentTurnUserId = currentTurnUserId;
    }
}
