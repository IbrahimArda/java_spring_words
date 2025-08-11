package com.rafaSilva27.wordyApp.dto;

public class ActiveGameDto {

    private Long matchId;
    private Long opponentUserId;
    private String opponentUsername;
    private int myScore;
    private int opponentScore;
    private boolean isMyTurn;
    private int durationInSeconds;
    private Long startingUserId; // ✅ Yeni alan

    public ActiveGameDto() {}

    public ActiveGameDto(Long matchId, Long opponentUserId, String opponentUsername, int myScore, int opponentScore, boolean isMyTurn, int durationInSeconds, Long startingUserId) {
        this.matchId = matchId;
        this.opponentUserId = opponentUserId;
        this.opponentUsername = opponentUsername;
        this.myScore = myScore;
        this.opponentScore = opponentScore;
        this.isMyTurn = isMyTurn;
        this.durationInSeconds = durationInSeconds;
        this.startingUserId = startingUserId; // ✅ Constructor içinde set
    }

    // --- Getter ve Setter'lar ---

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getOpponentUserId() {
        return opponentUserId;
    }

    public void setOpponentUserId(Long opponentUserId) {
        this.opponentUserId = opponentUserId;
    }

    public String getOpponentUsername() {
        return opponentUsername;
    }

    public void setOpponentUsername(String opponentUsername) {
        this.opponentUsername = opponentUsername;
    }

    public int getMyScore() {
        return myScore;
    }

    public void setMyScore(int myScore) {
        this.myScore = myScore;
    }

    public int getOpponentScore() {
        return opponentScore;
    }

    public void setOpponentScore(int opponentScore) {
        this.opponentScore = opponentScore;
    }

    public boolean isMyTurn() {
        return isMyTurn;
    }

    public void setMyTurn(boolean myTurn) {
        isMyTurn = myTurn;
    }

    public int getDurationInSeconds() {
        return durationInSeconds;
    }

    public void setDurationInSeconds(int durationInSeconds) {
        this.durationInSeconds = durationInSeconds;
    }

    public Long getStartingUserId() {
        return startingUserId;
    }

    public void setStartingUserId(Long startingUserId) {
        this.startingUserId = startingUserId;
    }
}
