import 'package:flutter/material.dart';
import 'package:kelimelik/pages/ActiveGameScreen.dart';
import 'package:kelimelik/pages/CompletedGamesScreen.dart';
import '../user/UserInfo.dart';
import '../user/UserService.dart';
import 'GameDurationSelectionScreen.dart';

class HomePage extends StatefulWidget {
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  late Future<UserInfo?> _userFuture;

  @override
  void initState() {
    super.initState();
    _userFuture = UserService.fetchUserInfo();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text("Ana Sayfa")),
      body: FutureBuilder<UserInfo?>(
        future: _userFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return Center(child: CircularProgressIndicator());
          } else if (snapshot.hasData && snapshot.data != null) {
            final user = snapshot.data!;
            return Padding(
              padding: const EdgeInsets.all(16.0),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // Kullanıcı bilgileri
                  Text("👤 Kullanıcı: ${user.username}", style: TextStyle(fontSize: 18)),
                  Text("📧 E-posta: ${user.email}"),
                  SizedBox(height: 10),
                  Text("🎮 Oynanan Oyun: ${user.gamesPlayed}"),
                  Text("🏆 Kazanılan Oyun: ${user.gamesWon}"),
                  Text("📈 Başarı Yüzdesi: ${user.successRate.toStringAsFixed(2)}%"),
                  SizedBox(height: 30),

                  // Orta alandaki butonlar
                  Expanded(
                    child: Center(
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          GameMenuButton(
                            text: "🎲 Yeni Oyun",

                            onPressed: () {
                             Navigator.push(
                               context,
                               MaterialPageRoute(builder: (context) => GameDurationSelectionScreen()),
                             );
                              print("Yeni Oyun");
                            },
                          ),
                          SizedBox(height: 16),
                          GameMenuButton(
                            text: "🔥 Aktif Oyunlar",
                            onPressed: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => ActiveGamesScreen(userId: user.id)),
                              );
                              print("Aktif Oyunlar");
                            },
                          ),
                          SizedBox(height: 16),
                          GameMenuButton(
                            text: "✅ Biten Oyunlar",
                            onPressed: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => CompletedGamesScreen(userId: user.id)),
                              );
                              print("Biten Oyunlar");
                            },
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            );
          } else {
            return Center(child: Text("Kullanıcı bilgisi yüklenemedi."));
          }
        },
      ),
    );
  }
}

class GameMenuButton extends StatelessWidget {
  final String text;
  final VoidCallback onPressed;

  const GameMenuButton({
    required this.text,
    required this.onPressed,
  });

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 220,
      height: 50,
      child: ElevatedButton(
        style: ElevatedButton.styleFrom(
          backgroundColor: Colors.blue.shade600,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        ),
        onPressed: onPressed,
        child: Text(text, style: TextStyle(fontSize: 16)),
      ),
    );
  }
}
