import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/api_client.dart';
import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

class CheckoutPage extends ConsumerStatefulWidget {
  const CheckoutPage({super.key});

  @override
  ConsumerState<CheckoutPage> createState() => _CheckoutPageState();
}

class _CheckoutPageState extends ConsumerState<CheckoutPage> {
  final TextEditingController _remark = TextEditingController();
  int? _addressId;
  bool _submitting = false;

  @override
  void dispose() {
    _remark.dispose();
    super.dispose();
  }

  int? _effectiveAddressId(List<Map<String, dynamic>> addresses) {
    if (_addressId != null) {
      return _addressId;
    }
    for (final address in addresses) {
      if (asInt(address['isDefault']) == 1) {
        return asInt(address['id']);
      }
    }
    return addresses.isEmpty ? null : asInt(addresses.first['id']);
  }

  Future<void> _pickAddress(List<Map<String, dynamic>> addresses) async {
    final selected = await showModalBottomSheet<int>(
      context: context,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (sheetContext) {
        return SafeArea(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Padding(
                padding: EdgeInsets.fromLTRB(20, 20, 20, 10),
                child: Text(
                  '选择收货地址',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.w600),
                ),
              ),
              Flexible(
                child: ListView.builder(
                  shrinkWrap: true,
                  itemCount: addresses.length,
                  itemBuilder: (context, index) {
                    final address = addresses[index];
                    return ListTile(
                      title: Text(
                        '${asText(address['receiver'])}  ${asText(address['phone'])}',
                        style: const TextStyle(fontSize: 14),
                      ),
                      subtitle: Text(
                        '${asText(address['province'], fallback: '')}${asText(address['city'], fallback: '')}${asText(address['district'], fallback: '')}${asText(address['detail'], fallback: '')}',
                        style: const TextStyle(fontSize: 12),
                      ),
                      trailing: asInt(address['isDefault']) == 1
                          ? const Text(
                              '默认',
                              style: TextStyle(
                                color: AppColors.brandBlue,
                                fontSize: 11,
                              ),
                            )
                          : null,
                      onTap: () =>
                          Navigator.of(sheetContext).pop(asInt(address['id'])),
                    );
                  },
                ),
              ),
              ListTile(
                leading: const Icon(Icons.add, size: 20),
                title: const Text('新增地址', style: TextStyle(fontSize: 14)),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  context.push('/member/addresses');
                },
              ),
            ],
          ),
        );
      },
    );
    if (selected != null) {
      setState(() => _addressId = selected);
    }
  }

  Future<void> _submit(
    List<Map<String, dynamic>> items,
    int? addressId,
  ) async {
    if (items.isEmpty) {
      showToast(context, '购物车为空');
      return;
    }
    if (addressId == null) {
      showToast(context, '请先添加收货地址');
      return;
    }
    for (final item in items) {
      if (asInt(item['available']) <= 0) {
        showToast(context, '${asText(item['spuName'])} 暂时缺货');
        return;
      }
    }
    setState(() => _submitting = true);
    final api = ref.read(apiClientProvider);
    try {
      final order = asMap(
        await api.post(
          '/mall/order/create',
          data: {
            'items': items
                .map(
                  (item) => {
                    'skuId': asInt(item['skuId']),
                    'qty': asInt(item['qty'], fallback: 1),
                  },
                )
                .toList(),
            'addressId': addressId,
            'remark': _remark.text.trim(),
            'source': 'APP',
          },
        ),
      );
      final orderId = asInt(order['id']);
      if (orderId <= 0) {
        throw const ApiException(-1, '下单失败：未返回订单号');
      }
      await api.post('/mall/order/$orderId/pay');
      for (final item in items) {
        try {
          await api.delete('/member/cart/${asInt(item['id'])}');
        } catch (_) {
          // 清空购物车失败不影响下单结果。
        }
      }
      ref.invalidate(cartProvider);
      ref.invalidate(ordersProvider);
      if (!mounted) {
        return;
      }
      await showDialog<void>(
        context: context,
        barrierDismissible: false,
        builder: (dialogContext) => AlertDialog(
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
          title: const Text('支付成功'),
          content: Text(
            '订单 ${asText(order['orderNo'])} 已完成模拟支付，我们会尽快为你发货。',
            style: const TextStyle(fontSize: 13, height: 1.5),
          ),
          actions: [
            FilledButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('查看订单'),
            ),
          ],
        ),
      );
      if (mounted) {
        context.go('/orders/$orderId');
      }
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    } catch (e) {
      if (mounted) {
        showToast(context, '$e');
      }
    } finally {
      if (mounted) {
        setState(() => _submitting = false);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final cart = ref.watch(cartProvider);
    final addresses = ref.watch(addressesProvider);
    final items = cart.valueOrNull ?? <Map<String, dynamic>>[];
    final addressList = addresses.valueOrNull ?? <Map<String, dynamic>>[];
    final addressId = _effectiveAddressId(addressList);
    final total = items.fold<double>(
      0,
      (sum, item) =>
          sum +
          asDouble(item['memberPrice'] ?? item['retailPrice']) *
              asInt(item['qty'], fallback: 1),
    );
    final freight = total >= 99 ? 0.0 : (total > 0 ? 8.0 : 0.0);

    return Scaffold(
      appBar: AppBar(title: const Text('确认订单')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
        children: [
          InkWell(
            onTap: addressList.isEmpty
                ? () => context.push('/member/addresses')
                : () => _pickAddress(addressList),
            borderRadius: BorderRadius.circular(16),
            child: Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: AppColors.line),
              ),
              child: addressId == null
                  ? const Row(
                      children: [
                        Icon(Icons.add_location_alt_outlined, color: AppColors.inkSoft),
                        SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            '添加收货地址',
                            style: TextStyle(color: AppColors.inkSoft, fontSize: 13),
                          ),
                        ),
                        Icon(Icons.chevron_right, color: AppColors.inkSoft),
                      ],
                    )
                  : _AddressPreview(
                      address: addressList.firstWhere(
                        (element) => asInt(element['id']) == addressId,
                        orElse: () => addressList.first,
                      ),
                    ),
            ),
          ),
          const SizedBox(height: 12),
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppColors.line),
            ),
            child: Column(
              children: [
                for (final item in items) ...[
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      NetworkPhoto(
                        url: asText(item['imageUrl'], fallback: ''),
                        prompt: '${asText(item['spuName'], fallback: 'socks')} socks',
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
                              asText(item['spuName']),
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
                              '${asText(item['skuCode'])} × ${asInt(item['qty'], fallback: 1)}',
                              style: const TextStyle(
                                color: AppColors.inkSoft,
                                fontSize: 11,
                              ),
                            ),
                          ],
                        ),
                      ),
                      PriceText(
                        value:
                            asDouble(item['memberPrice'] ?? item['retailPrice']) *
                                asInt(item['qty'], fallback: 1),
                        fontSize: 14,
                      ),
                    ],
                  ),
                  if (item != items.last) const Divider(height: 24),
                ],
              ],
            ),
          ),
          const SizedBox(height: 12),
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppColors.line),
            ),
            child: Column(
              children: [
                _summaryRow('商品金额', money(total)),
                const SizedBox(height: 8),
                _summaryRow('运费', freight == 0 ? '免运费' : money(freight)),
                const SizedBox(height: 8),
                _summaryRow('优惠', '会员价已生效'),
                const Divider(height: 24),
                Row(
                  children: [
                    const Text(
                      '应付金额',
                      style: TextStyle(
                        color: AppColors.ink,
                        fontSize: 14,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const Spacer(),
                    PriceText(value: total + freight, fontSize: 22),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppColors.line),
            ),
            child: TextField(
              controller: _remark,
              maxLines: 2,
              decoration: const InputDecoration(
                hintText: '订单备注（选填）',
                border: InputBorder.none,
                enabledBorder: InputBorder.none,
                focusedBorder: InputBorder.none,
                filled: false,
                contentPadding: EdgeInsets.zero,
              ),
            ),
          ),
          const SizedBox(height: 16),
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color: AppColors.blueSoft,
              borderRadius: BorderRadius.circular(12),
            ),
            child: const Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Icon(Icons.info_outline, size: 16, color: AppColors.brandBlue),
                SizedBox(width: 8),
                Expanded(
                  child: Text(
                    '演示环境使用模拟支付，提交后订单将直接标记为已支付。',
                    style: TextStyle(
                      color: AppColors.brandBlue,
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
      bottomNavigationBar: SafeArea(
        top: false,
        child: Container(
          padding: const EdgeInsets.fromLTRB(20, 10, 20, 10),
          decoration: const BoxDecoration(
            color: Colors.white,
            border: Border(top: BorderSide(color: AppColors.line)),
          ),
          child: Row(
            children: [
              Expanded(
                child: Text(
                  '共 ${items.length} 件 · 应付 ${money(total + freight)}',
                  style: const TextStyle(
                    color: AppColors.ink,
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              FilledButton(
                onPressed: _submitting || items.isEmpty
                    ? null
                    : () => _submit(items, addressId),
                style: FilledButton.styleFrom(minimumSize: const Size(140, 46)),
                child: _submitting
                    ? const SizedBox(
                        width: 18,
                        height: 18,
                        child: CircularProgressIndicator(
                          strokeWidth: 2,
                          color: Colors.white,
                        ),
                      )
                    : const Text('提交订单'),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _summaryRow(String label, String value) {
    return Row(
      children: [
        Text(
          label,
          style: const TextStyle(color: AppColors.inkSoft, fontSize: 13),
        ),
        const Spacer(),
        Text(
          value,
          style: const TextStyle(color: AppColors.ink, fontSize: 13),
        ),
      ],
    );
  }
}

class _AddressPreview extends StatelessWidget {
  final Map<String, dynamic> address;

  const _AddressPreview({required this.address});

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Icon(Icons.location_on_outlined, color: AppColors.brandBlue),
        const SizedBox(width: 10),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                '${asText(address['receiver'])}  ${asText(address['phone'])}',
                style: const TextStyle(
                  color: AppColors.ink,
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                '${asText(address['province'], fallback: '')}${asText(address['city'], fallback: '')}${asText(address['district'], fallback: '')}${asText(address['detail'], fallback: '')}',
                style: const TextStyle(
                  color: AppColors.inkSoft,
                  fontSize: 12,
                  height: 1.4,
                ),
              ),
            ],
          ),
        ),
        const Icon(Icons.chevron_right, color: AppColors.inkSoft),
      ],
    );
  }
}
