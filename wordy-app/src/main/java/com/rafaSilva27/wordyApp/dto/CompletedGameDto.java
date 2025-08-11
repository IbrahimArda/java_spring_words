package com.rafaSilva27.wordyApp.dto;

public class CompletedGameDto {

    private Long matchId;
    private String opponentUsername;
    private int myScore;
    private int opponentScore;
    private Long winnerUserId; // Kullanıcı kazanmış mı

    public CompletedGameDto() {
    }

    public CompletedGameDto(Long matchId, String opponentUsername, int myScore, int opponentScore, Long winnerUserId) {
        this.matchId = matchId;
        this.opponentUsername = opponentUsername;
        this.myScore = myScore;
        this.opponentScore = opponentScore;
        this.winnerUserId = winnerUserId;
    }

    // Getter ve Setter'lar

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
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

    public Long getWinnerUserId() {
        return winnerUserId;
    }

    public void setWinnerUserId(Long winnerUserId) {
        winnerUserId = winnerUserId;
    }
}
