import 'package:flutter/services.dart' show rootBundle;

class WordValidatorService {
  static Set<String> _words = {};

  static Future<void> loadWords() async {
    final content = await rootBundle.loadString('assets/turkce_kelime_listesi.txt');
    final lines = content.split('\n');
    _words = lines.map((word) => word.trim().toUpperCase()).toSet();
  }

  static bool isValid(String word) {
    return _words.contains(word.toUpperCase());
  }
}
