import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api_client.dart';
import '../../core/formatters.dart';
import '../../core/providers.dart';
import '../../core/theme.dart';
import '../../widgets/common.dart';

class AddressesPage extends ConsumerStatefulWidget {
  const AddressesPage({super.key});

  @override
  ConsumerState<AddressesPage> createState() => _AddressesPageState();
}

class _AddressesPageState extends ConsumerState<AddressesPage> {
  final TextEditingController _receiver = TextEditingController();
  final TextEditingController _phone = TextEditingController();
  final TextEditingController _province = TextEditingController();
  final TextEditingController _city = TextEditingController();
  final TextEditingController _district = TextEditingController();
  final TextEditingController _detail = TextEditingController();
  bool _isDefault = false;

  @override
  void dispose() {
    _receiver.dispose();
    _phone.dispose();
    _province.dispose();
    _city.dispose();
    _district.dispose();
    _detail.dispose();
    super.dispose();
  }

  Future<void> _edit(Map<String, dynamic>? address) async {
    final data = address ?? <String, dynamic>{};
    _receiver.text = asText(data['receiver'], fallback: '');
    _phone.text = asText(data['phone'], fallback: '');
    _province.text = asText(data['province'], fallback: '');
    _city.text = asText(data['city'], fallback: '');
    _district.text = asText(data['district'], fallback: '');
    _detail.text = asText(data['detail'], fallback: '');
    _isDefault = asInt(data['isDefault']) == 1;

    final saved = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setDialogState) {
          return AlertDialog(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
            title: Text(address == null ? '新增收货地址' : '编辑收货地址'),
            content: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  TextField(
                    controller: _receiver,
                    decoration: const InputDecoration(
                      hintText: '收货人',
                      isDense: true,
                    ),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _phone,
                    keyboardType: TextInputType.phone,
                    decoration: const InputDecoration(
                      hintText: '手机号',
                      isDense: true,
                    ),
                  ),
                  const SizedBox(height: 10),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _province,
                          decoration: const InputDecoration(
                            hintText: '省',
                            isDense: true,
                          ),
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: TextField(
                          controller: _city,
                          decoration: const InputDecoration(
                            hintText: '市',
                            isDense: true,
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _district,
                    decoration: const InputDecoration(
                      hintText: '区 / 县',
                      isDense: true,
                    ),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _detail,
                    maxLines: 2,
                    decoration: const InputDecoration(
                      hintText: '详细地址',
                      isDense: true,
                    ),
                  ),
                  const SizedBox(height: 8),
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: const Text(
                      '设为默认地址',
                      style: TextStyle(fontSize: 13),
                    ),
                    value: _isDefault,
                    onChanged: (value) =>
                        setDialogState(() => _isDefault = value),
                  ),
                ],
              ),
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.of(dialogContext).pop(false),
                child: const Text('取消'),
              ),
              FilledButton(
                onPressed: () => Navigator.of(dialogContext).pop(true),
                child: const Text('保存'),
              ),
            ],
          );
        },
      ),
    );

    if (saved != true) {
      return;
    }
    if (_receiver.text.trim().isEmpty || _phone.text.trim().isEmpty) {
      if (mounted) {
        showToast(context, '收货人与手机号不能为空');
      }
      return;
    }
    try {
      await ref.read(apiClientProvider).post(
        '/member/address/save',
        data: {
          if (address != null) 'id': asInt(address['id']),
          'receiver': _receiver.text.trim(),
          'phone': _phone.text.trim(),
          'province': _province.text.trim(),
          'city': _city.text.trim(),
          'district': _district.text.trim(),
          'detail': _detail.text.trim(),
          'isDefault': _isDefault,
        },
      );
      ref.invalidate(addressesProvider);
      if (mounted) {
        showToast(context, '地址已保存');
      }
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    }
  }

  Future<void> _remove(int id) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        title: const Text('删除地址'),
        content: const Text('确定删除该收货地址吗？', style: TextStyle(fontSize: 13)),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('取消'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('删除'),
          ),
        ],
      ),
    );
    if (confirmed != true) {
      return;
    }
    try {
      await ref.read(apiClientProvider).delete('/member/address/$id');
      ref.invalidate(addressesProvider);
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final addresses = ref.watch(addressesProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('收货地址')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _edit(null),
        backgroundColor: AppColors.ink,
        foregroundColor: Colors.white,
        icon: const Icon(Icons.add, size: 20),
        label: const Text('新增地址'),
      ),
      body: asyncView(
        addresses,
        (list) {
          if (list.isEmpty) {
            return const EmptyState(
              icon: Icons.location_on_outlined,
              text: '还没有收货地址，点击右下角新增',
            );
          }
          return ListView.separated(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
            itemCount: list.length,
            separatorBuilder: (context, index) => const SizedBox(height: 12),
            itemBuilder: (context, index) {
              final address = list[index];
              return Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(
                    color: asInt(address['isDefault']) == 1
                        ? AppColors.brandBlue
                        : AppColors.line,
                  ),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Text(
                          asText(address['receiver']),
                          style: const TextStyle(
                            color: AppColors.ink,
                            fontSize: 14,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        const SizedBox(width: 10),
                        Text(
                          asText(address['phone']),
                          style: const TextStyle(
                            color: AppColors.inkSoft,
                            fontSize: 12,
                          ),
                        ),
                        const Spacer(),
                        if (asInt(address['isDefault']) == 1)
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 8,
                              vertical: 3,
                            ),
                            decoration: BoxDecoration(
                              color: AppColors.blueSoft,
                              borderRadius: BorderRadius.circular(20),
                            ),
                            child: const Text(
                              '默认',
                              style: TextStyle(
                                color: AppColors.brandBlue,
                                fontSize: 10,
                              ),
                            ),
                          ),
                      ],
                    ),
                    const SizedBox(height: 6),
                    Text(
                      '${asText(address['province'], fallback: '')}${asText(address['city'], fallback: '')}${asText(address['district'], fallback: '')}${asText(address['detail'], fallback: '')}',
                      style: const TextStyle(
                        color: AppColors.inkSoft,
                        fontSize: 12,
                        height: 1.5,
                      ),
                    ),
                    const SizedBox(height: 10),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        TextButton(
                          onPressed: () => _edit(address),
                          child: const Text('编辑', style: TextStyle(fontSize: 12)),
                        ),
                        TextButton(
                          onPressed: () => _remove(asInt(address['id'])),
                          child: const Text(
                            '删除',
                            style: TextStyle(
                              fontSize: 12,
                              color: AppColors.danger,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              );
            },
          );
        },
        onRetry: () => ref.invalidate(addressesProvider),
      ),
    );
  }
}
