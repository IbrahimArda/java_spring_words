import 'package:flutter/material.dart';
import 'package:kelimelik/pages/WaitingForMatchScreen.dart';


import '../user/UserInfo.dart';
import '../user/UserService.dart'; // UserInfo import'u

class GameDurationSelectionScreen extends StatefulWidget {
  @override
  _GameDurationSelectionScreenState createState() => _GameDurationSelectionScreenState();
}

class _GameDurationSelectionScreenState extends State<GameDurationSelectionScreen> {
  UserInfo? user; // Burada user'ı tanımlıyoruz

  @override
  void initState() {
    super.initState();
    _loadUserInfo();
  }

  Future<void> _loadUserInfo() async {
    UserInfo? fetchedUser = await UserService.fetchUserInfo();
    if (fetchedUser != null) {
      setState(() {
        user = fetchedUser;
      });
    } else {
      // hata yönetimi vs yapılabilir
      print("Kullanıcı bilgisi alınamadı!");
    }
  }

  @override
  Widget build(BuildContext context) {
    if (user == null) {
      // kullanıcı verisi henüz yüklenmedi
      return Scaffold(
        body: Center(child: CircularProgressIndicator()),
      );
    }

    return Scaffold(
      appBar: AppBar(
        title: Text("Oyun Süresi Seçimi"),
      ),
      body: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            DurationButton(
              text: "2 Dakika",
              onPressed: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (context) => WaitingForMatchScreen(
                      duration: "2 Dakika",
                      userId: user!.id,
                    ),
                  ),
                );
                print("2 Dakika seçildi");
              },
            ),
            SizedBox(height: 16),
            DurationButton(
              text: "5 Dakika",
              onPressed: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (context) => WaitingForMatchScreen(
                      duration: "5 Dakika",
                      userId: user!.id,
                    ),
                  ),
                );
                print("5 Dakika seçildi");
              },
            ),
            SizedBox(height: 16),
            DurationButton(
              text: "12 Saat",
              onPressed: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (context) => WaitingForMatchScreen(
                      duration: "12 Saat",
                      userId: user!.id,
                    ),
                  ),
                );
                print("12 Saat seçildi");
              },
            ),
            SizedBox(height: 16),
            DurationButton(
              text: "24 Saat",
              onPressed: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (context) => WaitingForMatchScreen(
                      duration: "24 Saat",
                      userId: user!.id,
                    ),
                  ),
                );
                print("24 Saat seçildi");
              },
            ),
          ],
        ),
      ),
    );
  }
}

class DurationButton extends StatelessWidget {
  final String text;
  final VoidCallback onPressed;

  const DurationButton({required this.text, required this.onPressed});

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: double.infinity,
      height: 50,
      child: ElevatedButton(
        style: ElevatedButton.styleFrom(
          backgroundColor: Colors.green.shade600,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        ),
        onPressed: onPressed,
        child: Text(text, style: TextStyle(fontSize: 18)),
      ),
    );
  }
}
