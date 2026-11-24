import 'package:cached_network_image/cached_network_image.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/config.dart';
import '../core/formatters.dart';
import '../core/theme.dart';

/// 接口图片（自动补全域名，失败时展示占位）。
class NetworkPhoto extends StatelessWidget {
  final String? url;
  final String prompt;
  final double? width;
  final double? height;
  final BoxFit fit;
  final BorderRadius? borderRadius;

  const NetworkPhoto({
    super.key,
    required this.url,
    this.prompt = 'socks product',
    this.width,
    this.height,
    this.fit = BoxFit.cover,
    this.borderRadius,
  });

  @override
  Widget build(BuildContext context) {
    final image = CachedNetworkImage(
      imageUrl: AppConfig.imageUrl(url, prompt: prompt),
      width: width,
      height: height,
      fit: fit,
      placeholder: (context, value) => Container(
        width: width,
        height: height,
        color: const Color(0xFFF1ECE4),
        alignment: Alignment.center,
        child: const SizedBox(
          width: 18,
          height: 18,
          child: CircularProgressIndicator(strokeWidth: 2, color: AppColors.line),
        ),
      ),
      errorWidget: (context, value, error) => Container(
        width: width,
        height: height,
        color: const Color(0xFFF1ECE4),
        alignment: Alignment.center,
        child: const Icon(Icons.checkroom_outlined, color: AppColors.inkSoft),
      ),
    );
    if (borderRadius == null) {
      return image;
    }
    return ClipRRect(borderRadius: borderRadius!, child: image);
  }
}

class SectionHeader extends StatelessWidget {
  final String title;
  final String? subtitle;
  final Widget? trailing;

  const SectionHeader({
    super.key,
    required this.title,
    this.subtitle,
    this.trailing,
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(20, 24, 20, 12),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.end,
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: Theme.of(context).textTheme.titleMedium),
                if (subtitle != null) ...[
                  const SizedBox(height: 2),
                  Text(subtitle!, style: Theme.of(context).textTheme.bodySmall),
                ],
              ],
            ),
          ),
          if (trailing != null) trailing!,
        ],
      ),
    );
  }
}

class ProductCard extends StatelessWidget {
  final Map<String, dynamic> product;
  final VoidCallback? onTap;

  const ProductCard({super.key, required this.product, this.onTap});

  @override
  Widget build(BuildContext context) {
    final name = '${product['name'] ?? sellerFallbackName(product)}';
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(16),
      child: Container(
        decoration: BoxDecoration(
          color: AppColors.card,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: AppColors.line.withOpacity(0.7)),
        ),
        clipBehavior: Clip.antiAlias,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            AspectRatio(
              aspectRatio: 1,
              child: NetworkPhoto(
                url: '${product['image'] ?? product['imageUrl'] ?? ''}',
                prompt: '$name socks',
              ),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(12, 10, 12, 12),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    name,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(
                      color: AppColors.ink,
                      fontSize: 14,
                      height: 1.3,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                  const SizedBox(height: 6),
                  Row(
                    children: [
                      Text(
                        money(product['priceLow'] ?? product['retailPrice']),
                        style: const TextStyle(
                          color: AppColors.brandBlue,
                          fontSize: 15,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      const Spacer(),
                      if (product['needleCount'] != null)
                        Text(
                          '${product['needleCount']}针',
                          style: const TextStyle(
                            color: AppColors.inkSoft,
                            fontSize: 11,
                          ),
                        ),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  static String sellerFallbackName(Map<String, dynamic> product) =>
      '${product['spuNo'] ?? '袜子'}';
}

class EmptyState extends StatelessWidget {
  final String text;
  final IconData icon;
  final Widget? action;

  const EmptyState({
    super.key,
    required this.text,
    this.icon = Icons.inbox_outlined,
    this.action,
  });

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 44, color: AppColors.inkSoft.withOpacity(0.6)),
            const SizedBox(height: 12),
            Text(
              text,
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.bodySmall,
            ),
            if (action != null) ...[
              const SizedBox(height: 16),
              action!,
            ],
          ],
        ),
      ),
    );
  }
}

/// 统一异步视图：loading / error / data。
Widget asyncView<T>(
  AsyncValue<T> value,
  Widget Function(T data) builder, {
  Widget? loading,
  void Function()? onRetry,
}) {
  return value.when(
    data: builder,
    loading: () =>
        loading ?? const Center(child: CircularProgressIndicator(strokeWidth: 2)),
    error: (error, stack) => EmptyState(
      icon: Icons.wifi_off_outlined,
      text: '$error',
      action: onRetry == null
          ? null
          : OutlinedButton(onPressed: onRetry, child: const Text('重试')),
    ),
  );
}

class PriceText extends StatelessWidget {
  final dynamic value;
  final double fontSize;

  const PriceText({super.key, required this.value, this.fontSize = 18});

  @override
  Widget build(BuildContext context) {
    return Text(
      money(value),
      style: TextStyle(
        color: AppColors.brandBlue,
        fontSize: fontSize,
        fontWeight: FontWeight.w700,
      ),
    );
  }
}

class InfoRow extends StatelessWidget {
  final String label;
  final String value;

  const InfoRow({super.key, required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 88,
            child: Text(label, style: Theme.of(context).textTheme.bodySmall),
          ),
          Expanded(
            child: Text(
              value,
              style: const TextStyle(color: AppColors.ink, fontSize: 13, height: 1.5),
            ),
          ),
        ],
      ),
    );
  }
}

/// 显示 SnackBar 的小工具。
void showToast(BuildContext context, String message) {
  ScaffoldMessenger.of(context)
    ..hideCurrentSnackBar()
    ..showSnackBar(SnackBar(content: Text(message)));
}
