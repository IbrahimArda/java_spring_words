import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';

class CompletedGamesScreen extends StatefulWidget {
  final int userId;

  const CompletedGamesScreen({required this.userId, Key? key}) : super(key: key);

  @override
  _CompletedGamesScreenState createState() => _CompletedGamesScreenState();
}

class _CompletedGamesScreenState extends State<CompletedGamesScreen> {
  late Future<List<dynamic>> _completedGamesFuture;

  @override
  void initState() {
    super.initState();
    _completedGamesFuture = fetchCompletedGames();
  }

  Future<List<dynamic>> fetchCompletedGames() async {
    SharedPreferences prefs = await SharedPreferences.getInstance();
    String? token = prefs.getString('jwt_token');

    if (token == null) {
      throw Exception("Token bulunamadı!");
    }

    final response = await http.get(
      Uri.parse('http://10.0.2.2:8080/api/completed-games/${widget.userId}'),
      headers: {
        "Content-Type": "application/json",
        "Authorization": "Bearer $token",
      },
    );

    if (response.statusCode == 200) {
      return jsonDecode(response.body);
    } else {
      throw Exception('Biten oyunlar alınamadı: ${response.statusCode}');
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text('Biten Oyunlar')),
      body: FutureBuilder<List<dynamic>>(
        future: _completedGamesFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return Center(child: CircularProgressIndicator());
          } else if (snapshot.hasError) {
            return Center(child: Text('Hata oluştu: ${snapshot.error}'));
          } else if (!snapshot.hasData || snapshot.data!.isEmpty) {
            return Center(child: Text('Biten oyun bulunamadı.'));
          } else {
            final completedGames = snapshot.data!;

            return ListView.builder(
              itemCount: completedGames.length,
              itemBuilder: (context, index) {
                final game = completedGames[index];

                int myScore = game['myScore'];
                int opponentScore = game['opponentScore'];
                int? winnerUserId = game['winnerUserId'];
                String opponentUsername = game['opponentUsername'];

                String resultText = '';
                Icon resultIcon;
                Color cardColor;

                if (winnerUserId == null) {
                  // Berabere
                  resultText = "🤝 Berabere";
                  resultIcon = Icon(Icons.handshake, color: Colors.grey, size: 32);
                  cardColor = Colors.grey.shade100;
                } else if (winnerUserId == widget.userId) {
                  // Kazandı
                  resultText = "🏆 Kazandın";
                  resultIcon = Icon(Icons.emoji_events, color: Colors.green, size: 32);
                  cardColor = Colors.green.shade50;
                } else {
                  // Kaybetti
                  resultText = "❌ Kaybettin";
                  resultIcon = Icon(Icons.close, color: Colors.red, size: 32);
                  cardColor = Colors.red.shade50;
                }

                return Card(
                  margin: EdgeInsets.symmetric(vertical: 8, horizontal: 16),
                  color: cardColor,
                  child: ListTile(
                    leading: resultIcon,
                    title: Text('Rakip: $opponentUsername'),
                    subtitle: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('Senin Skorun: $myScore'),
                        Text('Rakip Skoru: $opponentScore'),
                        Text('Sonuç: $resultText'),
                      ],
                    ),
                  ),
                );
              },
            );
          }
        },
      ),
    );
  }
}
