import 'dart:convert';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';

import 'UserInfo.dart';

class UserService {
  static const String baseUrl = "http://10.0.2.2:8080";

  static Future<UserInfo?> fetchUserInfo() async {
    SharedPreferences prefs = await SharedPreferences.getInstance();
    String? token = prefs.getString('jwt_token');

    if (token == null) return null;

    final response = await http.get(
      Uri.parse("$baseUrl/auth/me"),
      headers: {
        "Content-Type": "application/json",
        "Authorization": "Bearer $token",
      },
    );

    if (response.statusCode == 200) {
      final responseBody = jsonDecode(response.body);
      final data = responseBody['data'];
      return UserInfo.fromJson(data);

    } else {
      print("Kullanıcı bilgisi alınamadı: ${response.statusCode}");
      return null;
    }
  }
}
