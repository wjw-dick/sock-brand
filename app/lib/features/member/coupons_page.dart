import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/formatters.dart';
import '../../core/providers.dart';
import '../../core/theme.dart';
import '../../widgets/common.dart';

class CouponsPage extends ConsumerWidget {
  const CouponsPage({super.key});

  String _statusText(String status) {
    switch (status) {
      case 'UNUSED':
        return '可使用';
      case 'USED':
        return '已使用';
      case 'EXPIRED':
        return '已过期';
      default:
        return status;
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final coupons = ref.watch(couponsProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('我的优惠券')),
      body: asyncView(
        coupons,
        (list) {
          if (list.isEmpty) {
            return const EmptyState(
              icon: Icons.confirmation_number_outlined,
              text: '暂无优惠券，关注会员活动领取',
            );
          }
          return ListView.separated(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
            itemCount: list.length,
            separatorBuilder: (context, index) => const SizedBox(height: 12),
            itemBuilder: (context, index) {
              final coupon = list[index];
              final template = asMap(coupon['template']);
              final type = asText(template['type'], fallback: 'FULL_REDUCTION');
              final status = asText(coupon['status'], fallback: 'UNUSED');
              final usable = status == 'UNUSED';
              final amount = type == 'DISCOUNT'
                  ? '${(asDouble(template['discountRate'], fallback: 1) * 10).toStringAsFixed(1)} 折'
                  : money(template['discountAmount']);
              return Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.line),
                ),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.center,
                  children: [
                    SizedBox(
                      width: 96,
                      child: Column(
                        children: [
                          Text(
                            amount,
                            style: TextStyle(
                              color: usable
                                  ? AppColors.brandBlue
                                  : AppColors.inkSoft,
                              fontSize: 22,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            type == 'FREIGHT'
                                ? '免运费'
                                : '满 ${money(template['thresholdAmount'])} 可用',
                            style: const TextStyle(
                              color: AppColors.inkSoft,
                              fontSize: 10,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Container(
                      width: 1,
                      height: 54,
                      margin: const EdgeInsets.symmetric(horizontal: 14),
                      color: AppColors.line,
                    ),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            asText(template['name'], fallback: '优惠券'),
                            style: const TextStyle(
                              color: AppColors.ink,
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            '有效期至 ${asText(template['endAt'], fallback: '长期有效')}',
                            style: const TextStyle(
                              color: AppColors.inkSoft,
                              fontSize: 10,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 4,
                      ),
                      decoration: BoxDecoration(
                        color: usable ? AppColors.blueSoft : AppColors.warmWhite,
                        borderRadius: BorderRadius.circular(20),
                      ),
                      child: Text(
                        _statusText(status),
                        style: TextStyle(
                          color: usable ? AppColors.brandBlue : AppColors.inkSoft,
                          fontSize: 10,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ),
                  ],
                ),
              );
            },
          );
        },
        onRetry: () => ref.invalidate(couponsProvider),
      ),
    );
  }
}
