import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:web_socket_channel/web_socket_channel.dart';
import 'GameScreen.dart';

class WaitingForMatchScreen extends StatefulWidget {
  final String duration;
  final int userId;

  const WaitingForMatchScreen({required this.duration, required this.userId, Key? key}) : super(key: key);

  @override
  _WaitingForMatchScreenState createState() => _WaitingForMatchScreenState();
}

class _WaitingForMatchScreenState extends State<WaitingForMatchScreen> {
  late WebSocketChannel channel;

  @override
  void initState() {
    super.initState();
    connectWebSocket();
  }

  void connectWebSocket() {
    channel = WebSocketChannel.connect(
      Uri.parse('ws://10.0.2.2:8080/match'),
    );

    // WebSocket bağlantısı açılır açılmaz süre ve kullanıcı bilgisi gönderiyoruz
    channel.sink.add(jsonEncode({
      "type": "matchRequest",
      "userId": widget.userId,
      "duration": widget.duration,
    }));

    // Gelen mesajları dinliyoruz
    channel.stream.listen((message) {
      print('Gelen mesaj: $message');

      final decodedMessage = jsonDecode(message);

      if (decodedMessage['type'] == 'matched') {
        final matchId = decodedMessage['matchId'];
        final opponentUsername = decodedMessage['opponentUsername'];
        final durationInMinutes = decodedMessage['durationInMinutes'];
        int opponentUserId = decodedMessage['opponentUserId'];
        final startingUserId = decodedMessage['startingUserId'];


        Navigator.pushReplacement(
          context,
          MaterialPageRoute(
            builder: (context) => GameScreen(
              selectedDurationInSeconds: durationInMinutes * 60,
              matchId: matchId,
              opponentUsername: opponentUsername,
              opponentUserId: opponentUserId,
              myUserId: widget.userId,
              startingUserId: startingUserId,

            ),
          ),
        );
      }
    }, onError: (error) {
      print('WebSocket Hatası: $error');
    });
  }

  @override
  void dispose() {
    channel.sink.close();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text("Eşleşme Bekleniyor"),
      ),
      body: Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Text(
              "${widget.duration} için eşleşme bekleniyor...",
              style: TextStyle(fontSize: 20),
              textAlign: TextAlign.center,
            ),
            SizedBox(height: 30),
            CircularProgressIndicator(),
            SizedBox(height: 20),
            Text(
              "Rakip bulununca oyun başlayacak!",
              style: TextStyle(fontSize: 16, color: Colors.grey),
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
