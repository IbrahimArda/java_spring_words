import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import 'GameScreen.dart';

class ActiveGamesScreen extends StatefulWidget {
  final int userId;

  const ActiveGamesScreen({required this.userId, Key? key}) : super(key: key);

  @override
  _ActiveGamesScreenState createState() => _ActiveGamesScreenState();
}

class _ActiveGamesScreenState extends State<ActiveGamesScreen> {
  late Future<List<dynamic>> _activeGamesFuture;

  @override
  void initState() {
    super.initState();
    _activeGamesFuture = fetchActiveGames();
  }

  Future<List<dynamic>> fetchActiveGames() async {
    SharedPreferences prefs = await SharedPreferences.getInstance();
    String? token = prefs.getString('jwt_token');

    if (token == null) {
      throw Exception("Kullanıcı token bulunamadı!");
    }

    final response = await http.get(
      Uri.parse('http://10.0.2.2:8080/api/active-games/${widget.userId}'),
      headers: {
        "Content-Type": "application/json",
        "Authorization": "Bearer $token",
      },
    );

    if (response.statusCode == 200) {
      return jsonDecode(response.body);
    } else {
      throw Exception('Aktif oyunlar alınamadı: ${response.statusCode}');
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text('Aktif Oyunlar')),
      body: FutureBuilder<List<dynamic>>(
        future: _activeGamesFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return Center(child: CircularProgressIndicator());
          } else if (snapshot.hasError) {
            return Center(child: Text('Hata oluştu: ${snapshot.error}'));
          } else if (!snapshot.hasData || snapshot.data!.isEmpty) {
            return Center(child: Text('Aktif oyun bulunamadı.'));
          } else {
            final activeGames = snapshot.data!;

            return ListView.builder(
              itemCount: activeGames.length,
              itemBuilder: (context, index) {
                final game = activeGames[index];
                return Card(
                  margin: EdgeInsets.symmetric(vertical: 8, horizontal: 16),
                  color: Colors.blue.shade50,
                  child: ListTile(
                    title: Text('Rakip: ${game['opponentUsername']}'),
                    subtitle: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        SizedBox(height: 4),
                        Text('Senin Skorun: ${game['myScore']}'),
                        Text('Rakip Skoru: ${game['opponentScore']}'),
                        Text('Sıra: ${(game['isMyTurn'] ?? false) ? "Senin sıran" : "Rakibin sırası"}'),
                      ],
                    ),
                    onTap: () {
                      // Oyuna devam etmek için GameScreen'e yönlendirme yapılacak
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => GameScreen(
                            matchId: game['matchId'],
                            opponentUsername: game['opponentUsername'],
                            opponentUserId: game['opponentUserId'],
                            myUserId: widget.userId,
                            selectedDurationInSeconds: game['durationInSeconds'],
                            startingUserId: game['startingUserId'],


                          ),
                        ),
                      );
                    },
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
