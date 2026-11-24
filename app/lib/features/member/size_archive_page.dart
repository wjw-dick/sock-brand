import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api_client.dart';
import '../../core/formatters.dart';
import '../../core/providers.dart';
import '../../core/theme.dart';
import '../../widgets/common.dart';

class SizeArchivePage extends ConsumerStatefulWidget {
  const SizeArchivePage({super.key});

  @override
  ConsumerState<SizeArchivePage> createState() => _SizeArchivePageState();
}

class _SizeArchivePageState extends ConsumerState<SizeArchivePage> {
  final TextEditingController _footLength = TextEditingController();
  final TextEditingController _shoeSize = TextEditingController();
  bool _filled = false;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    final profile = ref.read(profileProvider).valueOrNull;
    _fill(profile);
  }

  void _fill(Map<String, dynamic>? profile) {
    if (_filled || profile == null || profile.isEmpty) {
      return;
    }
    final foot = profile['footLength'];
    final shoe = profile['shoeSize'];
    if (foot != null) {
      _footLength.text = '$foot';
    }
    if (shoe != null) {
      _shoeSize.text = '$shoe';
    }
    _filled = true;
  }

  @override
  void dispose() {
    _footLength.dispose();
    _shoeSize.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    final foot = double.tryParse(_footLength.text.trim());
    if (foot == null || foot < 10 || foot > 40) {
      showToast(context, '请输入正确的脚长（cm），例如 24.5');
      return;
    }
    setState(() => _saving = true);
    try {
      await ref.read(apiClientProvider).post(
        '/member/profile',
        data: {
          'footLength': foot,
          if (_shoeSize.text.trim().isNotEmpty)
            'shoeSize': int.tryParse(_shoeSize.text.trim()),
        },
      );
      ref.invalidate(profileProvider);
      if (mounted) {
        showToast(context, '尺码档案已保存');
      }
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    } finally {
      if (mounted) {
        setState(() => _saving = false);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    ref.listen<AsyncValue<Map<String, dynamic>>>(
      profileProvider,
      (previous, next) {
        if (!_filled && next.hasValue) {
          setState(() => _fill(next.valueOrNull));
        }
      },
    );
    final guide = ref.watch(sizeGuideProvider);
    final rawTips = asMap(guide.valueOrNull)['tips'];
    final tips = rawTips is List ? rawTips : const <dynamic>[];

    return Scaffold(
      appBar: AppBar(title: const Text('尺码档案')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
        children: [
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppColors.line),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  '我的脚部数据',
                  style: TextStyle(
                    color: AppColors.ink,
                    fontSize: 15,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                const SizedBox(height: 4),
                const Text(
                  '保存后，尺码助手与商品详情会优先参考你的数据。',
                  style: TextStyle(
                    color: AppColors.inkSoft,
                    fontSize: 11,
                    height: 1.5,
                  ),
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _footLength,
                        keyboardType:
                            const TextInputType.numberWithOptions(decimal: true),
                        decoration: const InputDecoration(
                          labelText: '脚长（cm）',
                          hintText: '如 24.5',
                          isDense: true,
                        ),
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: TextField(
                        controller: _shoeSize,
                        keyboardType: TextInputType.number,
                        decoration: const InputDecoration(
                          labelText: '常穿鞋码',
                          hintText: '如 39',
                          isDense: true,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                FilledButton(
                  onPressed: _saving ? null : _save,
                  child: _saving
                      ? const SizedBox(
                          width: 18,
                          height: 18,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                            color: Colors.white,
                          ),
                        )
                      : const Text('保存档案'),
                ),
              ],
            ),
          ),
          const SectionHeader(title: '测量建议'),
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: AppColors.blueSoft,
              borderRadius: BorderRadius.circular(16),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                for (final tip in tips)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 8),
                    child: Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const Text(
                          '· ',
                          style: TextStyle(color: AppColors.brandBlue),
                        ),
                        Expanded(
                          child: Text(
                            '$tip',
                            style: const TextStyle(
                              color: AppColors.ink,
                              fontSize: 12,
                              height: 1.5,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
          ),
          const SectionHeader(title: '尺码对照表', subtitle: '脚长与鞋码双维度'),
          asyncView(
            guide,
            (data) {
              final sizes = asMapList(data['sizes']);
              return Container(
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.line),
                ),
                child: Column(
                  children: [
                    for (final size in sizes) ...[
                      Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 16,
                          vertical: 10,
                        ),
                        child: Row(
                          children: [
                            SizedBox(
                              width: 74,
                              child: Text(
                                asText(size['sizeName']),
                                style: const TextStyle(
                                  color: AppColors.ink,
                                  fontSize: 13,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                            ),
                            Expanded(
                              child: Text(
                                '脚长 ${asText(size['footMin'])}-${asText(size['footMax'])} cm',
                                style: const TextStyle(
                                  color: AppColors.inkSoft,
                                  fontSize: 12,
                                ),
                              ),
                            ),
                            Text(
                              '鞋码 ${asText(size['shoeMin'])}-${asText(size['shoeMax'])}',
                              style: const TextStyle(
                                color: AppColors.inkSoft,
                                fontSize: 12,
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (size != sizes.last) const Divider(height: 1),
                    ],
                  ],
                ),
              );
            },
            onRetry: () => ref.invalidate(sizeGuideProvider),
          ),
        ],
      ),
    );
  }
}
