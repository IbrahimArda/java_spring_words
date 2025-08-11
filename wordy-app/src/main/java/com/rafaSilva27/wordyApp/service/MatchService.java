package com.rafaSilva27.wordyApp.service;


import com.rafaSilva27.wordyApp.dto.ActiveGameDto;
import com.rafaSilva27.wordyApp.dto.CompletedGameDto;
import com.rafaSilva27.wordyApp.models.Match;
import com.rafaSilva27.wordyApp.models.MatchState;
import com.rafaSilva27.wordyApp.models.MatchUser;
import com.rafaSilva27.wordyApp.models.User;
import com.rafaSilva27.wordyApp.repository.MatchRepository;
import com.rafaSilva27.wordyApp.repository.MatchStateRepository;
import com.rafaSilva27.wordyApp.repository.MatchUserRepository;
import com.rafaSilva27.wordyApp.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final MatchUserRepository matchUserRepository;

    private final MatchUserService matchUserService;
    private final MatchStateService matchStateService;

    private final MatchStateRepository matchStateRepository;

    private final Map<Long, Set<Long>> pointSplitUsers = new HashMap<>();


    public MatchService(MatchRepository matchRepository, UserRepository userRepository, MatchUserRepository matchUserRepository, MatchUserService matchUserService, MatchStateService matchStateService, MatchStateRepository matchStateRepository) {
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.matchUserRepository = matchUserRepository;
        this.matchUserService = matchUserService;
        this.matchStateService = matchStateService;
        this.matchStateRepository = matchStateRepository;
    }


    @Transactional
    public void finishMatch(Long matchId, Long winnerId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match bulunamadı."));

        match.setActive(false);
        match.setWinnerUserId(winnerId);

        matchRepository.save(match);

        User winner = userRepository.findById(winnerId)
                .orElseThrow(() -> new RuntimeException("Winner bulunamadı."));

        User loser;
        if (Objects.equals(match.getPlayer1().getId(), winnerId)) {
            loser = match.getPlayer2();
        } else if (Objects.equals(match.getPlayer2().getId(), winnerId)) {
            loser = match.getPlayer1();
        } else {
            throw new RuntimeException("Winner, bu maçın bir oyuncusu değil.");
        }

        winner.setGamesPlayed(winner.getGamesPlayed() + 1);
        winner.setGamesWon(winner.getGamesWon() + 1);
        userRepository.save(winner);

        loser.setGamesPlayed(loser.getGamesPlayed() + 1);
        userRepository.save(loser);

        MatchUser matchUserWinner = new MatchUser();
        matchUserWinner.setMatch(match);
        matchUserWinner.setUser(winner);
        matchUserWinner.setWinner(true);

        MatchUser matchUserLoser = new MatchUser();
        matchUserLoser.setMatch(match);
        matchUserLoser.setUser(loser);
        matchUserLoser.setWinner(false);

        matchUserRepository.save(matchUserWinner);
        matchUserRepository.save(matchUserLoser);
    }



    @Transactional(readOnly = true)
    public List<ActiveGameDto> findActiveGamesForUser(Long userId) {
        List<Match> activeMatches = matchRepository.findByIsActiveTrueAndPlayers(userId);

        List<ActiveGameDto> result = new ArrayList<>();

        for (Match match : activeMatches) {
            boolean isPlayer1 = match.getPlayer1().getId().equals(userId);
            User myUser = isPlayer1 ? match.getPlayer1() : match.getPlayer2();
            User opponentUser = isPlayer1 ? match.getPlayer2() : match.getPlayer1();

            int myScore = 0;
            int opponentScore = 0;

            for (MatchUser mu : match.getMatchUsers()) {
                if (mu.getUser().getId().equals(myUser.getId())) {
                    myScore = mu.getScore();
                } else if (mu.getUser().getId().equals(opponentUser.getId())) {
                    opponentScore = mu.getScore();
                }
            }

            boolean isMyTurn = match.getCurrentTurnPlayer() != null && match.getCurrentTurnPlayer().getId().equals(userId);

            result.add(new ActiveGameDto(
                            match.getId(),
                            opponentUser.getId(),
                            opponentUser.getUsername(),
                            myScore,
                            opponentScore,
                            isMyTurn,
                            match.getDurationInMinutes(),
                    match.getCurrentTurnPlayer().getId()

                    )
            );
        }

        return result;
    }


    @Transactional
    public List<CompletedGameDto> findCompletedGamesForUser(Long userId) {
        List<Match> completedMatches = matchRepository.findByIsActiveFalseAndPlayers(userId);

        List<CompletedGameDto> result = new ArrayList<>();

        for (Match match : completedMatches) {
            boolean isPlayer1 = match.getPlayer1().getId().equals(userId);
            User myUser = isPlayer1 ? match.getPlayer1() : match.getPlayer2();
            User opponentUser = isPlayer1 ? match.getPlayer2() : match.getPlayer1();

            int myScore = 0;
            int opponentScore = 0;

            for (MatchUser mu : match.getMatchUsers()) {
                if (mu.getUser().getId().equals(myUser.getId())) {
                    myScore = mu.getScore();
                } else if (mu.getUser().getId().equals(opponentUser.getId())) {
                    opponentScore = mu.getScore();
                }
            }

            Long winnerUserId = match.getWinnerUserId();

            result.add(new CompletedGameDto(
                    match.getId(),
                    opponentUser.getUsername(),
                    myScore,
                    opponentScore,
                    winnerUserId
            ));
        }

        return result;
    }

    @Transactional
    public void finalizeMatchWithScores(Long matchId, Long winnerUserId, int player1Score, int player2Score) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match bulunamadı."));

        match.setActive(false);
        match.setWinnerUserId(winnerUserId);
        matchRepository.save(match);

        System.out.println("🏁 finalizeMatchWithScores çağrıldı:");
        System.out.println("  → player1Score = " + player1Score);
        System.out.println("  → player2Score = " + player2Score);



        for (User player : List.of(match.getPlayer1(), match.getPlayer2())) {
            MatchUser mu = new MatchUser();
            mu.setMatch(match);
            mu.setUser(player);
            mu.setWinner(player.getId().equals(winnerUserId));
            if (player.getId().equals(match.getPlayer1().getId())) {
                mu.setScore(player1Score);
            } else {
                mu.setScore(player2Score);
            }            matchUserRepository.save(mu);
        }

        if (winnerUserId != null) {
            User winner = userRepository.findById(winnerUserId).orElseThrow();
            winner.setGamesPlayed(winner.getGamesPlayed() + 1);
            winner.setGamesWon(winner.getGamesWon() + 1);
            userRepository.save(winner);
        }

        User loser = match.getPlayer1().getId().equals(winnerUserId) ? match.getPlayer2() : match.getPlayer1();
        loser.setGamesPlayed(loser.getGamesPlayed() + 1);
        userRepository.save(loser);
    }




    @Transactional
    public void applyPointSplit(Long matchId, Long userId) {
        pointSplitUsers.computeIfAbsent(matchId, k -> new HashSet<>()).add(userId);
        System.out.println("📉 POINT_SPLIT aktif: matchId=" + matchId + ", userId=" + userId);
    }

    public boolean isPointSplitActive(Long matchId, Long userId) {
        return pointSplitUsers.getOrDefault(matchId, Collections.emptySet()).contains(userId);
    }

    public void clearPointSplitFlag(Long matchId, Long userId) {
        pointSplitUsers.getOrDefault(matchId, Collections.emptySet()).remove(userId);
    }








    @Transactional
    public void applyLetterLoss(Long matchId, Long userId) {
        MatchState state = matchStateService.getState(matchId);
        Match match = state.getMatch();

        boolean isPlayer1 = match.getPlayer1().getId().equals(userId);

        List<String> playerTiles = isPlayer1
                ? matchStateService.parseList(state.getPlayer1TilesJson())
                : matchStateService.parseList(state.getPlayer2TilesJson());

        List<String> letterBag = isPlayer1
                ? matchStateService.parseList(state.getPlayer1LetterBagJson())
                : matchStateService.parseList(state.getPlayer2LetterBagJson());

        for (String letter : playerTiles) {
            if (!letter.isEmpty()) {
                letterBag.add(letter);
            }
        }

        Collections.shuffle(letterBag);
        List<String> newTiles = new ArrayList<>();
        for (int i = 0; i < 7 && !letterBag.isEmpty(); i++) {
            newTiles.add(letterBag.remove(0));
        }

        if (isPlayer1) {
            state.setPlayer1TilesJson(matchStateService.toJson(newTiles));
            state.setPlayer1LetterBagJson(matchStateService.toJson(letterBag));
        } else {
            state.setPlayer2TilesJson(matchStateService.toJson(newTiles));
            state.setPlayer2LetterBagJson(matchStateService.toJson(letterBag));
        }

        matchStateRepository.save(state);
        System.out.println("🧨 LETTER_LOSS uygulandı. Oyuncunun harfleri sıfırlandı ve yeniden dağıtıldı.");
    }




    @Transactional
    public void applyMultiplierBlock(Long matchId, Long userId) {
        System.out.println("🚫 MULTIPLIER_BLOCK uygulandı: Çarpanlar bu hamlede devre dışı");
    }


    @Transactional
    public void applyWordCancel(Long matchId, Long userId) {
        System.out.println("❌ WORD_CANCEL uygulandı: Bu hamledeki kelimeler iptal edildi.");
    }


    @Transactional
    public void applyRegionBlock(Long matchId, Long userId) {
        System.out.println("🧱 REGION_BLOCK uygulandı: Rakip oyuncunun alanı geçici olarak engellendi");
    }


    @Transactional
    public void applyLetterFreeze(Long matchId, Long userId) {
        System.out.println("🧊 LETTER_FREEZE uygulandı: Rakibin elindeki harfler donduruldu");
    }


    @Transactional
    public void applyExtraTurn(Long matchId, Long userId) {
        Match match = matchRepository.findById(matchId).orElseThrow();
        match.setCurrentTurnPlayer(userRepository.findById(userId).orElseThrow());
        matchRepository.save(match);
        System.out.println("🔁 EXTRA_TURN uygulandı: Sıra tekrar kullanıcıya geçti");
    }





}
