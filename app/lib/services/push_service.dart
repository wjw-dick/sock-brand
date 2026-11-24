import 'package:flutter_riverpod/flutter_riverpod.dart';

/// 推送能力占位。
///
/// 生产接入建议：极光 / 个推 / 厂商通道（华为、小米、OPPO、vivo）或 Firebase。
/// 当前未引入任何推送 SDK，方法返回空结果，页面据此展示演示提示。
class PushService {
  bool _initialized = false;

  Future<void> init() async {
    // TODO: 注册推送通道、设置通知点击回调、上报 deviceToken 到后端。
    _initialized = true;
  }

  bool get initialized => _initialized;

  Future<bool> requestPermission() async {
    // TODO: 调用系统/厂商推送权限申请。
    return false;
  }

  Future<String?> deviceToken() async {
    // TODO: 返回厂商推送 token，并调用后端绑定接口。
    return null;
  }
}

final pushServiceProvider = Provider<PushService>((ref) => PushService());
