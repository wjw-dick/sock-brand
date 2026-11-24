/// 全局配置：接口地址、租户、图片兜底。
class AppConfig {
  const AppConfig._();

  /// 生产接口，可通过 --dart-define=API_BASE_URL=... 覆盖为本地地址。
  static const String baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'https://api.demo.sockbrand.com/api/v1',
  );

  /// 静态资源域名（用于拼接口返回的 /uploads/... 相对路径）。
  static const String assetOrigin = String.fromEnvironment(
    'ASSET_ORIGIN',
    defaultValue: 'https://api.demo.sockbrand.com',
  );

  static const String tenantCode = String.fromEnvironment(
    'TENANT_CODE',
    defaultValue: 'demo',
  );

  static const String demoCode = '123456';

  static const String _imageEndpoint =
      'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image';

  /// 接口图片优先；无图或相对路径时给出可展示的地址。
  static String imageUrl(String? url, {String prompt = 'socks product'}) {
    final value = (url ?? '').trim();
    if (value.isEmpty) {
      return fallbackImage(prompt);
    }
    if (value.startsWith('http://') || value.startsWith('https://')) {
      return value;
    }
    return '$assetOrigin${value.startsWith('/') ? '' : '/'}$value';
  }

  /// 缺图兜底：暖白背景的袜子产品图。
  static String fallbackImage(String prompt) {
    final text = Uri.encodeComponent(
      'minimal product photo of $prompt, warm white background, soft studio light, e-commerce',
    );
    return '$_imageEndpoint?prompt=$text&image_size=square_hd';
  }
}
