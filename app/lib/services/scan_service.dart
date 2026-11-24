import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

/// 扫码能力占位。
///
/// 生产接入建议：mobile_scanner / qr_code_scanner，或调用原生扫码。
/// 当前未引入扫码插件，返回 null 表示未识别。
class ScanService {
  Future<String?> scan(BuildContext context) async {
    // TODO: 打开扫码页，返回二维码内容（如商品编码、订单号）。
    return null;
  }
}

final scanServiceProvider = Provider<ScanService>((ref) => ScanService());
