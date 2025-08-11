import 'package:flutter/material.dart';

class GameOverScreen extends StatelessWidget {
  final int myScore;
  final int opponentScore;
  final int myRemainingTiles;
  final int opponentRemainingTiles;
  final String resultText;

  const GameOverScreen({
    Key? key,
    required this.myScore,
    required this.opponentScore,
    required this.myRemainingTiles,
    required this.opponentRemainingTiles,
    required this.resultText,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {

    Color resultColor;

    if (myScore > opponentScore) {
      resultColor = Colors.green;
    } else if (myScore < opponentScore) {
      resultColor = Colors.red;
    } else {
      resultColor = Colors.grey;
    }


    return Scaffold(
      appBar: AppBar(title: Text("Oyun Bitti")),
      body: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text("Oyun Sonu Sonuçları",
                style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold),
                textAlign: TextAlign.center),
            SizedBox(height: 20),
            Text("Senin Puanın: ${myScore}",
                style: TextStyle(fontSize: 18), textAlign: TextAlign.center),
            Text("Rakibin Puanı: ${opponentScore}",
                style: TextStyle(fontSize: 18), textAlign: TextAlign.center),
            SizedBox(height: 10),
            Text("Senin Kalan Harf Sayın: ${myRemainingTiles}",
                style: TextStyle(fontSize: 16), textAlign: TextAlign.center),
            Text("Rakibin Kalan Harf Sayısı: ${opponentRemainingTiles}",
                style: TextStyle(fontSize: 16), textAlign: TextAlign.center),

            SizedBox(height: 30),
            Text(resultText,
                style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: resultColor),
                textAlign: TextAlign.center),

            SizedBox(height: 30),
            ElevatedButton(
              onPressed: () {
                Navigator.of(context).popUntil((route) => route.isFirst);
              },
              child: Text("Ana Menüye Dön"),
            )
          ],
        ),
      ),
    );
  }
}
