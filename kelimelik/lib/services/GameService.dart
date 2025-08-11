import 'package:http/http.dart' as http;
import 'dart:convert';
import 'package:shared_preferences/shared_preferences.dart';

class GameService {
  static const String baseUrl = "http://10.0.2.2:8080";

  static Future<void> finishMatch(int matchId, int winnerId) async {
    SharedPreferences prefs = await SharedPreferences.getInstance();
    String? token = prefs.getString('jwt_token');

    if (token == null) {
      print("Token bulunamadı!");
      return;
    }

    final url = Uri.parse("$baseUrl/api/matches/finish"); // küçük değişiklik URL'de de!

    final response = await http.post(
      url,
      headers: {
        "Content-Type": "application/json",
        "Authorization": "Bearer $token",
      },
      body: jsonEncode({
        "matchId": matchId,
        "winnerId": winnerId,
      }),
    );

    if (response.statusCode == 200) {
      print("Maç başarıyla kaydedildi!");
    } else {
      print("Hata: ${response.statusCode}");
      print(response.body);
    }
  }

}
