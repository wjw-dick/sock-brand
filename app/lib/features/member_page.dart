import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../services/push_service.dart';
import '../services/scan_service.dart';
import '../widgets/common.dart';

class MemberPage extends ConsumerWidget {
  const MemberPage({super.key});

  Future<void> _logout(BuildContext context, WidgetRef ref) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        title: const Text('退出登录'),
        content: const Text(
          '退出后需重新登录才能查看订单与会员权益。',
          style: TextStyle(fontSize: 13),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('取消'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('退出'),
          ),
        ],
      ),
    );
    if (confirmed != true) {
      return;
    }
    await ref.read(authProvider.notifier).logout();
    ref.invalidate(profileProvider);
    ref.invalidate(cartProvider);
    if (context.mounted) {
      context.go('/home');
    }
  }

  Future<void> _push(BuildContext context, WidgetRef ref) async {
    final service = ref.read(pushServiceProvider);
    await service.init();
    final granted = await service.requestPermission();
    if (!context.mounted) {
      return;
    }
    showToast(
      context,
      granted ? '推送权限已开启（演示）' : '推送 SDK 未接入，生产环境需配置厂商通道',
    );
  }

  Future<void> _scan(BuildContext context, WidgetRef ref) async {
    final code = await ref.read(scanServiceProvider).scan(context);
    if (!context.mounted) {
      return;
    }
    showToast(context, code == null ? '扫码插件未接入（占位）' : '扫码结果：$code');
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authProvider);
    if (!auth.isLoggedIn) {
      return Scaffold(
        appBar: AppBar(title: const Text('会员中心')),
        body: EmptyState(
          icon: Icons.person_outline,
          text: '登录后查看积分、优惠券与尺码档案',
          action: FilledButton(
            onPressed: () => context.push('/login'),
            style: FilledButton.styleFrom(minimumSize: const Size(160, 46)),
            child: const Text('去登录'),
          ),
        ),
      );
    }

    final profile = ref.watch(profileProvider);
    return Scaffold(
      appBar: AppBar(
        title: const Text('会员中心'),
        actions: [
          IconButton(
            tooltip: '设置',
            onPressed: () => _push(context, ref),
            icon: const Icon(Icons.notifications_none),
          ),
        ],
      ),
      body: RefreshIndicator(
        color: AppColors.brandBlue,
        onRefresh: () async {
          ref.invalidate(profileProvider);
          await ref.read(profileProvider.future);
        },
        child: asyncView(
          profile,
          (data) => _buildBody(context, ref, data),
          onRetry: () => ref.invalidate(profileProvider),
        ),
      ),
    );
  }

  Widget _buildBody(
    BuildContext context,
    WidgetRef ref,
    Map<String, dynamic> profile,
  ) {
    final nickname = asText(profile['nickname'], fallback: '袜粉');
    final level = asText(profile['level'], fallback: 'NORMAL');
    final points = asInt(profile['points']);
    final couponCount = asInt(profile['couponCount']);
    final favoriteCount = asInt(profile['favoriteCount']);

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 28),
      children: [
        Container(
          padding: const EdgeInsets.all(20),
          decoration: BoxDecoration(
            color: AppColors.ink,
            borderRadius: BorderRadius.circular(20),
          ),
          child: Column(
            children: [
              Row(
                children: [
                  Container(
                    width: 58,
                    height: 58,
                    decoration: BoxDecoration(
                      color: Colors.white.withOpacity(0.12),
                      shape: BoxShape.circle,
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      nickname.isEmpty ? '袜' : nickname.substring(0, 1),
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 22,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          nickname,
                          style: const TextStyle(
                            color: Colors.white,
                            fontSize: 18,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          '${_levelText(level)} · ${asText(profile['phone'], fallback: '')}',
                          style: const TextStyle(
                            color: Color(0xFFD8D2C7),
                            fontSize: 11,
                          ),
                        ),
                      ],
                    ),
                  ),
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 10,
                      vertical: 5,
                    ),
                    decoration: BoxDecoration(
                      color: AppColors.brandBlue,
                      borderRadius: BorderRadius.circular(20),
                    ),
                    child: const Text(
                      '会员',
                      style: TextStyle(
                        color: Colors.white,
                        fontSize: 10,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 18),
              Row(
                children: [
                  _stat('积分', '$points', () => context.push('/member/points')),
                  _divider(),
                  _stat('优惠券', '$couponCount',
                      () => context.push('/member/coupons')),
                  _divider(),
                  _stat('收藏', '$favoriteCount',
                      () => context.push('/member/favorites')),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        Container(
          decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: AppColors.line),
          ),
          child: Column(
            children: [
              _entry(
                icon: Icons.receipt_long_outlined,
                title: '我的订单',
                subtitle: '查看待付款、待收货与售后',
                onTap: () => context.push('/orders'),
              ),
              _entry(
                icon: Icons.straighten,
                title: '尺码档案',
                subtitle: '保存脚长与常穿鞋码，推荐更准确',
                onTap: () => context.push('/member/size-profile'),
              ),
              _entry(
                icon: Icons.location_on_outlined,
                title: '收货地址',
                subtitle: '管理常用地址与默认地址',
                onTap: () => context.push('/member/addresses'),
              ),
              _entry(
                icon: Icons.confirmation_number_outlined,
                title: '优惠券',
                subtitle: '满减、折扣与免运费券',
                onTap: () => context.push('/member/coupons'),
              ),
              _entry(
                icon: Icons.stars_outlined,
                title: '积分明细',
                subtitle: '消费与活动获得的积分',
                onTap: () => context.push('/member/points'),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        Container(
          decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: AppColors.line),
          ),
          child: Column(
            children: [
              _entry(
                icon: Icons.qr_code_scanner,
                title: '扫码',
                subtitle: '扫描商品码 / 订单码（占位）',
                onTap: () => _scan(context, ref),
              ),
              _entry(
                icon: Icons.notifications_active_outlined,
                title: '消息推送',
                subtitle: '开启到货、发货与优惠提醒（占位）',
                onTap: () => _push(context, ref),
              ),
              _entry(
                icon: Icons.verified_outlined,
                title: '品质与洗护',
                subtitle: '纤维含量、安全类别与色差说明',
                onTap: () => context.go('/home'),
              ),
            ],
          ),
        ),
        const SizedBox(height: 20),
        OutlinedButton(
          onPressed: () => _logout(context, ref),
          style: OutlinedButton.styleFrom(
            minimumSize: const Size.fromHeight(48),
            foregroundColor: AppColors.danger,
          ),
          child: const Text('退出登录'),
        ),
        const SizedBox(height: 14),
        const Center(
          child: Text(
            '孔雀鸟袜业 · 演示租户 demo',
            style: TextStyle(color: AppColors.inkSoft, fontSize: 10),
          ),
        ),
      ],
    );
  }

  Widget _stat(String label, String value, VoidCallback onTap) {
    return Expanded(
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(10),
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 6),
          child: Column(
            children: [
              Text(
                value,
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 20,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const SizedBox(height: 2),
              Text(
                label,
                style: const TextStyle(
                  color: Color(0xFFD8D2C7),
                  fontSize: 11,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _divider() {
    return Container(
      width: 1,
      height: 26,
      color: Colors.white.withOpacity(0.16),
    );
  }

  Widget _entry({
    required IconData icon,
    required String title,
    required String subtitle,
    required VoidCallback onTap,
  }) {
    return ListTile(
      onTap: onTap,
      leading: Container(
        width: 36,
        height: 36,
        decoration: BoxDecoration(
          color: AppColors.blueSoft,
          borderRadius: BorderRadius.circular(10),
        ),
        child: Icon(icon, size: 18, color: AppColors.brandBlue),
      ),
      title: Text(
        title,
        style: const TextStyle(
          color: AppColors.ink,
          fontSize: 14,
          fontWeight: FontWeight.w500,
        ),
      ),
      subtitle: Text(
        subtitle,
        style: const TextStyle(color: AppColors.inkSoft, fontSize: 11),
      ),
      trailing: const Icon(
        Icons.chevron_right,
        size: 18,
        color: AppColors.inkSoft,
      ),
    );
  }

  String _levelText(String level) {
    switch (level) {
      case 'SILVER':
        return '银卡会员';
      case 'GOLD':
        return '金卡会员';
      case 'BLACK':
        return '黑卡会员';
      default:
        return '普通会员';
    }
  }
}
