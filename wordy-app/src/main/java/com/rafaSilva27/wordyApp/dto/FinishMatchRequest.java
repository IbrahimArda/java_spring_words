package com.rafaSilva27.wordyApp.dto;

public class FinishMatchRequest {
    private Long matchId;
    private Long winnerId;

    public FinishMatchRequest() {}

    public FinishMatchRequest(Long matchId, Long winnerId) {
        this.matchId = matchId;
        this.winnerId = winnerId;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getWinnerId() {
        return winnerId;
    }

    public void setWinnerId(Long winnerId) {
        this.winnerId = winnerId;
    }
}
