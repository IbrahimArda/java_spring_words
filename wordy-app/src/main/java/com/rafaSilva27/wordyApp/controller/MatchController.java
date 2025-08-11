package com.rafaSilva27.wordyApp.controller;

import com.rafaSilva27.wordyApp.dto.ActiveGameDto;
import com.rafaSilva27.wordyApp.dto.CompletedGameDto;
import com.rafaSilva27.wordyApp.dto.FinishMatchRequest;
import com.rafaSilva27.wordyApp.response.ApiResponse;
import com.rafaSilva27.wordyApp.service.MatchService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @PostMapping("/api/matches/finish")
    public ResponseEntity<ApiResponse> finishMatch(@RequestBody FinishMatchRequest request) {
        try {
            matchService.finishMatch(request.getMatchId(), request.getWinnerId());
            return ResponseEntity.ok(new ApiResponse("Match başarıyla tamamlandı.", null));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Hata: " + e.getMessage(), null));

        }
    }

    @GetMapping("/api/active-games/{userId}")
    public ResponseEntity<List<ActiveGameDto>> getActiveGames(@PathVariable Long userId) {
        List<ActiveGameDto> activeGames = matchService.findActiveGamesForUser(userId);
        return ResponseEntity.ok(activeGames);
    }


    @GetMapping("/api/completed-games/{userId}")
    public List<CompletedGameDto> getCompletedGames(@PathVariable Long userId) {
        return matchService.findCompletedGamesForUser(userId);
    }


}
