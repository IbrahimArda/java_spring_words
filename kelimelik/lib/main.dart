import 'package:flutter/material.dart';
import 'package:kelimelik/services/WordValidatorService.dart';
import 'pages/login_page.dart';
import 'pages/signup_page.dart'; // 👈 yeni
import 'pages/home_page.dart';

void main() async{
  WidgetsFlutterBinding.ensureInitialized();
  await WordValidatorService.loadWords();
  runApp(MyApp());
}

class MyApp extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Auth Demo',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(primarySwatch: Colors.blue),
      initialRoute: '/',
      routes: {
        '/': (context) => LoginPage(),
        '/signup': (context) => SignupPage(), // 👈 yeni route
        '/home': (context) => HomePage(),
      },
    );
  }
}
