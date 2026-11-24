import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../core/api_client.dart';
import '../../core/formatters.dart';
import '../../core/providers.dart';
import '../../core/theme.dart';
import '../../widgets/common.dart';

class FavoritesPage extends ConsumerWidget {
  const FavoritesPage({super.key});

  Future<void> _remove(
    WidgetRef ref,
    BuildContext context,
    int spuId,
  ) async {
    try {
      await ref.read(apiClientProvider).delete('/member/favorite/$spuId');
      ref.invalidate(favoritesProvider);
      ref.invalidate(profileProvider);
    } on ApiException catch (e) {
      if (context.mounted) {
        showToast(context, e.message);
      }
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final favorites = ref.watch(favoritesProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('我的收藏')),
      body: asyncView(
        favorites,
        (list) {
          if (list.isEmpty) {
            return const EmptyState(
              icon: Icons.favorite_border,
              text: '还没有收藏，遇到喜欢的袜子就点个心吧',
            );
          }
          return ListView.separated(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
            itemCount: list.length,
            separatorBuilder: (context, index) => const SizedBox(height: 12),
            itemBuilder: (context, index) {
              final item = list[index];
              return InkWell(
                onTap: () => context.push('/product/${item['spuId']}'),
                borderRadius: BorderRadius.circular(16),
                child: Container(
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(color: AppColors.line),
                  ),
                  child: Row(
                    children: [
                      NetworkPhoto(
                        url: '',
                        prompt: '${asText(item['name'], fallback: 'socks')} socks',
                        width: 72,
                        height: 72,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              asText(item['name']),
                              maxLines: 2,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                color: AppColors.ink,
                                fontSize: 14,
                                height: 1.35,
                              ),
                            ),
                            const SizedBox(height: 4),
                            Text(
                              '货号 ${asText(item['spuNo'])}',
                              style: const TextStyle(
                                color: AppColors.inkSoft,
                                fontSize: 11,
                              ),
                            ),
                            const SizedBox(height: 6),
                            PriceText(value: item['priceLow'], fontSize: 15),
                          ],
                        ),
                      ),
                      IconButton(
                        tooltip: '取消收藏',
                        onPressed: () =>
                            _remove(ref, context, asInt(item['spuId'])),
                        icon: const Icon(
                          Icons.delete_outline,
                          size: 18,
                          color: AppColors.inkSoft,
                        ),
                      ),
                    ],
                  ),
                ),
              );
            },
          );
        },
        onRetry: () => ref.invalidate(favoritesProvider),
      ),
    );
  }
}
