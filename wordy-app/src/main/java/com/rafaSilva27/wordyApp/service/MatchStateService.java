package com.rafaSilva27.wordyApp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rafaSilva27.wordyApp.models.Match;
import com.rafaSilva27.wordyApp.models.MatchState;
import com.rafaSilva27.wordyApp.repository.MatchRepository;
import com.rafaSilva27.wordyApp.repository.MatchStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MatchStateService {

    private final MatchStateRepository matchStateRepository;
    private final MatchRepository matchRepository;

    public MatchStateService(MatchStateRepository matchStateRepository, MatchRepository matchRepository) {
        this.matchStateRepository = matchStateRepository;
        this.matchRepository = matchRepository;
    }

    public void initializeState(Long matchId, Long currentTurnUserId, List<String> player1Tiles, List<String> player2Tiles, List<String> player1Bag, List<String> player2Bag) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match bulunamadı: " + matchId));

        MatchState state = new MatchState();
        state.setId(matchId); // ID aynı zamanda matchId olabilir
        state.setMatch(match); // ✅ Burası hatayı çözer
        state.setCurrentTurnUserId(currentTurnUserId);
        state.setPlayer1TilesJson(toJson(player1Tiles));
        state.setPlayer2TilesJson(toJson(player2Tiles));
        state.setPlayer1LetterBagJson(toJson(player1Bag));
        state.setPlayer2LetterBagJson(toJson(player2Bag));
        state.setPlayer1Score(0);
        state.setPlayer2Score(0);
        state.setBoardStateJson("[]");
        matchStateRepository.save(state);
    }


    public MatchState getState(Long matchId) {
        return matchStateRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match state bulunamadı: " + matchId));
    }

    public Map<String, Object> getStateAsMap(Long matchId, Long userId) {
        Optional<MatchState> optionalState = matchStateRepository.findById(matchId);
        Optional<Match> optionalMatch = matchRepository.findById(matchId);

        if (optionalState.isEmpty() || optionalMatch.isEmpty()) {
            // Bu durumda eşleşme ya da state yok: henüz oluşturulmamış olabilir
            Map<String, Object> empty = new HashMap<>();
            empty.put("type", "matchState");
            empty.put("status", "not_ready");
            return empty;
        }

        MatchState state = optionalState.get();
        Match match = optionalMatch.get();

        Map<String, Object> result = new HashMap<>();
        result.put("type", "matchState");
        result.put("status", "ready");


        // opponentScore da gönderelim
        if (userId.equals(match.getPlayer1().getId())) {
            result.put("score", state.getPlayer1Score());
            result.put("opponentScore", state.getPlayer2Score());
        } else {
            result.put("score", state.getPlayer2Score());
            result.put("opponentScore", state.getPlayer1Score());
        }

        if (state.getBoardStateJson() == null || state.getBoardStateJson().length() < 5) {
            result.put("boardState", new ArrayList<>(Collections.nCopies(225, "")));
        } else {
            result.put("boardState", parseList(state.getBoardStateJson()));
        }


// Tahtadaki harfleri ekle
        result.put("boardState", parseList(state.getBoardStateJson())); // 🔥 Bu eksikti

        if (userId.equals(match.getPlayer1().getId())) {
            result.put("playerTiles", parseList(state.getPlayer1TilesJson()));
            result.put("letterBag", parseList(state.getPlayer1LetterBagJson()));
            result.put("score", state.getPlayer1Score());
        } else {
            result.put("playerTiles", parseList(state.getPlayer2TilesJson()));
            result.put("letterBag", parseList(state.getPlayer2LetterBagJson()));
            result.put("score", state.getPlayer2Score());
        }

        return result;
    }


    public void updatePlayerState(Long matchId, Long userId, List<String> newTiles, List<String> newBag, int newScore) {
        MatchState state = getState(matchId);
        Match match = matchRepository.findById(matchId).orElseThrow();

        if (userId.equals(match.getPlayer1().getId())) {
            state.setPlayer1TilesJson(toJson(newTiles));
            state.setPlayer1LetterBagJson(toJson(newBag));
            state.setPlayer1Score(newScore);
        } else {
            state.setPlayer2TilesJson(toJson(newTiles));
            state.setPlayer2LetterBagJson(toJson(newBag));
            state.setPlayer2Score(newScore);
        }

        matchStateRepository.save(state);
    }

    public String toJson(List<String> list) {
        try {
            return new ObjectMapper().writeValueAsString(list);
        } catch (Exception e) {
            throw new RuntimeException("JSON dönüşüm hatası", e);
        }
    }

    public List<String> parseList(String json) {
        try {
            return new ObjectMapper().readValue(json, List.class);
        } catch (Exception e) {
            throw new RuntimeException("JSON parse hatası", e);
        }
    }

    public void updateFullState(Long matchId, Long userId, List<String> newTiles, List<String> newBag, int newScore, List<String> updatedBoard) {
        MatchState state = getState(matchId);
        Match match = matchRepository.findById(matchId).orElseThrow();

        if (userId.equals(match.getPlayer1().getId())) {
            state.setPlayer1TilesJson(toJson(newTiles));
            state.setPlayer1LetterBagJson(toJson(newBag));
            state.setPlayer1Score(newScore);
        } else {
            state.setPlayer2TilesJson(toJson(newTiles));
            state.setPlayer2LetterBagJson(toJson(newBag));
            state.setPlayer2Score(newScore);
        }

        state.setBoardStateJson(toJson(updatedBoard));
        matchStateRepository.save(state);
    }

    @Transactional
    public void updatePlayerTiles(Long matchId, Long userId, List<String> newTiles, boolean append) {
        MatchState state = matchStateRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("MatchState bulunamadı: " + matchId));

        Optional<Match> matchOpt = matchRepository.findById(matchId);
        if (matchOpt.isEmpty()) throw new RuntimeException("Match bulunamadı: " + matchId);

        Match match = matchOpt.get();
        boolean isPlayer1 = match.getPlayer1().getId().equals(userId);

        List<String> currentTiles;
        if (isPlayer1) {
            currentTiles = parseList(state.getPlayer1TilesJson());
        } else {
            currentTiles = parseList(state.getPlayer2TilesJson());
        }

        List<String> updatedTiles = append
                ? new ArrayList<>() {{ addAll(currentTiles); addAll(newTiles); }}
                : new ArrayList<>(newTiles);

        if (isPlayer1) {
            state.setPlayer1TilesJson(toJson(updatedTiles));
        } else {
            state.setPlayer2TilesJson(toJson(updatedTiles));
        }

        matchStateRepository.save(state);
    }


    public void updatePartialScore(Long matchId, Long userId, int newScore) {
        MatchState state = getState(matchId);
        Match match = matchRepository.findById(matchId).orElseThrow();

        if (match.getPlayer1().getId().equals(userId)) {
            state.setPlayer1Score(newScore);
        } else if (match.getPlayer2().getId().equals(userId)) {
            state.setPlayer2Score(newScore);
        }

        matchStateRepository.save(state);
    }





}