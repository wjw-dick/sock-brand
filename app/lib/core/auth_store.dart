import 'package:hive/hive.dart';
import 'package:hive_flutter/hive_flutter.dart';

import 'config.dart';

/// 本地会话存储（Hive box: auth）。
class AuthStore {
  static const String _boxName = 'auth';

  late Box<dynamic> _box;

  Future<void> init() async {
    await Hive.initFlutter();
    _box = await Hive.openBox<dynamic>(_boxName);
  }

  String? get token {
    final value = _box.get('token');
    return value is String && value.isNotEmpty ? value : null;
  }

  int? get memberId {
    final value = _box.get('memberId');
    return value is num ? value.toInt() : null;
  }

  String get nickname => '${_box.get('nickname') ?? '袜粉'}';

  String get phone => '${_box.get('phone') ?? ''}';

  String get tenantCode {
    final value = _box.get('tenantCode');
    return value is String && value.isNotEmpty ? value : AppConfig.tenantCode;
  }

  bool get isLoggedIn => token != null;

  Future<void> save({
    required String token,
    required int? memberId,
    required String nickname,
    required String phone,
  }) async {
    await _box.putAll({
      'token': token,
      'memberId': memberId,
      'nickname': nickname,
      'phone': phone,
      'tenantCode': AppConfig.tenantCode,
    });
  }

  Future<void> clear() async {
    await _box.deleteAll(['token', 'memberId', 'nickname', 'phone']);
  }
}
