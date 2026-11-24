import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/formatters.dart';
import '../../core/providers.dart';
import '../../core/theme.dart';
import '../../widgets/common.dart';

class PointsPage extends ConsumerWidget {
  const PointsPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final profile = ref.watch(profileProvider);
    final logs = ref.watch(pointsLogsProvider);
    final points = asInt(asMap(profile.valueOrNull)['points']);

    return Scaffold(
      appBar: AppBar(title: const Text('积分明细')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
        children: [
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              gradient: const LinearGradient(
                colors: [Color(0xFF1C1B19), Color(0xFF3A3833)],
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
              ),
              borderRadius: BorderRadius.circular(18),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  '当前积分',
                  style: TextStyle(color: Color(0xFFD8D2C7), fontSize: 12),
                ),
                const SizedBox(height: 6),
                Text(
                  '$points',
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 34,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                const SizedBox(height: 6),
                const Text(
                  '消费 1 元累积 1 积分，100 积分可抵扣 1 元（演示规则）',
                  style: TextStyle(color: Color(0xFFD8D2C7), fontSize: 11),
                ),
              ],
            ),
          ),
          const SectionHeader(title: '收支记录', subtitle: '最近 50 条'),
          asyncView(
            logs,
            (list) {
              if (list.isEmpty) {
                return const EmptyState(
                  icon: Icons.stars_outlined,
                  text: '暂无积分记录',
                );
              }
              return Container(
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.line),
                ),
                child: Column(
                  children: [
                    for (final log in list) ...[
                      ListTile(
                        leading: Container(
                          width: 34,
                          height: 34,
                          decoration: BoxDecoration(
                            color: AppColors.blueSoft,
                            borderRadius: BorderRadius.circular(10),
                          ),
                          child: Icon(
                            asInt(log['points']) >= 0
                                ? Icons.add
                                : Icons.remove,
                            size: 18,
                            color: AppColors.brandBlue,
                          ),
                        ),
                        title: Text(
                          asText(log['remark'], fallback: '积分变动'),
                          style: const TextStyle(fontSize: 13),
                        ),
                        subtitle: Text(
                          asText(log['createdAt'], fallback: ''),
                          style: const TextStyle(fontSize: 10),
                        ),
                        trailing: Text(
                          '${asInt(log['points']) >= 0 ? '+' : ''}${asInt(log['points'])}',
                          style: TextStyle(
                            color: asInt(log['points']) >= 0
                                ? AppColors.brandBlue
                                : AppColors.inkSoft,
                            fontSize: 14,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ),
                      if (log != list.last) const Divider(height: 1),
                    ],
                  ],
                ),
              );
            },
            onRetry: () => ref.invalidate(pointsLogsProvider),
          ),
        ],
      ),
    );
  }
}
