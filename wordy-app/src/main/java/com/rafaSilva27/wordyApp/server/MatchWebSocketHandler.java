package com.rafaSilva27.wordyApp.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rafaSilva27.wordyApp.dto.MovePayload;
import com.rafaSilva27.wordyApp.models.*;
import com.rafaSilva27.wordyApp.repository.MatchRepository;
import com.rafaSilva27.wordyApp.repository.MatchUserRepository;
import com.rafaSilva27.wordyApp.repository.UserRepository;
import com.rafaSilva27.wordyApp.service.MatchService;
import com.rafaSilva27.wordyApp.service.MatchStateService;
import com.rafaSilva27.wordyApp.service.WordValidatorService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final MatchUserRepository matchUserRepository;
    private final MatchService matchService;
    private final MatchStateService matchStateService;
    private final WordValidatorService wordValidatorService;


    private final Map<String, Queue<PlayerSession>> waitingPlayersMap = new HashMap<>();
    private final Map<WebSocketSession, String> playerDurationMap = new HashMap<>();

    private final Map<Long, List<PlayerSession>> activeMatches = new HashMap<>();
    Map<Long, Integer> userRemainingTilesMap = new HashMap<>();

    // matchId -> <tileIndex, MineType>
    private final Map<Long, Map<Integer, MineType>> activeMines = new HashMap<>();
    private final Map<Long, Map<Integer, RewardType>> activeRewards = new HashMap<>();



    public MatchWebSocketHandler(MatchRepository matchRepository, UserRepository userRepository, MatchUserRepository matchUserRepository, MatchService matchService, MatchStateService matchStateService, WordValidatorService wordValidatorService) {
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.matchUserRepository = matchUserRepository;
        this.matchService = matchService;
        this.matchStateService = matchStateService;
        this.wordValidatorService = wordValidatorService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        System.out.println("Yeni bağlantı kuruldu: " + session.getId());
    }

    private Map<Integer, MineType> generateRandomMines() {
        List<MineType> types = List.of(
                MineType.POINT_SPLIT, MineType.POINT_SPLIT, MineType.POINT_SPLIT, MineType.POINT_SPLIT, MineType.POINT_SPLIT,
                MineType.POINT_TRANSFER, MineType.POINT_TRANSFER, MineType.POINT_TRANSFER, MineType.POINT_TRANSFER,
                MineType.LETTER_LOSS, MineType.LETTER_LOSS, MineType.LETTER_LOSS,
                MineType.MULTIPLIER_BLOCK, MineType.MULTIPLIER_BLOCK,
                MineType.WORD_CANCEL, MineType.WORD_CANCEL
        );

        return assignRandomPositions(types, 225);
    }

    private Map<Integer, RewardType> generateRandomRewards() {
        List<RewardType> types = List.of(
                RewardType.REGION_BLOCK, RewardType.REGION_BLOCK,
                RewardType.LETTER_FREEZE, RewardType.LETTER_FREEZE, RewardType.LETTER_FREEZE,
                RewardType.EXTRA_TURN, RewardType.EXTRA_TURN
        );

        return assignRandomPositions(types, 225);
    }

    private <T> Map<Integer, T> assignRandomPositions(List<T> types, int maxTileCount) {
        Map<Integer, T> result = new HashMap<>();
        Random random = new Random();
        Set<Integer> usedIndexes = new HashSet<>();

        for (T type : types) {
            int index;
            do {
                index = random.nextInt(maxTileCount);
            } while (usedIndexes.contains(index));
            usedIndexes.add(index);
            result.put(index, type);
        }

        return result;
    }

    private int applyMineEffects(Long matchId, Long userId, Set<Integer> placedIndexes, int scoreDelta, AtomicReference<String> mineMessage) {
        Map<Integer, MineType> mines = activeMines.getOrDefault(matchId, new HashMap<>());


        for (Integer index : placedIndexes) {
            if (mines.containsKey(index)) {
                MineType type = mines.get(index);
                System.out.println(" Mayına basıldı! Index: " + index + " Tür: " + type);

                switch (type) {
                    case POINT_SPLIT -> {
                        int reduced = Math.round(scoreDelta * 0.3f);
                        System.out.println(" POINT_SPLIT uygulandı. Orijinal: " + scoreDelta + ", Yeni: " + reduced);
                        scoreDelta = reduced;
                        mineMessage.set(" Puan Bölünmesi Mayınına bastın! Puanının sadece %30'unu aldın.");
                    }
                    case POINT_TRANSFER -> {
                        System.out.println("🔁 POINT_TRANSFER uygulandı. Puan rakibe aktarılacak.");

                        MatchUser currentUser = matchUserRepository.findByMatchIdAndUserId(matchId, userId)
                                .orElseThrow(() -> new RuntimeException("MatchUser bulunamadı"));

                        MatchUser opponent = matchUserRepository.findByMatchId(matchId).stream()
                                .filter(mu -> !mu.getUser().getId().equals(userId))
                                .findFirst()
                                .orElseThrow(() -> new RuntimeException("Rakip bulunamadı"));

                        System.out.println(" Rakibin eski puanı: " + opponent.getScore());
                        System.out.println(" Eklenmek istenen puan: " + scoreDelta);
                        opponent.setScore(opponent.getScore() + scoreDelta);
                        System.out.println(" Yeni puan (kaydedilmeden önce): " + opponent.getScore());

                        matchUserRepository.save(opponent);
                        matchStateService.updatePartialScore(matchId, opponent.getUser().getId(), opponent.getScore());

                        System.out.println(" Rakibe aktarılan puan: " + scoreDelta);

                        scoreDelta = 0;

                        mineMessage.set("Puan Transfer Mayınına bastın! Puanın rakibe aktarıldı.");
                    }

                    case LETTER_LOSS -> {
                        matchService.applyLetterLoss(matchId, userId);
                    }
                    case MULTIPLIER_BLOCK -> matchService.applyMultiplierBlock(matchId, userId);
                    case WORD_CANCEL -> {
                        System.out.println(" WORD_CANCEL uygulandı. Puan iptal edildi.");
                        scoreDelta = 0;
                        mineMessage.set(" Kelime İptali Mayınına bastın! Harflerin sıfırlandı.");
                    }
                }

                mines.remove(index);
            }
        }
        return scoreDelta;

    }




    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
        String type = (String) payload.get("type");

        if ("matchRequest".equals(type)) {
            handleMatchRequest(session, payload);
        } else if ("move".equals(type)) {
            MovePayload movePayload = objectMapper.convertValue(payload, MovePayload.class);
            handleMove(session, movePayload);
        } else if ("joinMatch".equals(type)) {
            handleJoinMatch(session, payload);
        } else if ("getMatchState".equals(type)) {
            Long matchId = ((Number) payload.get("matchId")).longValue();
            Long userId = ((Number) payload.get("userId")).longValue();
            Map<String, Object> state = matchStateService.getStateAsMap(matchId, userId);
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(state)));
        }
        else {
            System.out.println("Bilinmeyen mesaj tipi: " + type);
        }
    }

    private void handleMatchRequest(WebSocketSession session, Map<String, Object> payload) throws Exception {
        Long userId = ((Number) payload.get("userId")).longValue();
        String duration = payload.get("duration").toString();

        PlayerSession playerSession = new PlayerSession(userId, session);
        Queue<PlayerSession> queue = waitingPlayersMap.computeIfAbsent(duration, k -> new LinkedList<>());
        queue.add(playerSession);
        playerDurationMap.put(session, duration);

        if (queue.size() >= 2) {
            PlayerSession p1 = queue.poll();
            PlayerSession p2 = queue.poll();
            User u1 = userRepository.findById(p1.getUserId()).orElseThrow();
            User u2 = userRepository.findById(p2.getUserId()).orElseThrow();

            Match match = new Match();
            match.setPlayer1(u1);
            match.setPlayer2(u2);
            match.setDurationInMinutes(parseDuration(duration));
            match.setGameType(parseGameType(duration));
            match.setMatchStartTime(LocalDateTime.now());
            match.setCurrentTurnPlayer(new Random().nextBoolean() ? u1 : u2);
            match.setActive(true);

            Match saved = matchRepository.save(match);

            Map<Integer, MineType> mines = generateRandomMines();
            mines.put(111, MineType.POINT_SPLIT); // 🔥 Rastgelelerin üzerine 111'e sabit ekleme
            mines.put(126, MineType.POINT_TRANSFER);
            mines.put(97, MineType.WORD_CANCEL);

            Map<Integer, RewardType> rewards = generateRandomRewards();

            activeMines.put(saved.getId(), mines);
            activeRewards.put(saved.getId(), rewards);


            for (User player : List.of(u1, u2)) {
                MatchUser mu = new MatchUser();
                mu.setMatch(saved);
                mu.setUser(player);
                mu.setScore(0);
                mu.setWinner(false);
                matchUserRepository.save(mu);
            }

            activeMatches.put(saved.getId(), new ArrayList<>(Arrays.asList(p1, p2)));



            List<String> fullBag = List.of(
                    "A","A","A","A","A","A","A","A","A","A","A","A",
                    "B","B","C","C","Ç","Ç","D","D",
                    "E","E","E","E","E","E","E","E",
                    "F","G","Ğ","H","I","I","I","I",
                    "İ","İ","İ","İ","İ","İ","İ",
                    "J","K","K","K","K","K","K","K",
                    "L","L","L","L","L","L","L",
                    "M","M","M","M","N","N","N","N","N",
                    "O","O","O","Ö","P","R","R","R","R","R","R",
                    "S","S","S","Ş","Ş","T","T","T","T","T",
                    "U","U","U","Ü","Ü","V","Y","Y","Z","Z","JOKER","JOKER"
            );

            List<String> player1Bag = new ArrayList<>(fullBag);
            List<String> player2Bag = new ArrayList<>(fullBag);

            List<String> player1Tiles = drawInitialTiles(player1Bag);
            List<String> player2Tiles = drawInitialTiles(player2Bag);

            matchStateService.initializeState(saved.getId(),     saved.getCurrentTurnPlayer().getId(),
                    player1Tiles, player2Tiles, player1Bag, player2Bag);


            Map<String, Object> msg1 = buildMatchMessage(saved, u2);
            Map<String, Object> msg2 = buildMatchMessage(saved, u1);

            p1.getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(msg1)));
            p2.getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(msg2)));
        }
    }

    private List<String> drawInitialTiles(List<String> bag) {
        List<String> tiles = new ArrayList<>();
        Random random = new Random();
        for (int i = 0; i < 7; i++) {
            if (bag.isEmpty()) break;
            int index = random.nextInt(bag.size());
            tiles.add(bag.get(index));
            bag.remove(index);
        }
        return tiles;
    }


    private Map<String, Object> buildMatchMessage(Match match, User opponent) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "matched");
        msg.put("matchId", match.getId());
        msg.put("opponentUsername", opponent.getUsername());
        msg.put("opponentUserId", opponent.getId());
        msg.put("durationInMinutes", match.getDurationInMinutes());
        msg.put("startingUserId", match.getCurrentTurnPlayer().getId());
        return msg;
    }

    private Set<Integer> getFullWordIndexes(List<Map<String, Object>> placedLetters, List<String> board) {

        while (board.size() < 225) {
            board.add("");
        }

        Set<Integer> indexes = placedLetters.stream()
                .map(p -> (Integer) p.get("index"))
                .collect(Collectors.toSet());

        Set<Integer> allIndexes = new HashSet<>(indexes);

        for (int index : indexes) {
            int row = index / 15;
            int col = index % 15;

            int c = col + 1;
            while (c < 15 && !board.get(row * 15 + c).isEmpty()) {
                allIndexes.add(row * 15 + c);
                c++;
            }

            c = col - 1;
            while (c >= 0 && !board.get(row * 15 + c).isEmpty()) {
                allIndexes.add(row * 15 + c);
                c--;
            }

            int r = row - 1;
            while (r >= 0 && !board.get(r * 15 + col).isEmpty()) {
                allIndexes.add(r * 15 + col);
                r--;
            }

            r = row + 1;
            while (r < 15 && !board.get(r * 15 + col).isEmpty()) {
                allIndexes.add(r * 15 + col);
                r++;
            }
        }

        return allIndexes;
    }

    private Map<String, List<Integer>> extractAllWords(List<String> board, Set<Integer> currentMoveIndexes) {


        while (board.size() < 225) {
            board.add("");
        }


        Map<String, List<Integer>> words = new HashMap<>();

        for (int index : currentMoveIndexes) {
            int row = index / 15;
            int col = index % 15;

            int startCol = col;
            while (startCol > 0 && !board.get(row * 15 + startCol - 1).isEmpty()) {
                startCol--;
            }
            StringBuilder horizontalWord = new StringBuilder();
            List<Integer> hIndexes = new ArrayList<>();
            int c = startCol;
            while (c < 15 && !board.get(row * 15 + c).isEmpty()) {
                horizontalWord.append(board.get(row * 15 + c));
                hIndexes.add(row * 15 + c);
                c++;
            }
            if (horizontalWord.length() > 1 && !words.containsKey(horizontalWord.toString())) {
                words.put(horizontalWord.toString(), hIndexes);
            }

            int startRow = row;
            while (startRow > 0 && !board.get((startRow - 1) * 15 + col).isEmpty()) {
                startRow--;
            }
            StringBuilder verticalWord = new StringBuilder();
            List<Integer> vIndexes = new ArrayList<>();
            int r = startRow;
            while (r < 15 && !board.get(r * 15 + col).isEmpty()) {
                verticalWord.append(board.get(r * 15 + col));
                vIndexes.add(r * 15 + col);
                r++;
            }
            if (verticalWord.length() > 1 && !words.containsKey(verticalWord.toString())) {
                words.put(verticalWord.toString(), vIndexes);
            }
        }

        return words;
    }

    private Set<Integer> getFullWordIndexesOnlyMainDirection(List<Map<String, Object>> placedLetters, List<String> board) {
        while (board.size() < 225) {
            board.add("");
        }

        Set<Integer> placedIndexes = placedLetters.stream()
                .map(p -> (Integer) p.get("index"))
                .collect(Collectors.toSet());

        Set<Integer> resultIndexes = new HashSet<>(placedIndexes);

        List<Integer> rows = placedIndexes.stream().map(i -> i / 15).distinct().toList();
        List<Integer> cols = placedIndexes.stream().map(i -> i % 15).distinct().toList();

        boolean isHorizontal = rows.size() == 1;
        boolean isVertical = cols.size() == 1;

        if (isHorizontal) {
            int row = rows.get(0);
            for (int col : cols) {
                int c = col + 1;
                while (c < 15 && !board.get(row * 15 + c).isEmpty()) {
                    resultIndexes.add(row * 15 + c);
                    c++;
                }
                c = col - 1;
                while (c >= 0 && !board.get(row * 15 + c).isEmpty()) {
                    resultIndexes.add(row * 15 + c);
                    c--;
                }
            }
        } else if (isVertical) {
            int col = cols.get(0);
            for (int row : rows) {
                int r = row + 1;
                while (r < 15 && !board.get(r * 15 + col).isEmpty()) {
                    resultIndexes.add(r * 15 + col);
                    r++;
                }
                r = row - 1;
                while (r >= 0 && !board.get(r * 15 + col).isEmpty()) {
                    resultIndexes.add(r * 15 + col);
                    r--;
                }
            }
        }

        return resultIndexes;
    }

    private void handleMove(WebSocketSession session, MovePayload payload) throws Exception {


        int scoreDelta = 0;
        int newScore = 0;
        AtomicReference<String> mineMessageRef = new AtomicReference<>("");


        boolean isValidMove = true;
        MatchState state = matchStateService.getState(payload.getMatchId());

        System.out.println("📦 Gelen payload: " + objectMapper.writeValueAsString(payload));

        Long matchId = payload.getMatchId();
        Long userId = payload.getUserId();

        System.out.println("▶️ Hamle alındı: MatchID = " + matchId + ", UserID = " + userId + ", isPass = " + payload.isPass());
        System.out.println("▶️ isSurrender = " + payload.isSurrender());


        List<PlayerSession> players = activeMatches.get(matchId);
        Long matchId1 = payload.getMatchId();
        Long userId1 = payload.getUserId();

        System.out.println("▶️ Hamle alındı: MatchID = " + matchId1 + ", UserID = " + userId1 + ", isPass = " + payload.isPass());
        System.out.println("▶️ isSurrender = " + payload.isSurrender());

        Optional<Match> matchOpt = matchRepository.findById(matchId1);
        if (matchOpt.isEmpty()) return;

        Match match = matchOpt.get();




        if (payload.isSurrender()) {

            if (players == null || players.isEmpty()) {
                System.out.println(" [SURRENDER] Oyuncu listesi boş. gameOver gönderilemiyor.");
                return;
            }

            List<MatchUser> allUsers = matchUserRepository.findByMatchId(matchId);

            MatchUser surrenderingUser = allUsers.stream()
                    .filter(mu -> mu.getUser().getId().equals(userId))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Surrender eden kullanıcı match_user tablosunda bulunamadı!"));

            MatchUser opponentUser = allUsers.stream()
                    .filter(mu -> !mu.getUser().getId().equals(userId))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Rakip kullanıcı match_user tablosunda bulunamadı!"));

            List<String> p1Tiles = matchStateService.parseList(state.getPlayer1TilesJson());
            List<String> p1Bag = matchStateService.parseList(state.getPlayer1LetterBagJson());
            int p1Remaining = countNonEmpty(p1Tiles) + countNonEmpty(p1Bag);

            List<String> p2Tiles = matchStateService.parseList(state.getPlayer2TilesJson());
            List<String> p2Bag = matchStateService.parseList(state.getPlayer2LetterBagJson());
            int p2Remaining = countNonEmpty(p2Tiles) + countNonEmpty(p2Bag);

            matchService.finalizeMatchWithScores(
                    matchId,
                    opponentUser.getUser().getId(),
                    surrenderingUser.getScore(),
                    opponentUser.getScore()
            );

            for (PlayerSession ps : players) {
                WebSocketSession ws = ps.getSession();
                if (ws != null && ws.isOpen()) {
                    boolean isSurrendering = ps.getUserId().equals(userId);
                    int myRemaining = isSurrendering
                            ? (userId.equals(match.getPlayer1().getId()) ? p1Remaining : p2Remaining)
                            : (userId.equals(match.getPlayer1().getId()) ? p2Remaining : p1Remaining);
                    int opponentRemaining = isSurrendering
                            ? (userId.equals(match.getPlayer1().getId()) ? p2Remaining : p1Remaining)
                            : (userId.equals(match.getPlayer1().getId()) ? p1Remaining : p2Remaining);

                    int myScore = ps.getUserId().equals(surrenderingUser.getUser().getId())
                            ? surrenderingUser.getScore()
                            : opponentUser.getScore();
                    int opponentScore = ps.getUserId().equals(surrenderingUser.getUser().getId())
                            ? opponentUser.getScore()
                            : surrenderingUser.getScore();

                    Map<String, Object> gameOverMessage = new HashMap<>();
                    gameOverMessage.put("type", "gameOver");
                    gameOverMessage.put("myScore", myScore);
                    gameOverMessage.put("opponentScore", opponentScore);
                    gameOverMessage.put("myRemainingTiles", myRemaining);
                    gameOverMessage.put("opponentRemainingTiles", opponentRemaining);
                    gameOverMessage.put("resultText", isSurrendering
                            ? "Oyunu teslim ettin!"
                            : "Rakip oyunu terk etti! ");

                    ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(gameOverMessage)));
                }
            }

            return;
        }




/*
        Optional<Match> matchOpt = matchRepository.findById(matchId);
        if (matchOpt.isEmpty()) return;

        Match match = matchOpt.get();
*/
        List<MatchUser> existingMatchUsers = matchUserRepository.findByMatchId(matchId);
        if (existingMatchUsers.size() < 2) {
            for (User player : List.of(match.getPlayer1(), match.getPlayer2())) {
                boolean exists = existingMatchUsers.stream().anyMatch(mu -> mu.getUser().getId().equals(player.getId()));
                if (!exists) {
                    MatchUser mu = new MatchUser();
                    mu.setMatch(match);
                    mu.setUser(player);
                    mu.setScore(0);
                    mu.setWinner(false);
                    matchUserRepository.save(mu);
                }
            }
        }


        if (payload.isTimeout()) {
            System.out.println(" Süre dolduğu için oyun bitiriliyor.");

            matchId = payload.getMatchId();
            Long loserId = payload.getUserId();

            match = matchRepository.findById(matchId).orElseThrow();
            state = matchStateService.getState(matchId);

            Long winnerId = match.getPlayer1().getId().equals(loserId)
                    ? match.getPlayer2().getId()
                    : match.getPlayer1().getId();

            MatchUser loserMU = matchUserRepository.findByMatchIdAndUserId(matchId, loserId).orElseThrow();
            MatchUser winnerMU = matchUserRepository.findByMatchIdAndUserId(matchId, winnerId).orElseThrow();

            int loserRemaining = countNonEmptyTiles(loserId, match, state);
            int winnerRemaining = countNonEmptyTiles(winnerId, match, state);

            matchService.finalizeMatchWithScores(matchId, winnerId, loserMU.getScore(), winnerMU.getScore());

            List<PlayerSession> players1 = activeMatches.get(matchId);
            if (players1 != null) {
                for (PlayerSession ps : players1) {
                    WebSocketSession ws = ps.getSession();
                    if (ws != null && ws.isOpen()) {
                        boolean isLoser = ps.getUserId().equals(loserId);
                        Map<String, Object> gameOverMessage = new HashMap<>();
                        gameOverMessage.put("type", "gameOver");
                        gameOverMessage.put("myScore", isLoser ? loserMU.getScore() : winnerMU.getScore());
                        gameOverMessage.put("opponentScore", isLoser ? winnerMU.getScore() : loserMU.getScore());
                        gameOverMessage.put("myRemainingTiles", isLoser ? loserRemaining : winnerRemaining);
                        gameOverMessage.put("opponentRemainingTiles", isLoser ? winnerRemaining : loserRemaining);
                        gameOverMessage.put("resultText", isLoser ? "Süren doldu, oyunu kaybettin!" : "Rakibin süresi doldu, kazandın! 🎉");

                        ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(gameOverMessage)));
                    }
                }
            }

            return;
        }


        System.out.println(" Önceki consecutivePassCount = " + match.getConsecutivePassCount());

        if (payload.isPass()) {

            match.setConsecutivePassCount(match.getConsecutivePassCount() + 1);
            match.setCurrentTurnPlayer(
                    match.getPlayer1().getId().equals(userId)
                            ? match.getPlayer2()
                            : match.getPlayer1()
            );
            matchRepository.save(match);
            userRemainingTilesMap.put(userId, payload.getRemainingTiles());

            for (PlayerSession ps : players) {
                if (!ps.getUserId().equals(userId)) {
                    WebSocketSession opponentSession = ps.getSession();
                    if (opponentSession != null && opponentSession.isOpen()) {
                        Map<String, Object> moveMessage = new HashMap<>();
                        moveMessage.put("type", "opponentMove");
                        moveMessage.put("placedLetters", List.of());
                        moveMessage.put("newTiles", List.of());
                        moveMessage.put("scoreDelta", 0);
                        moveMessage.put("isPass", true);
                        moveMessage.put("isSurrender", false);

                        MatchUser opponentUser = matchUserRepository.findByMatchIdAndUserId(matchId, ps.getUserId())
                                .orElseThrow(() -> new RuntimeException("Rakip MatchUser bulunamadı"));
                        moveMessage.put("opponentScore", opponentUser.getScore());

                        opponentSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(moveMessage)));
                    }
                }
            }

        }


        else {
            match.setConsecutivePassCount(0);
            matchRepository.save(match);

            System.out.println("🟡 TEMAS KONTROLÜ BAŞLIYOR...");
            List<Map<String, Object>> placed = payload.getPlacedLetters();

            placed = placed.stream()
                    .filter(p -> p.get("letter") != null && !((String) p.get("letter")).isEmpty())
                    .collect(Collectors.toList());


            List<String> board = matchStateService.parseList(matchStateService.getState(matchId).getBoardStateJson());

            List<String> tempBoard = new ArrayList<>(board);
            for (Map<String, Object> letter : placed) {
                int index = (int) letter.get("index");
                String value = (String) letter.get("letter");
                while (tempBoard.size() <= index) {
                    tempBoard.add("");
                }
                tempBoard.set(index, value);
            }



            Set<Integer> placedIndexes = placed.stream()
                    .map(p -> (Integer) p.get("index"))
                    .collect(Collectors.toSet());



            boolean hasContact = false;
            for (int index : placedIndexes) {
                int row = index / 15;
                int col = index % 15;

                int[] neighbors = {
                        (row > 0) ? (row - 1) * 15 + col : -1,
                        (row < 14) ? (row + 1) * 15 + col : -1,
                        (col > 0) ? row * 15 + (col - 1) : -1,
                        (col < 14) ? row * 15 + (col + 1) : -1
                };

                for (int neighbor : neighbors) {
                    if (neighbor >= 0 && !placedIndexes.contains(neighbor)) {
                        if (neighbor < board.size() && !board.get(neighbor).isEmpty()) {
                            hasContact = true;
                            break;
                        }
                    }
                }
                if (hasContact) break;
            }

            boolean isFirstMove = board.stream().allMatch(String::isEmpty);
            System.out.println("🔍 isFirstMove = " + isFirstMove);
            System.out.println("🔍 hasContact = " + hasContact);
            System.out.println("timeout = " + payload.isTimeout());

            if (!isFirstMove && !hasContact ) {
                System.out.println(" [TEMAS YOK] RETURN EDİLİYOR. SIRA DEĞİŞMİYOR.");
                for (PlayerSession ps : players) {
                    if (ps.getUserId().equals(userId)) {
                        WebSocketSession ws = ps.getSession();
                        if (ws != null && ws.isOpen()) {
                            Map<String, Object> rejectMessage = new HashMap<>();
                            rejectMessage.put("type", "moveRejected");
                            rejectMessage.put("reason", "Harfler mevcut harflere temas etmiyor.");

                            rejectMessage.put("boardState", matchStateService.parseList(matchStateService.getState(matchId).getBoardStateJson()));

                            ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(rejectMessage)));
                        }
                    }
                }
                return;
            }

            System.out.println(" TEMAS SAĞLANDI. Yerleşim kontrolüne geçiliyor...");







            Map<String, List<Integer>> formedWords = extractAllWords(tempBoard, placedIndexes); // bu fonksiyonu birazdan veriyorum

            boolean allWordsValid = formedWords.keySet().stream()
                    .allMatch(word -> wordValidatorService.isValid(word));

            if (!allWordsValid) {
                System.out.println(" Geçersiz kelime bulundu, hamle reddedildi.");
                for (PlayerSession ps : players) {
                    if (ps.getUserId().equals(userId)) {
                        WebSocketSession ws = ps.getSession();
                        if (ws != null && ws.isOpen()) {
                            Map<String, Object> rejectMessage = new HashMap<>();
                            rejectMessage.put("type", "moveRejected");
                            rejectMessage.put("reason", "Geçersiz kelime kullanıldı.");
                            ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(rejectMessage)));
                        }
                    }
                }
                return;
            }

// Ama doğruluk için, tahtadaki tüm harflerle beraber kontrol etmelisin
            //Set<Integer> wordIndexes = getFullWordIndexes(placed, tempBoard);

            Set<Integer> wordIndexes = getFullWordIndexesOnlyMainDirection(placed, tempBoard); // sadece yatay veya dikey genişlet

            List<Integer> rowList = wordIndexes.stream().map(i -> i / 15).collect(Collectors.toList());
            List<Integer> colList = wordIndexes.stream().map(i -> i % 15).collect(Collectors.toList());

            boolean sameRow = rowList.stream().distinct().count() == 1;
            boolean sameCol = colList.stream().distinct().count() == 1;
            boolean singleTile = placedIndexes.size() == 1;


            System.out.println(" sameRow = " + sameRow + ", sameCol = " + sameCol);

            boolean diagonal = false;
            if (!sameRow && !sameCol) {
                diagonal = true;
                int firstRow = rowList.get(0);
                int firstCol = colList.get(0);
                for (int i = 0; i < rowList.size(); i++) {
                    if (Math.abs(rowList.get(i) - firstRow) != Math.abs(colList.get(i) - firstCol)) {
                        diagonal = false;
                        break;
                    }
                }
            }
            System.out.println("🧾 diagonal = " + diagonal);

            if (!(sameRow || sameCol || diagonal || singleTile)) {
                System.out.println(" [HATALI DİZİLİM] RETURN EDİLİYOR. SIRA DEĞİŞMİYOR.");
                for (PlayerSession ps : players) {
                    if (ps.getUserId().equals(userId)) {
                        WebSocketSession ws = ps.getSession();
                        if (ws != null && ws.isOpen()) {
                            Map<String, Object> rejectMessage = new HashMap<>();
                            rejectMessage.put("type", "moveRejected");
                            rejectMessage.put("reason", "Harfler düz bir hat üzerinde değil (yatay/dikey/çapraz).");
                            ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(rejectMessage)));
                        }
                    }
                }
                return;
            }

            System.out.println("[GEÇERLİ HAMLE] Sıra birazdan değiştirilecek.");


            for (PlayerSession ps : players) {
                    WebSocketSession ws = ps.getSession();
                    if (ws != null && ws.isOpen()) {
                        Map<String, Object> moveAccepted = new HashMap<>();
                        moveAccepted.put("type", "moveAccepted");
                        moveAccepted.put("placedLetters", payload.getPlacedLetters());
                        moveAccepted.put("scoreDelta", scoreDelta);
                        moveAccepted.put("userId", userId);
                        moveAccepted.put("totalScore", newScore);
                        MatchUser opponentMU = matchUserRepository.findByMatchId(matchId).stream()
                                .filter(mu -> !mu.getUser().getId().equals(userId))
                                .findFirst()
                                .orElseThrow(() -> new RuntimeException("Rakip MatchUser bulunamadı"));
                        moveAccepted.put("opponentTotalScore", opponentMU.getScore()); //

                        String mineMessage = mineMessageRef.get();
                        if (!mineMessage.isEmpty()) {
                            moveAccepted.put("mineMessage", mineMessage);
                        }






                        ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(moveAccepted)));
                    }

            }

            MatchUser mu = matchUserRepository.findByMatchIdAndUserId(matchId, userId)
                    .orElseThrow(() -> new RuntimeException("MatchUser kaydı bulunamadı"));
          //  mu.setScore(payload.getTotalScore());

             scoreDelta = payload.getTotalScore();

           // scoreDelta = applyMineEffects(matchId, userId, placedIndexes, scoreDelta);

            scoreDelta = applyMineEffects(matchId, userId, placedIndexes, scoreDelta, mineMessageRef);




            int currentScore = mu.getScore();
             newScore = currentScore + scoreDelta;
            mu.setScore(newScore);
            matchUserRepository.save(mu);


        }

        System.out.println("🔁 Yeni consecutivePassCount = " + match.getConsecutivePassCount());

        userRemainingTilesMap.put(userId, payload.getRemainingTiles());


        if (match.getConsecutivePassCount() >= 2) {


      //      MatchState state = matchStateService.getState(matchId);

            int p1Score = 0;
            int p2Score = 0;
            for (MatchUser mu : matchUserRepository.findByMatchId(matchId)) {
                if (mu.getUser().getId().equals(match.getPlayer1().getId())) {
                    p1Score = mu.getScore();
                } else if (mu.getUser().getId().equals(match.getPlayer2().getId())) {
                    p2Score = mu.getScore();
                }
            }

            User winner = null;
            String resultText;
            if (p1Score > p2Score) {
                winner = match.getPlayer1();
                resultText = winner.getUsername() + " oyunu kazandı (2 pas)";
            } else if (p2Score > p1Score) {
                winner = match.getPlayer2();
                resultText = winner.getUsername() + " oyunu kazandı (2 pas)";
            } else {
                resultText = "Oyun berabere bitti (2 pas)";
            }

            matchService.finalizeMatchWithScores(matchId, winner != null ? winner.getId() : null, p1Score, p2Score);

          /*  for (PlayerSession ps : players) {
                userRemainingTilesMap.putIfAbsent(ps.getUserId(), 100); // Eğer daha önce kalan harf bilgisi yoksa 100 kabul et
            } */

            List<String> p1Tiles = matchStateService.parseList(state.getPlayer1TilesJson());
            List<String> p1Bag = matchStateService.parseList(state.getPlayer1LetterBagJson());
            int p1Remaining = countNonEmpty(p1Tiles) + countNonEmpty(p1Bag);

            List<String> p2Tiles = matchStateService.parseList(state.getPlayer2TilesJson());
            List<String> p2Bag = matchStateService.parseList(state.getPlayer2LetterBagJson());
            int p2Remaining = countNonEmpty(p2Tiles) + countNonEmpty(p2Bag);

            System.out.println("Player1 remaining tiles: " + p1Remaining);
            System.out.println("Player2 remaining tiles: " + p2Remaining);


            for (PlayerSession ps : players) {
                WebSocketSession ws = ps.getSession();
                if (ws != null && ws.isOpen()) {

                    int myScore = ps.getUserId().equals(match.getPlayer1().getId()) ? p1Score : p2Score;
                    int opponentScore = ps.getUserId().equals(match.getPlayer1().getId()) ? p2Score : p1Score;

                    int myRemaining = ps.getUserId().equals(match.getPlayer1().getId()) ? p1Remaining : p2Remaining;
                    int opponentRemaining = ps.getUserId().equals(match.getPlayer1().getId()) ? p2Remaining : p1Remaining;





                    Map<String, Object> gameOverMessage = new HashMap<>();
                    gameOverMessage.put("type", "gameOver");
                    gameOverMessage.put("myScore", ps.getUserId().equals(match.getPlayer1().getId()) ? p1Score : p2Score);
                    gameOverMessage.put("opponentScore", ps.getUserId().equals(match.getPlayer1().getId()) ? p2Score : p1Score);
                    gameOverMessage.put("myRemainingTiles", myRemaining);
                    gameOverMessage.put("opponentRemainingTiles", opponentRemaining);
                    gameOverMessage.put("resultText", resultText);
                    ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(gameOverMessage)));
                }
            }
            return;
        }


        if (!payload.isPass() && isValidMove) {
            match.setCurrentTurnPlayer(
                    match.getPlayer1().getId().equals(userId)
                            ? match.getPlayer2()
                            : match.getPlayer1()
            );

           // MatchState state = matchStateService.getState(matchId);

            List<String> newTiles = payload.getNewTiles();



            List<String> updatedBag = payload.getLetterBag();
            List<Map<String, Object>> placed = payload.getPlacedLetters();

            List<String> updatedBoard = matchStateService.parseList(state.getBoardStateJson());
            for (Map<String, Object> letterInfo : placed) {
                int index = (int) letterInfo.get("index");
                String letter = (String) letterInfo.get("letter");
                while (updatedBoard.size() <= index) {
                    updatedBoard.add("");
                }
                updatedBoard.set(index, letter);
            }

            System.out.println(" [DEBUG] Güncelleme işlemi başlatılıyor:");
            System.out.println("UserID: " + userId);
            System.out.println("New playerTiles (eldeki harfler): " + payload.getPlayerTiles());
            System.out.println("New letterBag (torba): " + updatedBag);
            System.out.println("New totalScore: " + newScore);
            System.out.println("Updated board: " + updatedBoard);

            matchStateService.updateFullState(
                    matchId,
                    userId,
                    payload.getPlayerTiles(),
                    updatedBag,
                    //payload.getTotalScore(),
                    newScore,
                    updatedBoard
            );

            matchRepository.save(match);

            for (PlayerSession ps : players) {
                if (ps.getUserId().equals(userId)) {
                    WebSocketSession ws = ps.getSession();
                    if (ws != null && ws.isOpen()) {
                        Map<String, Object> moveAccepted = new HashMap<>();
                        moveAccepted.put("type", "moveAccepted");
                        moveAccepted.put("placedLetters", payload.getPlacedLetters());
                        moveAccepted.put("boardState", updatedBoard);
                        moveAccepted.put("userId", userId);
                        MatchUser currentMU = matchUserRepository.findByMatchIdAndUserId(matchId, userId)
                                .orElseThrow();
                        moveAccepted.put("totalScore", currentMU.getScore());

                        MatchUser opponentMU = matchUserRepository.findByMatchId(matchId).stream()
                                .filter(mu -> !mu.getUser().getId().equals(userId))
                                .findFirst().orElseThrow();
                        moveAccepted.put("opponentTotalScore", opponentMU.getScore());


                        moveAccepted.put("scoreDelta", scoreDelta);
                        String mineMessage = mineMessageRef.get();
                        if (!mineMessage.isEmpty()) {
                            moveAccepted.put("mineMessage", mineMessage);
                        }

                        ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(moveAccepted)));
                    }
                }
            }

            for (PlayerSession ps : players) {
                if (!ps.getUserId().equals(userId)) {
                    WebSocketSession opponentSession = ps.getSession();
                    if (opponentSession != null && opponentSession.isOpen()) {
                        Map<String, Object> moveMessage = new HashMap<>();
                        moveMessage.put("type", "opponentMove");
                        moveMessage.put("placedLetters", payload.getPlacedLetters());
                        moveMessage.put("newTiles", payload.getNewTiles());
                        moveMessage.put("scoreDelta", scoreDelta);

                        MatchUser opponentUser = matchUserRepository.findByMatchIdAndUserId(matchId, ps.getUserId())
                                .orElseThrow(() -> new RuntimeException("Rakip MatchUser bulunamadı"));
                        moveMessage.put("opponentTotalScore", opponentUser.getScore());
                        moveMessage.put("isPass", payload.isPass());
                        moveMessage.put("isSurrender", payload.isSurrender());
                        opponentSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(moveMessage)));
                    }
                }
            }
        }

        if (payload.isTimeout()) {
            boolean isTimeout = (boolean) ((Map<?, ?>) payload).get("isTimeout");
            if (isTimeout) {
                System.out.println(" Süre dolumu WebSocket ile bildirildi");

                 matchId = payload.getMatchId();
                Long loserId = payload.getUserId();

                 match = matchRepository.findById(matchId).orElseThrow();
                 state = matchStateService.getState(matchId);

                Long winnerId = match.getPlayer1().getId().equals(loserId)
                        ? match.getPlayer2().getId()
                        : match.getPlayer1().getId();

                MatchUser loserMU = matchUserRepository.findByMatchIdAndUserId(matchId, loserId).orElseThrow();
                MatchUser winnerMU = matchUserRepository.findByMatchIdAndUserId(matchId, winnerId).orElseThrow();

                int loserRemaining = countNonEmptyTiles(loserId, match, state);
                int winnerRemaining = countNonEmptyTiles(winnerId, match, state);

                matchService.finalizeMatchWithScores(matchId, winnerId, loserMU.getScore(), winnerMU.getScore());

                List<PlayerSession> players1 = activeMatches.get(matchId);
                if (players1 != null) {
                    for (PlayerSession ps : players) {
                        WebSocketSession ws = ps.getSession();
                        if (ws != null && ws.isOpen()) {
                            boolean isLoser = ps.getUserId().equals(loserId);

                            Map<String, Object> gameOverMessage = new HashMap<>();
                            gameOverMessage.put("type", "gameOver");
                            gameOverMessage.put("myScore", isLoser ? loserMU.getScore() : winnerMU.getScore());
                            gameOverMessage.put("opponentScore", isLoser ? winnerMU.getScore() : loserMU.getScore());
                            gameOverMessage.put("myRemainingTiles", isLoser ? loserRemaining : winnerRemaining);
                            gameOverMessage.put("opponentRemainingTiles", isLoser ? winnerRemaining : loserRemaining);
                            gameOverMessage.put("resultText", isLoser
                                    ? "Süren doldu, oyunu kaybettin!"
                                    : "Rakibin süresi doldu, kazandın! ");

                            ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(gameOverMessage)));
                        }
                    }
                }
                return;
            }
        }


        if (payload.isSurrender()) {

            if (players == null || players.isEmpty()) {
                System.out.println(" [SURRENDER] Oyuncu listesi boş. gameOver gönderilemiyor.");
                return;
            }

            MatchUser surrenderingUser = matchUserRepository.findByMatchIdAndUserId(matchId, userId).orElseThrow();
            MatchUser opponentUser = matchUserRepository.findByMatchIdAndUserId(
                    matchId,
                    match.getPlayer1().getId().equals(userId) ? match.getPlayer2().getId() : match.getPlayer1().getId()
            ).orElseThrow();

            List<String> p1Tiles = matchStateService.parseList(state.getPlayer1TilesJson());
            List<String> p1Bag = matchStateService.parseList(state.getPlayer1LetterBagJson());
            int p1Remaining = countNonEmpty(p1Tiles) + countNonEmpty(p1Bag);

            List<String> p2Tiles = matchStateService.parseList(state.getPlayer2TilesJson());
            List<String> p2Bag = matchStateService.parseList(state.getPlayer2LetterBagJson());
            int p2Remaining = countNonEmpty(p2Tiles) + countNonEmpty(p2Bag);

            matchService.finalizeMatchWithScores(matchId, opponentUser.getUser().getId(), surrenderingUser.getScore(), opponentUser.getScore());

            for (PlayerSession ps : players) {
                WebSocketSession ws = ps.getSession();
                if (ws != null && ws.isOpen()) {
                    Map<String, Object> gameOverMessage = new HashMap<>();
                    gameOverMessage.put("type", "gameOver");
                    boolean isSurrendering = ps.getUserId().equals(userId);
                    int myRemaining = isSurrendering ? (userId.equals(match.getPlayer1().getId()) ? p1Remaining : p2Remaining)
                            : (userId.equals(match.getPlayer1().getId()) ? p2Remaining : p1Remaining);
                    int opponentRemaining = isSurrendering ? (userId.equals(match.getPlayer1().getId()) ? p2Remaining : p1Remaining)
                            : (userId.equals(match.getPlayer1().getId()) ? p1Remaining : p2Remaining);

                    gameOverMessage.put("myScore", ps.getUserId().equals(userId) ? surrenderingUser.getScore() : opponentUser.getScore());
                    gameOverMessage.put("opponentScore", ps.getUserId().equals(userId) ? opponentUser.getScore() : surrenderingUser.getScore());
                    gameOverMessage.put("myRemainingTiles", myRemaining);
                    gameOverMessage.put("opponentRemainingTiles", opponentRemaining);
                    gameOverMessage.put("resultText", ps.getUserId().equals(userId)
                            ? "Oyunu teslim ettin!"
                            : "Rakip oyunu terk etti! ");

                    ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(gameOverMessage)));
                }
            }

            return;
        }

    }




    private int countNonEmptyTiles(Long userId, Match match, MatchState state) {
        if (match.getPlayer1().getId().equals(userId)) {
            return countNonEmpty(matchStateService.parseList(state.getPlayer1TilesJson()))
                    + countNonEmpty(matchStateService.parseList(state.getPlayer1LetterBagJson()));
        } else {
            return countNonEmpty(matchStateService.parseList(state.getPlayer2TilesJson()))
                    + countNonEmpty(matchStateService.parseList(state.getPlayer2LetterBagJson()));
        }
    }
    
    private int countNonEmpty(List<String> list) {
        int count = 0;
        for (String s : list) {
            if (s != null && !s.trim().isEmpty()) count++;
        }
        return count;
    }
    
    private void handleJoinMatch(WebSocketSession session, Map<String, Object> payload) {
        Long matchId = ((Number) payload.get("matchId")).longValue();
        Long userId = ((Number) payload.get("userId")).longValue();

        PlayerSession playerSession = new PlayerSession(userId, session);
        activeMatches.computeIfAbsent(matchId, k -> new ArrayList<>()).add(playerSession);
    }

    private int parseDuration(String duration) {
        return switch (duration) {
            case "2 Dakika" -> 2;
            case "5 Dakika" -> 5;
            case "12 Saat" -> 720;
            case "24 Saat" -> 1440;
            default -> 2;
        };
    }

    private GameType parseGameType(String duration) {
        return switch (duration) {
            case "2 Dakika" -> GameType.FAST_GAME_2_MINUTES;
            case "5 Dakika" -> GameType.FAST_GAME_5_MINUTES;
            case "12 Saat" -> GameType.EXTENDED_GAME_12_HOURS;
            case "24 Saat" -> GameType.EXTENDED_GAME_24_HOURS;
            default -> GameType.FAST_GAME_2_MINUTES;
        };
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String duration = playerDurationMap.remove(session);
        if (duration != null) {
            Queue<PlayerSession> queue = waitingPlayersMap.get(duration);
            if (queue != null) {
                queue.removeIf(p -> p.getSession().equals(session));
            }
        }
    }
}
