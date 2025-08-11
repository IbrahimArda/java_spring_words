class UserInfo {
  final int id;
  final String username;
  final String email;
  final int gamesPlayed;
  final int gamesWon;
  final double successRate;

  UserInfo({
    required this.id,
    required this.username,
    required this.email,
    required this.gamesPlayed,
    required this.gamesWon,
    required this.successRate,
  });

  factory UserInfo.fromJson(Map<String, dynamic> json) {
    return UserInfo(
      id: json['id'],
      username: json['username'],
      email: json['email'],
      gamesPlayed: json['gamesPlayed'],
      gamesWon: json['gamesWon'],
      successRate: json['successRate'].toDouble(),
    );
  }
}
