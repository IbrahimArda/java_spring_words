  import 'package:http/http.dart' as http;
  import 'dart:convert';
  import 'package:flutter/material.dart';
  import 'package:shared_preferences/shared_preferences.dart';

import '../pages/home_page.dart';

  class AuthService {
    static const String baseUrl = "http://10.0.2.2:8080"; // Android emulator için

    static Future<bool> loginUser(BuildContext context, String username, String password) async {
      var url = Uri.parse("$baseUrl/auth/login");

      var response = await http.post(
        url,
        headers: {"Content-Type": "application/json"},
        body: jsonEncode({
          "username": username,
          "password": password,
        }),
      );

      if (response.statusCode == 200) {
        var data = jsonDecode(response.body);
        print(data);

        String? token = data["data"]?["token"];
        if (token == null || token.isEmpty) {
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(content: Text("Token alınamadı!")),
          );
          return false;
        }

        SharedPreferences prefs = await SharedPreferences.getInstance();
        bool isSaved = await prefs.setString("jwt_token", token);
        print("Token saved: $isSaved");

        if (isSaved) {
          Navigator.pushReplacement(
            context,
            MaterialPageRoute(builder: (context) => HomePage()),
          );
        } else {
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(content: Text("Token kaydedilemedi!")),
          );
        }


        return true;
      } else {
        if (response.statusCode == 401) {
          showDialog(
            context: context,
            builder: (context) => AlertDialog(
              title: Text("Giriş Başarısız"),
              content: Text("Kullanıcı adı veya şifre yanlış."),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(context).pop(),
                  child: Text("Tamam"),
                ),
              ],
            ),
          );
        } else {
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(content: Text("Giriş başarısız: ${response.statusCode}")),
          );
        }

        return false;
      }
    }




    static Future<bool> registerUser(
        BuildContext context,
        String username,
        String email,
        String password,
        ) async {
      var url = Uri.parse("$baseUrl/user/create");

      var response = await http.post(
        url,
        headers: {"Content-Type": "application/json"},
        body: jsonEncode({
          "username": username,
          "email": email,
          "password": password,
        }),
      );

      if (response.statusCode == 201 || response.statusCode == 200) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text("Kayıt başarılı, giriş yapabilirsiniz")),
        );
        return true;
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text("Kayıt başarısız: ${response.statusCode}")),

        );
        return false;
      }
    }

  }
