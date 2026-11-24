import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/api_client.dart';
import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

class CartPage extends ConsumerWidget {
  const CartPage({super.key});

  Future<void> _updateQty(
    WidgetRef ref,
    BuildContext context,
    int cartId,
    int qty,
  ) async {
    if (qty < 1) {
      return;
    }
    try {
      await ref.read(apiClientProvider).post(
        '/member/cart/$cartId',
        data: {'qty': qty},
      );
      ref.invalidate(cartProvider);
    } on ApiException catch (e) {
      if (context.mounted) {
        showToast(context, e.message);
      }
    }
  }

  Future<void> _remove(
    WidgetRef ref,
    BuildContext context,
    int cartId,
  ) async {
    try {
      await ref.read(apiClientProvider).delete('/member/cart/$cartId');
      ref.invalidate(cartProvider);
    } on ApiException catch (e) {
      if (context.mounted) {
        showToast(context, e.message);
      }
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authProvider);
    if (!auth.isLoggedIn) {
      return Scaffold(
        appBar: AppBar(title: const Text('购物车')),
        body: EmptyState(
          icon: Icons.lock_outline,
          text: '登录后查看购物车与专属会员价',
          action: FilledButton(
            onPressed: () => context.push('/login'),
            style: FilledButton.styleFrom(minimumSize: const Size(160, 46)),
            child: const Text('去登录'),
          ),
        ),
      );
    }

    final cart = ref.watch(cartProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('购物车')),
      body: asyncView(
        cart,
        (items) {
          if (items.isEmpty) {
            return EmptyState(
              icon: Icons.shopping_bag_outlined,
              text: '购物车还是空的，去挑一双喜欢的袜子吧',
              action: OutlinedButton(
                onPressed: () => context.go('/home'),
                child: const Text('去逛逛'),
              ),
            );
          }
          return ListView.separated(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 100),
            itemCount: items.length,
            separatorBuilder: (context, index) => const SizedBox(height: 12),
            itemBuilder: (context, index) {
              final item = items[index];
              final price = item['memberPrice'] ?? item['retailPrice'];
              return Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.line),
                ),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    NetworkPhoto(
                      url: asText(item['imageUrl'], fallback: ''),
                      prompt: '${asText(item['spuName'], fallback: 'socks')} socks',
                      width: 84,
                      height: 84,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            asText(item['spuName']),
                            maxLines: 2,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(
                              color: AppColors.ink,
                              fontSize: 14,
                              fontWeight: FontWeight.w500,
                              height: 1.35,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            '规格 ${asText(item['skuCode'])}',
                            style: const TextStyle(
                              color: AppColors.inkSoft,
                              fontSize: 11,
                            ),
                          ),
                          const SizedBox(height: 8),
                          Row(
                            children: [
                              PriceText(value: price, fontSize: 16),
                              const Spacer(),
                              _CartQty(
                                qty: asInt(item['qty'], fallback: 1),
                                onChanged: (value) => _updateQty(
                                  ref,
                                  context,
                                  asInt(item['id']),
                                  value,
                                ),
                              ),
                            ],
                          ),
                          if (asInt(item['available']) <= 0)
                            const Padding(
                              padding: EdgeInsets.only(top: 4),
                              child: Text(
                                '该规格暂时缺货',
                                style: TextStyle(
                                  color: AppColors.danger,
                                  fontSize: 11,
                                ),
                              ),
                            ),
                        ],
                      ),
                    ),
                    IconButton(
                      visualDensity: VisualDensity.compact,
                      onPressed: () =>
                          _remove(ref, context, asInt(item['id'])),
                      icon: const Icon(
                        Icons.delete_outline,
                        size: 18,
                        color: AppColors.inkSoft,
                      ),
                    ),
                  ],
                ),
              );
            },
          );
        },
        onRetry: () => ref.invalidate(cartProvider),
      ),
      bottomNavigationBar: cart.maybeWhen(
        data: (items) {
          if (items.isEmpty) {
            return const SizedBox.shrink();
          }
          final total = items.fold<double>(
            0,
            (sum, item) =>
                sum +
                asDouble(item['memberPrice'] ?? item['retailPrice']) *
                    asInt(item['qty'], fallback: 1),
          );
          return SafeArea(
            top: false,
            child: Container(
              padding: const EdgeInsets.fromLTRB(20, 12, 20, 12),
              decoration: const BoxDecoration(
                color: Colors.white,
                border: Border(top: BorderSide(color: AppColors.line)),
              ),
              child: Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Row(
                          children: [
                            const Text(
                              '合计 ',
                              style: TextStyle(
                                color: AppColors.inkSoft,
                                fontSize: 12,
                              ),
                            ),
                            Text(
                              '¥${total.toStringAsFixed(2)}',
                              style: const TextStyle(
                                color: AppColors.brandBlue,
                                fontSize: 20,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 2),
                        const Text(
                          '满 99 元免运费（模拟）',
                          style: TextStyle(
                            color: AppColors.inkSoft,
                            fontSize: 10,
                          ),
                        ),
                      ],
                    ),
                  ),
                  FilledButton(
                    onPressed: () => context.push('/checkout'),
                    style: FilledButton.styleFrom(
                      minimumSize: const Size(132, 46),
                    ),
                    child: Text('去结算 (${items.length})'),
                  ),
                ],
              ),
            ),
          );
        },
        orElse: () => const SizedBox.shrink(),
      ),
    );
  }
}

class _CartQty extends StatelessWidget {
  final int qty;
  final ValueChanged<int> onChanged;

  const _CartQty({required this.qty, required this.onChanged});

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: AppColors.line),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          InkWell(
            onTap: qty <= 1 ? null : () => onChanged(qty - 1),
            child: const Padding(
              padding: EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              child: Icon(Icons.remove, size: 14),
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 4),
            child: Text('$qty', style: const TextStyle(fontSize: 12)),
          ),
          InkWell(
            onTap: () => onChanged(qty + 1),
            child: const Padding(
              padding: EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              child: Icon(Icons.add, size: 14),
            ),
          ),
        ],
      ),
    );
  }
}
