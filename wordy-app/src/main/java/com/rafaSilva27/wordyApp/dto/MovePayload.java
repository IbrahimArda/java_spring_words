package com.rafaSilva27.wordyApp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MovePayload {
    private Long matchId;
    private Long userId;
    private List<Map<String, Object>> placedLetters;
    private List<String> newTiles;

    private List<String> playerTiles;

    private int scoreDelta;
    @JsonProperty("isPass")
    private boolean isPass;

    @JsonProperty("isSurrender")
    private boolean isSurrender;

    private int totalScore;

    private int remainingTiles;
    private List<String> letterBag;

    @JsonProperty("isTimeout")
    private boolean isTimeout;


    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public List<Map<String, Object>> getPlacedLetters() {
        return placedLetters;
    }

    public void setPlacedLetters(List<Map<String, Object>> placedLetters) {
        this.placedLetters = placedLetters;
    }

    public List<String> getNewTiles() {
        return newTiles;
    }

    public void setNewTiles(List<String> newTiles) {
        this.newTiles = newTiles;
    }

    public List<String> getPlayerTiles() {
        return playerTiles;
    }

    public void setPlayerTiles(List<String> playerTiles) {
        this.playerTiles = playerTiles;
    }

    public int getScoreDelta() {
        return scoreDelta;
    }

    public void setScoreDelta(int scoreDelta) {
        this.scoreDelta = scoreDelta;
    }

    public boolean isPass() {
        return isPass;
    }

    public void setPass(boolean pass) {
        isPass = pass;
    }

    public boolean isSurrender() {
        return isSurrender;
    }

    public void setSurrender(boolean surrender) {
        isSurrender = surrender;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(int totalScore) {
        this.totalScore = totalScore;
    }

    public int getRemainingTiles() {
        return remainingTiles;
    }

    public void setRemainingTiles(int remainingTiles) {
        this.remainingTiles = remainingTiles;
    }

    public List<String> getLetterBag() {
        return letterBag;
    }

    public void setLetterBag(List<String> letterBag) {
        this.letterBag = letterBag;
    }

    public boolean isTimeout() {
        return isTimeout;
    }

    public void setTimeout(boolean timeout) {
        isTimeout = timeout;
    }
}
