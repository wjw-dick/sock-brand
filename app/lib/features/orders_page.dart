import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

const List<MapEntry<String?, String>> _tabs = [
  MapEntry(null, '全部'),
  MapEntry('PENDING_PAY', '待付款'),
  MapEntry('PAID', '待发货'),
  MapEntry('SHIPPED', '待收货'),
  MapEntry('FINISHED', '已完成'),
];

class OrdersPage extends ConsumerStatefulWidget {
  const OrdersPage({super.key});

  @override
  ConsumerState<OrdersPage> createState() => _OrdersPageState();
}

class _OrdersPageState extends ConsumerState<OrdersPage> {
  String? _status;

  @override
  Widget build(BuildContext context) {
    final orders = ref.watch(ordersProvider(_status));
    return Scaffold(
      appBar: AppBar(title: const Text('我的订单')),
      body: Column(
        children: [
          SizedBox(
            height: 48,
            child: ListView(
              scrollDirection: Axis.horizontal,
              padding: const EdgeInsets.symmetric(horizontal: 16),
              children: [
                for (final tab in _tabs) ...[
                  ChoiceChip(
                    label: Text(tab.value),
                    selected: _status == tab.key,
                    showCheckmark: false,
                    selectedColor: AppColors.ink,
                    backgroundColor: Colors.white,
                    side: BorderSide(
                      color: _status == tab.key ? AppColors.ink : AppColors.line,
                    ),
                    labelStyle: TextStyle(
                      color: _status == tab.key ? Colors.white : AppColors.ink,
                      fontSize: 12,
                    ),
                    onSelected: (_) => setState(() => _status = tab.key),
                  ),
                  const SizedBox(width: 8),
                ],
              ],
            ),
          ),
          Expanded(
            child: asyncView(
              orders,
              (pageData) {
                if (pageData.list.isEmpty) {
                  return const EmptyState(
                    icon: Icons.receipt_long_outlined,
                    text: '暂无订单，去首页看看吧',
                  );
                }
                return RefreshIndicator(
                  color: AppColors.brandBlue,
                  onRefresh: () async {
                    ref.invalidate(ordersProvider(_status));
                    await ref.read(ordersProvider(_status).future);
                  },
                  child: ListView.separated(
                    padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
                    itemCount: pageData.list.length,
                    separatorBuilder: (context, index) => const SizedBox(height: 12),
                    itemBuilder: (context, index) {
                      final order = pageData.list[index];
                      return _OrderCard(
                        order: order,
                        onTap: () => context.push('/orders/${order['id']}'),
                      );
                    },
                  ),
                );
              },
              onRetry: () => ref.invalidate(ordersProvider(_status)),
            ),
          ),
        ],
      ),
    );
  }
}

class _OrderCard extends StatelessWidget {
  final Map<String, dynamic> order;
  final VoidCallback onTap;

  const _OrderCard({required this.order, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final items = asMapList(order['items']);
    final first = items.isEmpty ? <String, dynamic>{} : items.first;
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(16),
      child: Container(
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: AppColors.line),
        ),
        child: Column(
          children: [
            Row(
              children: [
                Text(
                  '订单 ${asText(order['orderNo'])}',
                  style: const TextStyle(
                    color: AppColors.inkSoft,
                    fontSize: 11,
                  ),
                ),
                const Spacer(),
                Text(
                  orderStatusText(order['status']),
                  style: const TextStyle(
                    color: AppColors.brandBlue,
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                NetworkPhoto(
                  url: asText(first['imageUrl'], fallback: ''),
                  prompt: '${asText(first['spuName'], fallback: 'socks')} socks',
                  width: 64,
                  height: 64,
                  borderRadius: BorderRadius.circular(10),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        asText(first['spuName'], fallback: '订单商品'),
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(
                          color: AppColors.ink,
                          fontSize: 13,
                          height: 1.35,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        '共 ${asInt(order['itemCount'])} 件',
                        style: const TextStyle(
                          color: AppColors.inkSoft,
                          fontSize: 11,
                        ),
                      ),
                    ],
                  ),
                ),
                Column(
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    PriceText(value: order['payableAmount'], fontSize: 15),
                    const SizedBox(height: 4),
                    Text(
                      asText(order['createdAt'], fallback: ''),
                      style: const TextStyle(
                        color: AppColors.inkSoft,
                        fontSize: 10,
                      ),
                    ),
                  ],
                ),
              ],
            ),
            if (asMapList(order['refunds']).isNotEmpty) ...[
              const SizedBox(height: 8),
              Row(
                children: [
                  const Icon(
                    Icons.assignment_return_outlined,
                    size: 14,
                    color: AppColors.inkSoft,
                  ),
                  const SizedBox(width: 4),
                  Text(
                    '售后 ${refundStatusText(asMapList(order['refunds']).first['status'])}',
                    style: const TextStyle(
                      color: AppColors.inkSoft,
                      fontSize: 11,
                    ),
                  ),
                ],
              ),
            ],
          ],
        ),
      ),
    );
  }
}
