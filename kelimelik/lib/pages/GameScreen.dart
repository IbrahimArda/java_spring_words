import 'dart:convert';
import 'dart:math';
import 'package:flutter/material.dart';
import 'package:web_socket_channel/web_socket_channel.dart';
import 'dart:async';

import '../services/GameService.dart';
import '../services/WordValidatorService.dart';
import 'GameOverScreen.dart';


enum CellType {
  normal,
  doubleLetter,
  tripleLetter,
  doubleWord,
  tripleWord,
}

class GameScreen extends StatefulWidget {

   final int selectedDurationInSeconds;
   final int matchId;
   final String opponentUsername;
   final int opponentUserId;
   final int myUserId;
   final int startingUserId;


   const GameScreen({required this.selectedDurationInSeconds, required this.matchId, required this.opponentUsername, required this.opponentUserId, required this.myUserId, required this.startingUserId, Key? key}) : super(key: key);

  @override
  _GameScreenState createState() => _GameScreenState();
}

class _GameScreenState extends State<GameScreen> {
  final List<CellType> board = List.generate(225, (index) => CellType.normal);
  List<String> playerTiles = [];
  List<String> letterBag = [];
  Map<String, int> letterPoints = {};
  List<String> placedLetters = List.generate(225, (index) => '');

  Timer? turnTimer;
  int timeLeft = 0;


  String? selectedTile;
  int? selectedTileIndex;

  String myUsername = "Sen";
  int myScore = 0;

  late String opponentUsername;

  int opponentScore = 0;

  bool isFirstMove = true;

  bool isMyTurn = true;

  late int selectedDuration;


 // List<String> validWords = ["ME", "OA", "KN", "YA", "FL", "AL", "VE","AK","AC","SL","ÇL","PS","ZI","IS"];
  List<int> currentMoveIndexes = [];

  List<bool> isJoker = List.generate(225, (index) => false);

  late WebSocketChannel channel;

  List<Color?> cellHighlightColors = List.generate(225, (_) => null);




  @override
  void initState() {
    super.initState();
    selectedDuration = widget.selectedDurationInSeconds;
    _initializeBoard();
    _initializeLetterBag();
    opponentUsername = widget.opponentUsername;
    _drawInitialTiles();
    isMyTurn = (widget.myUserId == widget.startingUserId);
    startTurnTimer(isFirst: isMyTurn);


    channel = WebSocketChannel.connect(
      Uri.parse('ws://10.0.2.2:8080/match'),
    );

    channel = WebSocketChannel.connect(
      Uri.parse('ws://10.0.2.2:8080/match'),
    );

    channel.sink.add(jsonEncode({
      "type": "joinMatch",
      "matchId": widget.matchId,
      "userId": widget.myUserId,
    }));

    channel.sink.add(jsonEncode({
      "type": "getMatchState",
      "matchId": widget.matchId,
      "userId": widget.myUserId,
    }));



    channel.stream.listen((message) {
      print('Gelen WebSocket Mesajı: $message');

      final decodedMessage = jsonDecode(message);

      if (decodedMessage['type'] == 'opponentMove') {
        _handleOpponentMove(decodedMessage);
      }

      if (decodedMessage['type'] == 'gameOver') {
        Navigator.of(context).pushReplacement(
          MaterialPageRoute(
            builder: (context) =>
                GameOverScreen(
                  myScore: decodedMessage['myScore'],
                  opponentScore: decodedMessage['opponentScore'],
                  myRemainingTiles: decodedMessage['myRemainingTiles'],
                  opponentRemainingTiles: decodedMessage['opponentRemainingTiles'],
                  resultText: decodedMessage['resultText'],
                ),
          ),
        );
      }

      if (decodedMessage['type'] == 'matchState') {
        print("🔥 Gelen skorlar: score=${decodedMessage['score']}, opponentScore=${decodedMessage['opponentScore']}");

        if (decodedMessage["status"] == "not_ready") {
          print("⏳ MatchState henüz hazır değil");
          return;
        }

        List<dynamic> tiles = decodedMessage['playerTiles'] ?? [];
        List<dynamic> bag = decodedMessage['letterBag'] ?? [];
        List<dynamic> board = decodedMessage['boardState'] ?? [];

        List<String> safeBoard = List<String>.from(board);

        while (safeBoard.length < 225) {
          safeBoard.add('');
        }

        setState(() {
          playerTiles = List<String>.from(tiles);
          letterBag = List<String>.from(bag);
          placedLetters = safeBoard;
          myScore = decodedMessage['score'] ?? 0;
          opponentScore = decodedMessage['opponentScore'] ?? 0;
        });

        print("♻️ Oyuncu harfleri, skor ve tahta durumu yüklendi.");
      }

      if (decodedMessage['type'] == 'moveRejected') {
        print("❗ moveRejected alındı: ${decodedMessage['reason']}");

        _resetFailedMove();

        channel.sink.add(jsonEncode({
          "type": "getMatchState",
          "matchId": widget.matchId,
          "userId": widget.myUserId,
        }));

        setState(() {
          isMyTurn = true;
        });

        startTurnTimer();
      }



      if (decodedMessage['type'] == 'moveAccepted') {
        print("✅ moveAccepted alındı: yeşil efekt gösteriliyor.");

        List<dynamic> placedLettersData = decodedMessage['placedLetters'];
        List<dynamic> boardRaw = decodedMessage['boardState'] ?? [];
        List<String> boardState = List<String>.from(boardRaw);
        while (boardState.length < 225) {
          boardState.add('');
        }

        int delta = (decodedMessage['scoreDelta'] ?? 0).toInt();

        setState(() {
          placedLetters = boardState;
          cellHighlightColors = List.generate(225, (_) => null);

          for (var letterData in placedLettersData) {
            int index = letterData['index'];
            cellHighlightColors[index] = Colors.greenAccent;
          }

          if (decodedMessage['userId'] == widget.myUserId) {
            myScore = (decodedMessage['totalScore'] ?? 0).toInt();
            opponentScore = (decodedMessage['opponentTotalScore'] ?? opponentScore).toInt();

          } else {
            opponentScore = (decodedMessage['totalScore'] ?? 0).toInt();
          }

        });

        if (decodedMessage.containsKey('mineMessage') && decodedMessage['mineMessage'] != null && decodedMessage['mineMessage'].toString().isNotEmpty) {
          showDialog(
            context: context,
            builder: (context) => AlertDialog(
              title: Text("💣 Dikkat!"),
              content: Text(decodedMessage['mineMessage']),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(context).pop(),
                  child: Text("Tamam"),
                )
              ],
            ),
          );
        }


        Future.delayed(Duration(seconds: 2), () {
          setState(() {
            cellHighlightColors = List.generate(225, (_) => null);
          });
        });
      }

    });
  }

  List<String> getUpdatedPlayerTilesAfterMove(
      List<String> currentTiles,
      List<Map<String, dynamic>> placedLettersData,
      List<String> newTiles
      ) {
    List<String> updatedTiles = List<String>.from(currentTiles);

    for (var placed in placedLettersData) {
      String letter = placed['letter'];
      int indexToRemove = updatedTiles.indexOf(letter);
      if (indexToRemove != -1) {
        updatedTiles[indexToRemove] = '';
      }
    }

    int newTileIndex = 0;
    for (int i = 0; i < updatedTiles.length && newTileIndex < newTiles.length; i++) {
      if (updatedTiles[i] == '') {
        updatedTiles[i] = newTiles[newTileIndex];
        newTileIndex++;
      }
    }

    return updatedTiles;
  }

/*
  void _handleOpponentMove(Map<String, dynamic> moveData) {
    List<dynamic> placedLettersData = moveData['placedLetters'];
    int scoreDelta = moveData['scoreDelta'];
    bool isPass = moveData['isPass'] ?? false;
    bool isSurrender = moveData['isSurrender'] ?? false;

    if (isSurrender) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Rakip oyunu terk etti! Kazandın! 🎉")),
      );
      return;
    }

    setState(() {


      for (var letterData in placedLettersData) {
        int index = letterData['index'];
        String letter = letterData['letter'];
        placedLetters[index] = letter;

      }


      if (!isPass && !isSurrender) {
        opponentScore += scoreDelta;
      }


      isMyTurn = true;
      startTurnTimer();
    });



    if (isPass) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Rakip pas geçti! Sıra sende.")),
      );
    } else {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Rakip hamlesini yaptı! Sıra sende.")),
      );
    }

    isMyTurn = true;
    startTurnTimer();

    channel.sink.add(jsonEncode({
      "type": "getMatchState",
      "matchId": widget.matchId,
      "userId": widget.myUserId,
    }));

  } */

  void _handleOpponentMove(Map<String, dynamic> moveData) {
    List<dynamic> placedLettersData = moveData['placedLetters'];
    int scoreDelta = moveData['scoreDelta'];
    int? opponentTotalScore = moveData['opponentTotalScore'];
    bool isPass = moveData['isPass'] ?? false;
    bool isSurrender = moveData['isSurrender'] ?? false;

    if (isSurrender) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Rakip oyunu terk etti! Kazandın! 🎉")),
      );
      return;
    }

    setState(() {
      for (var letterData in placedLettersData) {
        int index = letterData['index'];
        String letter = letterData['letter'];
        placedLetters[index] = letter;
      }

      if (opponentTotalScore != null) {
        opponentScore = opponentTotalScore;
      }

      isMyTurn = true;
      startTurnTimer();
    });

    if (isPass) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Rakip pas geçti! Sıra sende.")),
      );
    } else {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Rakip hamlesini yaptı! Sıra sende.")),
      );
    }


    channel.sink.add(jsonEncode({
      "type": "getMatchState",
      "matchId": widget.matchId,
      "userId": widget.myUserId,
    }));
  }


  void sendMoveToServer({
    required List<Map<String, dynamic>> placedLetters,
    required List<String> newTiles,
    required int scoreDelta,
    bool isPass = false,
    bool isSurrender = false,
    bool isTimeout = false,
  }) {
    final remainingCount = playerTiles.where((tile) => tile.isNotEmpty).length + letterBag.length;

    List<String> updatedPlayerTiles = getUpdatedPlayerTilesAfterMove(playerTiles, placedLetters, newTiles);


    final moveMessage = {
      "type": "move",
      "matchId": widget.matchId,
      "userId": widget.myUserId,
      "placedLetters": placedLetters,
      "newTiles": newTiles,
      "playerTiles": updatedPlayerTiles,
      "letterBag": letterBag,
      "scoreDelta": scoreDelta,
      "totalScore": myScore,
      "isPass": isPass,
      "isSurrender": isSurrender,
      "remainingTiles": playerTiles.where((tile) => tile.isNotEmpty).length + letterBag.length,
      "isTimeout": isTimeout

    };

    print("📤 Gönderilen Move Mesajı: ${jsonEncode(moveMessage)}");
    channel.sink.add(jsonEncode(moveMessage));
  }

  @override
  void dispose() {
    channel.sink.close();
    turnTimer?.cancel();
    super.dispose();
  }


  void _initializeBoard() {
    List<int> tripleWordTiles = [0, 7, 14, 105, 119, 210, 217, 224];
    for (var index in tripleWordTiles) {
      board[index] = CellType.tripleWord;
    }

    List<int> doubleWordTiles = [16, 28, 32, 42, 48, 56, 64, 70, 84, 91, 105, 112, 128, 140, 168, 180, 192, 196, 208];
    for (var index in doubleWordTiles) {
      board[index] = CellType.doubleWord;
    }

    List<int> doubleLetterTiles = [3, 11, 36, 38, 45, 52, 92, 96, 98, 102, 108, 116, 122, 126];
    for (var index in doubleLetterTiles) {
      board[index] = CellType.doubleLetter;
    }

    List<int> tripleLetterTiles = [20, 24, 76, 80, 84, 88, 136, 140, 144, 148, 168, 172, 176, 180];
    for (var index in tripleLetterTiles) {
      board[index] = CellType.tripleLetter;
    }
  }

  void _initializeLetterBag() {
    letterBag = [
      for (int i = 0; i < 12; i++) 'A',
      for (int i = 0; i < 2; i++) 'B',
      for (int i = 0; i < 2; i++) 'C',
      for (int i = 0; i < 2; i++) 'Ç',
      for (int i = 0; i < 2; i++) 'D',
      for (int i = 0; i < 8; i++) 'E',
      for (int i = 0; i < 1; i++) 'F',
      for (int i = 0; i < 1; i++) 'G',
      for (int i = 0; i < 1; i++) 'Ğ',
      for (int i = 0; i < 1; i++) 'H',
      for (int i = 0; i < 4; i++) 'I',
      for (int i = 0; i < 7; i++) 'İ',
      for (int i = 0; i < 1; i++) 'J',
      for (int i = 0; i < 7; i++) 'K',
      for (int i = 0; i < 7; i++) 'L',
      for (int i = 0; i < 4; i++) 'M',
      for (int i = 0; i < 5; i++) 'N',
      for (int i = 0; i < 3; i++) 'O',
      for (int i = 0; i < 1; i++) 'Ö',
      for (int i = 0; i < 1; i++) 'P',
      for (int i = 0; i < 6; i++) 'R',
      for (int i = 0; i < 3; i++) 'S',
      for (int i = 0; i < 2; i++) 'Ş',
      for (int i = 0; i < 5; i++) 'T',
      for (int i = 0; i < 3; i++) 'U',
      for (int i = 0; i < 2; i++) 'Ü',
      for (int i = 0; i < 1; i++) 'V',
      for (int i = 0; i < 2; i++) 'Y',
      for (int i = 0; i < 2; i++) 'Z',
      for (int i = 0; i < 2; i++) 'JOKER',
    ];

    letterPoints = {
      'A': 1, 'B': 3, 'C': 4, 'Ç': 4, 'D': 3, 'E': 1, 'F': 7, 'G': 5, 'Ğ': 8, 'H': 5,
      'I': 2, 'İ': 1, 'J': 10, 'K': 1, 'L': 1, 'M': 2, 'N': 1, 'O': 2, 'Ö': 7, 'P': 5,
      'R': 1, 'S': 2, 'Ş': 4, 'T': 1, 'U': 2, 'Ü': 3, 'V': 7, 'Y': 3, 'Z': 4, 'JOKER': 0,
    };
  }

  Future<String?> showJokerSelectionDialog(BuildContext context) async {
    List<String> letters = [
      'A', 'B', 'C', 'Ç', 'D', 'E', 'F', 'G', 'Ğ', 'H', 'I', 'İ',
      'J', 'K', 'L', 'M', 'N', 'O', 'Ö', 'P', 'R', 'S', 'Ş', 'T',
      'U', 'Ü', 'V', 'Y', 'Z'
    ];

    return showDialog<String>(
      context: context,
      builder: (context) {
        return AlertDialog(
          title: Text('Joker için bir harf seç'),
          content: SizedBox(
            width: double.maxFinite,
            height: 300,
            child: GridView.count(
              crossAxisCount: 6,
              mainAxisSpacing: 8,
              crossAxisSpacing: 8,
              children: letters.map((letter) {
                return ElevatedButton(
                  onPressed: () {
                    Navigator.of(context).pop(letter);
                  },
                  child: Text(letter, style: TextStyle(fontSize: 20)),
                );
              }).toList(),
            ),
          ),
        );
      },
    );
  }


  void _drawInitialTiles() {
    final random = Random();
    for (int i = 0; i < 7; i++) {
      int randomIndex = random.nextInt(letterBag.length);
      playerTiles.add(letterBag[randomIndex]);
      letterBag.removeAt(randomIndex);
    }
  }

  void startTurnTimer({bool isFirst = false}) {
    timeLeft = isFirst ? 3600 : selectedDuration;
    turnTimer?.cancel();

    turnTimer = Timer.periodic(Duration(seconds: 1), (timer) {
      setState(() {
        timeLeft--;
      });

      if (timeLeft <= 0) {
        timer.cancel();
        _handleTimeOut();
      }
    });
  }


  void _handleTimeOut() async {
    if (isMyTurn) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Süren doldu! Oyunu kaybettin!")),
      );

      //  WebSocket üzerinden süre gönder
      sendMoveToServer(
        placedLetters: [], // hiçbir hamle yapılmadı
        newTiles: [],
        scoreDelta: 0,
        isPass: false,
        isSurrender: false,
        isTimeout: true,

      );

      Future.delayed(Duration(seconds: 2), () {
        Navigator.pushReplacement(
          context,
          MaterialPageRoute(
            builder: (context) => GameOverScreen(
              myScore: myScore,
              opponentScore: opponentScore,
              myRemainingTiles: playerTiles.where((tile) => tile.isNotEmpty).length,
              opponentRemainingTiles: 0,
              resultText: "Süre doldu, oyunu kaybettin.",
            ),
          ),
        );
      });
    }
  }




  void _onConfirmPressed() {
    if (isFirstMove && placedLetters[112] == '') {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("İlk kelimenin ortadan geçmesi zorunludur!")),
      );
      return;
    }

    bool isValid = _checkWords();

    if (!isValid) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Geçersiz kelime bulundu!")),
      );
      return;
    }

    List<Map<String, dynamic>> placedLettersData = currentMoveIndexes
        .where((index) => placedLetters[index].isNotEmpty)
        .map((index) => {
      "index": index,
      "letter": placedLetters[index],
    }).toList();


    List<String> newTiles = _drawNewTilesForMove(currentMoveIndexes.length);

    int moveScore = calculateScoreOfCurrentMove();
    print('🧮 Hesaplanan scoreDelta: $moveScore');

    sendMoveToServer(
      placedLetters: placedLettersData,
      newTiles: newTiles,
      scoreDelta: moveScore,
      isPass: false,
      isSurrender: false,
      isTimeout: false
    );

    setState(() {
      isMyTurn = false;
    });

  }
  /*
  int calculateScoreOfCurrentMove() {
    int totalScore = 0;
    Map<String, List<int>> foundWords = {};

    for (int index in currentMoveIndexes) {
      int row = index ~/ 15;
      int col = index % 15;


      int startCol = col;
      while (startCol > 0 && placedLetters[row * 15 + startCol - 1] != '') startCol--;
      List<int> horizontalIndexes = [];
      int tempCol = startCol;
      while (tempCol < 15 && placedLetters[row * 15 + tempCol] != '') {
        horizontalIndexes.add(row * 15 + tempCol);
        tempCol++;
      }
      if (horizontalIndexes.any((i) => currentMoveIndexes.contains(i))) {
        foundWords["h$row$col"] = horizontalIndexes;
      }

      int startRow = row;
      while (startRow > 0 && placedLetters[(startRow - 1) * 15 + col] != '') startRow--;
      List<int> verticalIndexes = [];
      int tempRow = startRow;
      while (tempRow < 15 && placedLetters[tempRow * 15 + col] != '') {
        verticalIndexes.add(tempRow * 15 + col);
        tempRow++;
      }
      if (verticalIndexes.any((i) => currentMoveIndexes.contains(i))) {
        foundWords["v$row$col"] = verticalIndexes;
      }
    }

    foundWords.forEach((_, indexes) {
      totalScore += calculateWordScore(indexes);
    });

    return totalScore;
  } */

  int calculateScoreOfCurrentMove() {
    int totalScore = 0;
    Set<int> processedIndexes = {};

    for (int index in currentMoveIndexes) {
      int row = index ~/ 15;
      int col = index % 15;

      int startCol = col;
      while (startCol > 0 && placedLetters[row * 15 + startCol - 1] != '') startCol--;
      List<int> horizontalIndexes = [];
      int tempCol = startCol;
      while (tempCol < 15 && placedLetters[row * 15 + tempCol] != '') {
        horizontalIndexes.add(row * 15 + tempCol);
        tempCol++;
      }

      if (horizontalIndexes.length > 1 &&
          horizontalIndexes.any((i) => currentMoveIndexes.contains(i)) &&
          !processedIndexes.containsAll(horizontalIndexes)) {
        totalScore += calculateWordScore(horizontalIndexes);
        processedIndexes.addAll(horizontalIndexes);
      }

      int startRow = row;
      while (startRow > 0 && placedLetters[(startRow - 1) * 15 + col] != '') startRow--;
      List<int> verticalIndexes = [];
      int tempRow = startRow;
      while (tempRow < 15 && placedLetters[tempRow * 15 + col] != '') {
        verticalIndexes.add(tempRow * 15 + col);
        tempRow++;
      }

      if (verticalIndexes.length > 1 &&
          verticalIndexes.any((i) => currentMoveIndexes.contains(i)) &&
          !processedIndexes.containsAll(verticalIndexes)) {
        totalScore += calculateWordScore(verticalIndexes);
        processedIndexes.addAll(verticalIndexes);
      }
    }

    return totalScore;
  }




  List<String> _drawNewTilesForMove(int count) {
    final random = Random();
    List<String> drawnTiles = [];

    setState(() {
      for (int i = 0; i < count; i++) {
        if (letterBag.isNotEmpty) {
          int randomIndex = random.nextInt(letterBag.length);
          String newTile = letterBag[randomIndex];
          drawnTiles.add(newTile);
          letterBag.removeAt(randomIndex);
        } else {
          drawnTiles.add('');
        }
      }

      int tileIndex = 0;
      for (int i = 0; i < playerTiles.length; i++) {
        if (playerTiles[i] == '' && tileIndex < drawnTiles.length) {
          playerTiles[i] = drawnTiles[tileIndex];
          tileIndex++;
        }
      }
    });


    return List<String>.from(drawnTiles);
  }


  bool _checkWords() {
    print("🟡 [checkWords] Başladı");
    print("➡️ currentMoveIndexes: $currentMoveIndexes");
    print("➡️ isFirstMove: $isFirstMove");

    Map<String, List<int>> foundValidWordsWithIndexes = {};
    Set<int> processedIndexes = {};

    bool hasContact = true;

    if (!isFirstMove && placedLetters.any((e) => e.isNotEmpty)) {
      hasContact = currentMoveIndexes.any((index) {
        int row = index ~/ 15;
        int col = index % 15;
        List<int> neighbors = [];

        if (row > 0) neighbors.add((row - 1) * 15 + col);
        if (row < 14) neighbors.add((row + 1) * 15 + col);
        if (col > 0) neighbors.add(row * 15 + (col - 1));
        if (col < 14) neighbors.add(row * 15 + (col + 1));

        return neighbors.any((neighborIndex) =>
        !currentMoveIndexes.contains(neighborIndex) &&
            placedLetters[neighborIndex].isNotEmpty);
      });

      if (!hasContact) {
        print("❌ [Temas Kuralı] Harfler mevcut harflere temas etmiyor.");
      }
    }

    for (int index in currentMoveIndexes) {
      int row = index ~/ 15;
      int col = index % 15;

      int startCol = col;
      while (startCol > 0 && placedLetters[row * 15 + startCol - 1] != '') startCol--;
      String horizontalWord = '';
      List<int> horizontalIndexes = [];
      int tempCol = startCol;
      while (tempCol < 15 && placedLetters[row * 15 + tempCol] != '') {
        horizontalWord += placedLetters[row * 15 + tempCol];
        horizontalIndexes.add(row * 15 + tempCol);
        tempCol++;
      }

      if (horizontalWord.length > 1 &&
          horizontalIndexes.any((i) => currentMoveIndexes.contains(i)) &&
          !processedIndexes.containsAll(horizontalIndexes)) {
        if (WordValidatorService.isValid(horizontalWord.trim())) {
          foundValidWordsWithIndexes[horizontalWord] = horizontalIndexes;
        }
        processedIndexes.addAll(horizontalIndexes);
      }

      int startRow = row;
      while (startRow > 0 && placedLetters[(startRow - 1) * 15 + col] != '') startRow--;
      String verticalWord = '';
      List<int> verticalIndexes = [];
      int tempRow = startRow;
      while (tempRow < 15 && placedLetters[tempRow * 15 + col] != '') {
        verticalWord += placedLetters[tempRow * 15 + col];
        verticalIndexes.add(tempRow * 15 + col);
        tempRow++;
      }

      if (verticalWord.length > 1 &&
          verticalIndexes.any((i) => currentMoveIndexes.contains(i)) &&
          !processedIndexes.containsAll(verticalIndexes)) {
        if (WordValidatorService.isValid(verticalWord.trim())) {
          foundValidWordsWithIndexes[verticalWord] = verticalIndexes;
        }
        processedIndexes.addAll(verticalIndexes);
      }
    }

    if (!isFirstMove && !hasContact) {
      print("❌ [FINAL] Temas yok ama kelime geçerli sanıldı.");
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text("Yeni kelime tahtadaki harflerle bağlantılı olmalı!")),
      );
      _resetFailedMove(reason: "Temas yok");
      return false;
    }

    if (foundValidWordsWithIndexes.isEmpty) {
      print("❌ [Geçersiz Kelime] Hiçbir kelime anlamlı değil.");
      setState(() {
        cellHighlightColors = List.generate(225, (_) => null);
        for (var i in currentMoveIndexes) {
          cellHighlightColors[i] = Colors.redAccent;
        }
      });

      Future.delayed(Duration(seconds: 2), () {
        setState(() {
          cellHighlightColors = List.generate(225, (_) => null);
        });
      });

      _resetFailedMove(reason: "Geçersiz kelime");
      return false;
    }

    print("✅ [Geçerli] Bulunan kelimeler: ${foundValidWordsWithIndexes.keys.join(', ')}");

    int totalScore = 0;
    foundValidWordsWithIndexes.forEach((_, indexes) {
      totalScore += calculateWordScore(indexes);
    });

    setState(() {
      myScore += totalScore;
    });



    return true;
  }



/*
  void _resetFailedMove({String reason = "Bilinmeyen sebep"}) {
    print("🔄 [RESET] Hatalı hamle temizleniyor. Sebep: $reason");

    List<String> newPlayerTiles = List<String>.from(playerTiles);

    print("🧩 Geri dönen harfler:");
    for (int index in currentMoveIndexes) {
      String letter = placedLetters[index];

      if (letter.isNotEmpty) {
        int emptySlot = newPlayerTiles.indexWhere((tile) => tile.isEmpty);
        if (emptySlot != -1) {
          newPlayerTiles[emptySlot] = letter;
          print(" - Index $index: '$letter' eldeki boş yere kondu (slot $emptySlot)");
        } else {
          print("⚠️ UYARI: Harfi geri koyacak boş yer bulunamadı: $letter");

        }
      }

      placedLetters[index] = '';
    }

    print("📦 Güncellenmiş playerTiles: $newPlayerTiles");

    playerTiles = newPlayerTiles;
    currentMoveIndexes.clear();
    selectedTile = null;
    selectedTileIndex = null;

    setState(() {});

    print("✅ [RESET BİTTİ] Harfler iade edildi, indexler sıfırlandı.");
  } */


  void _resetFailedMove({String reason = "Bilinmeyen sebep"}) {
    print("🔄 [RESET] Hatalı hamle temizleniyor. Sebep: $reason");

    List<String> newPlayerTiles = List<String>.from(playerTiles);
    List<String> newPlacedLetters = List<String>.from(placedLetters);

    for (int index in currentMoveIndexes) {
      String letter = placedLetters[index];

      if (letter.isNotEmpty) {
        int emptySlot = newPlayerTiles.indexWhere((tile) => tile.isEmpty);
        if (emptySlot != -1) {
          newPlayerTiles[emptySlot] = letter;
          print("🧩 Geri dönen harf: '$letter' -> slot $emptySlot");
        } else {
          print("⚠️ UYARI: Harfi geri koyacak boş yer bulunamadı: $letter");
        }
        newPlacedLetters[index] = '';
      }
    }

    setState(() {
      playerTiles = newPlayerTiles;
      placedLetters = newPlacedLetters;
      currentMoveIndexes.clear();
      selectedTile = null;
      selectedTileIndex = null;
    });

    print("✅ [RESET BİTTİ] Harfler iade edildi, indexler sıfırlandı.");
  }




  int calculateWordScore(List<int> wordIndexes) {
    int total = 0;
    bool hasDoubleWord = false;
    bool hasTripleWord = false;

    for (int index in wordIndexes) {
      if (isJoker[index]) {
        continue;
      }

      String letter = placedLetters[index];
      int baseScore = letterPoints[letter] ?? 0;

      if (currentMoveIndexes.contains(index)) {
        switch (board[index]) {
          case CellType.doubleLetter:
            baseScore *= 2;
            break;
          case CellType.tripleLetter:
            baseScore *= 3;
            break;
          case CellType.doubleWord:
            hasDoubleWord = true;
            break;
          case CellType.tripleWord:
            hasTripleWord = true;
            break;
          default:
            break;
        }
      }

      total += baseScore;
    }

    int wordMultiplier = 1;
    if (hasTripleWord) {
      wordMultiplier = 3;
    } else if (hasDoubleWord) {
      wordMultiplier = 2;
    }

    int finalScore = total * wordMultiplier;
    return finalScore;
  }


  void _onPassPressed() {

    print("🧪 PAS BUTONUNA BASILDI. isMyTurn = $isMyTurn");
    if (!isMyTurn) return;

    turnTimer?.cancel();

    sendMoveToServer(
      placedLetters: [],
      newTiles: [],
      scoreDelta: 0,
      isPass: true,
      isSurrender: false,
      isTimeout: false
    );

    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text("Hamle pas geçildi. Sıra rakibe geçti!")),
    );

    setState(() {
      isFirstMove = false;
      selectedTile = null;
      selectedTileIndex = null;
      currentMoveIndexes.clear();
      isMyTurn = false;
    });
  }


  void _onSurrenderPressed() {
    if (!isMyTurn) return;

    turnTimer?.cancel();
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text("Oyunu terk ettiniz!")),
    );

    sendMoveToServer(
      placedLetters: [],
      newTiles: [],
      scoreDelta: 0,
      isPass: false,
      isSurrender: true,
      isTimeout: false
    );
  }

  Color _getBaseColor(CellType type, int index) {
    return cellHighlightColors[index] ?? _getCellColor(type);
  }


  Color _getCellColor(CellType type) {
    switch (type) {
      case CellType.doubleLetter:
        return Colors.lightBlueAccent;
      case CellType.tripleLetter:
        return Colors.deepPurpleAccent;
      case CellType.doubleWord:
        return Colors.orangeAccent;
      case CellType.tripleWord:
        return Colors.red.shade200;
      case CellType.normal:
      default:
        return Colors.grey.shade200;
    }
  }

  String _getCellText(int index) {
    if (placedLetters[index] != '') {
      return placedLetters[index];
    }
    switch (board[index]) {
      case CellType.doubleLetter:
        return "DL";
      case CellType.tripleLetter:
        return "TL";
      case CellType.doubleWord:
        return "DW";
      case CellType.tripleWord:
        return "TW";
      default:
        return '';
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text("Oyun Ekranı"),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16.0, vertical: 8.0),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text("$myUsername ($myScore p)", style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.blue)),
                Text("Kalan Harf: ${letterBag.length}", style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.deepPurpleAccent)),
                Text("$opponentUsername ($opponentScore p)", style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.blue)),
              ],
            ),
          ),
          Expanded(
            flex: 7,
            child: Padding(
              padding: const EdgeInsets.all(8.0),
              child: GridView.builder(
                gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: 15,
                  crossAxisSpacing: 2,
                  mainAxisSpacing: 2,
                ),
                itemCount: 225,
                itemBuilder: (context, index) {
                  return GestureDetector(
                    onTap: () async {
                      if (!isMyTurn) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(content: Text("Şu anda sıra sende değil!")),
                        );
                        return;
                      }

                      setState(() {
                        if (selectedTile != null && placedLetters[index] == '') {
                          if (selectedTile == 'JOKER') {
                            showJokerSelectionDialog(context).then((selectedLetter) {
                              if (selectedLetter != null) {
                                setState(() {
                                  placedLetters[index] = selectedLetter;
                                  isJoker[index] = true;
                                  currentMoveIndexes.add(index);
                                  playerTiles[selectedTileIndex!] = '';
                                  selectedTile = null;
                                  selectedTileIndex = null;
                                });
                              }
                            });
                          } else {
                            placedLetters[index] = selectedTile!;
                            isJoker[index] = false;
                            currentMoveIndexes.add(index);
                            playerTiles[selectedTileIndex!] = '';
                            selectedTile = null;
                            selectedTileIndex = null;
                          }
                        } else if (selectedTile == null && placedLetters[index] != '') {
                          int emptyTileIndex = playerTiles.indexWhere((tile) => tile == '');
                          if (emptyTileIndex != -1) {
                            playerTiles[emptyTileIndex] = placedLetters[index];
                            placedLetters[index] = '';
                          }
                        }
                      });
                    },

                    child: Container(
                      decoration: BoxDecoration(
                        border: Border.all(color: Colors.black),
                        color: _getBaseColor(board[index], index),
                      ),
                      child: Center(
                        child: Text(_getCellText(index), style: TextStyle(fontSize: 14, fontWeight: FontWeight.bold)),
                      ),
                    ),
                  );
                },
              ),
            ),
          ),
          ElevatedButton(
            onPressed: isMyTurn ? _onConfirmPressed : null,
            child: Text("Onayla", style: TextStyle(color: Colors.white),),
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.green

            ),
          ),
          ElevatedButton(
            onPressed: isMyTurn ? _onPassPressed : null,
            child: Text("Pas", style: TextStyle(color: Colors.white),),
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.blue
            )
          ),
          ElevatedButton(
            onPressed: _onSurrenderPressed,
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.red,
            ),
            child: Text("Pes Et", style: TextStyle(color: Colors.white),),
          ),

          Divider(height: 1),
          Expanded(
            flex: 2,
            child: Padding(
              padding: const EdgeInsets.all(8.0),
              child: GridView.builder(
                gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: 7,
                  crossAxisSpacing: 4,
                  mainAxisSpacing: 4,
                ),
                itemCount: 7,
                itemBuilder: (context, index) {
                  return GestureDetector(
                    onTap: () {
                      setState(() {
                        selectedTile = playerTiles[index];
                        selectedTileIndex = index;
                      });
                    },
                    child: Container(
                      decoration: BoxDecoration(
                        border: Border.all(
                          color: selectedTileIndex == index ? Colors.red : Colors.blue,
                          width: 2,
                        ),
                        color: Colors.yellow.shade500,
                      ),
                      child: Center(
                        child: Text(
                          playerTiles.length > index ? playerTiles[index] : '',
                          style: TextStyle(
                            fontSize: 24,
                            fontWeight: FontWeight.bold,
                            color: Colors.brown,
                          ),
                        ),

                      ),
                    ),
                  );
                },
              ),
            ),
          ),
        ],
      ),
    );
  }
}
