import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/api_client.dart';
import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

class OrderDetailPage extends ConsumerStatefulWidget {
  final int orderId;

  const OrderDetailPage({super.key, required this.orderId});

  @override
  ConsumerState<OrderDetailPage> createState() => _OrderDetailPageState();
}

class _OrderDetailPageState extends ConsumerState<OrderDetailPage> {
  bool _busy = false;

  Future<void> _run(Future<void> Function() action) async {
    setState(() => _busy = true);
    try {
      await action();
      ref.invalidate(orderDetailProvider(widget.orderId));
      ref.invalidate(ordersProvider);
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    } finally {
      if (mounted) {
        setState(() => _busy = false);
      }
    }
  }

  Future<void> _pay() async {
    await _run(() async {
      await ref
          .read(apiClientProvider)
          .post('/mall/order/${widget.orderId}/pay');
      if (mounted) {
        showToast(context, '模拟支付成功');
      }
    });
  }

  Future<void> _cancel() async {
    final confirmed = await _confirm('取消订单', '取消后库存将释放，确定取消吗？');
    if (!confirmed) {
      return;
    }
    await _run(() async {
      await ref
          .read(apiClientProvider)
          .post('/mall/order/${widget.orderId}/cancel');
      if (mounted) {
        showToast(context, '订单已取消');
      }
    });
  }

  Future<void> _confirmReceipt() async {
    final confirmed = await _confirm('确认收货', '确认已收到商品吗？');
    if (!confirmed) {
      return;
    }
    await _run(() async {
      await ref
          .read(apiClientProvider)
          .post('/mall/order/${widget.orderId}/confirm');
      if (mounted) {
        showToast(context, '已确认收货');
      }
    });
  }

  Future<bool> _confirm(String title, String content) async {
    final result = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        title: Text(title),
        content: Text(content, style: const TextStyle(fontSize: 13)),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('再想想'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('确定'),
          ),
        ],
      ),
    );
    return result ?? false;
  }

  Future<void> _applyRefund(double paidAmount) async {
    final reason = TextEditingController();
    String type = 'REFUND_ONLY';
    String reasonCategory = 'QUALITY';

    final submitted = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setDialogState) {
          return AlertDialog(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
            title: const Text('申请售后'),
            content: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    '售后类型',
                    style: TextStyle(fontSize: 12, color: AppColors.inkSoft),
                  ),
                  const SizedBox(height: 8),
                  Wrap(
                    spacing: 8,
                    children: [
                      ChoiceChip(
                        label: const Text('仅退款'),
                        selected: type == 'REFUND_ONLY',
                        onSelected: (_) =>
                            setDialogState(() => type = 'REFUND_ONLY'),
                      ),
                      ChoiceChip(
                        label: const Text('退货退款'),
                        selected: type == 'RETURN_REFUND',
                        onSelected: (_) =>
                            setDialogState(() => type = 'RETURN_REFUND'),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  const Text(
                    '问题类型',
                    style: TextStyle(fontSize: 12, color: AppColors.inkSoft),
                  ),
                  const SizedBox(height: 8),
                  Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final entry in const {
                        'QUALITY': '质量问题',
                        'SIZE': '尺码不合',
                        'LOGISTICS': '物流问题',
                        'OTHER': '其他',
                      }.entries)
                        ChoiceChip(
                          label: Text(entry.value),
                          selected: reasonCategory == entry.key,
                          onSelected: (_) => setDialogState(
                            () => reasonCategory = entry.key,
                          ),
                        ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  TextField(
                    controller: reason,
                    maxLines: 3,
                    decoration: const InputDecoration(
                      hintText: '请描述遇到的问题（选填）',
                    ),
                  ),
                  const SizedBox(height: 10),
                  Text(
                    '退款金额：${money(paidAmount)}（不超过实付金额）',
                    style: const TextStyle(
                      fontSize: 12,
                      color: AppColors.inkSoft,
                    ),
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
                child: const Text('提交申请'),
              ),
            ],
          );
        },
      ),
    );

    if (submitted != true) {
      return;
    }
    await _run(() async {
      await ref.read(apiClientProvider).post(
        '/mall/order/${widget.orderId}/refund',
        data: {
          'type': type,
          'reasonCategory': reasonCategory,
          'reason': reason.text.trim(),
          'amount': paidAmount,
        },
      );
      if (mounted) {
        showToast(context, '售后申请已提交，等待审核');
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final detail = ref.watch(orderDetailProvider(widget.orderId));
    return Scaffold(
      appBar: AppBar(title: const Text('订单详情')),
      body: asyncView(
        detail,
        (order) => _buildContent(order),
        onRetry: () => ref.invalidate(orderDetailProvider(widget.orderId)),
      ),
      bottomNavigationBar: detail.maybeWhen(
        data: (order) => _buildActions(order),
        orElse: () => const SizedBox.shrink(),
      ),
    );
  }

  Widget _buildContent(Map<String, dynamic> order) {
    final items = asMapList(order['items']);
    final payments = asMapList(order['payments']);
    final refunds = asMapList(order['refunds']);
    final status = asText(order['status'], fallback: '');
    final payStatus = asText(order['payStatus'], fallback: '');

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
      children: [
        Container(
          padding: const EdgeInsets.all(18),
          decoration: BoxDecoration(
            color: AppColors.ink,
            borderRadius: BorderRadius.circular(16),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                orderStatusText(status),
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 22,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const SizedBox(height: 6),
              Text(
                status == 'PENDING_PAY'
                    ? '请在 30 分钟内完成支付'
                    : (payStatus == 'PAID'
                        ? '支付已完成，等待仓库配货'
                        : '订单状态：${orderStatusText(status)}'),
                style: const TextStyle(
                  color: Color(0xFFD8D2C7),
                  fontSize: 12,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        _panel(
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Icon(Icons.location_on_outlined, color: AppColors.brandBlue),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      '${asText(order['receiverName'])}  ${asText(order['receiverPhone'])}',
                      style: const TextStyle(
                        color: AppColors.ink,
                        fontSize: 14,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      asText(order['receiverAddress']),
                      style: const TextStyle(
                        color: AppColors.inkSoft,
                        fontSize: 12,
                        height: 1.5,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        _panel(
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
                            '${asText(item['colorName'], fallback: '-')} / ${asText(item['sizeName'], fallback: '-')} × ${asInt(item['qty'])}',
                            style: const TextStyle(
                              color: AppColors.inkSoft,
                              fontSize: 11,
                            ),
                          ),
                        ],
                      ),
                    ),
                    PriceText(value: item['amount'], fontSize: 14),
                  ],
                ),
                if (item != items.last) const Divider(height: 24),
              ],
            ],
          ),
        ),
        const SizedBox(height: 12),
        _panel(
          child: Column(
            children: [
              InfoRow(label: '订单编号', value: asText(order['orderNo'])),
              InfoRow(label: '下单时间', value: asText(order['createdAt'])),
              InfoRow(label: '支付状态', value: payStatus),
              InfoRow(
                label: '商品金额',
                value: money(order['totalAmount']),
              ),
              InfoRow(
                label: '优惠金额',
                value: money(order['discountAmount']),
              ),
              InfoRow(label: '运费', value: money(order['freightAmount'])),
              const Divider(height: 20),
              Row(
                children: [
                  const Text(
                    '应付金额',
                    style: TextStyle(
                      color: AppColors.ink,
                      fontSize: 13,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const Spacer(),
                  PriceText(value: order['payableAmount'], fontSize: 20),
                ],
              ),
              if (asText(order['remark'], fallback: '').isNotEmpty) ...[
                const SizedBox(height: 10),
                InfoRow(label: '订单备注', value: asText(order['remark'])),
              ],
            ],
          ),
        ),
        if (payments.isNotEmpty) ...[
          const SectionHeader(title: '支付记录'),
          _panel(
            child: Column(
              children: [
                for (final payment in payments)
                  InfoRow(
                    label: asText(payment['payType'], fallback: '支付'),
                    value:
                        '${money(payment['amount'])} · ${asText(payment['payStatus'])} · ${asText(payment['paidAt'], fallback: '')}',
                  ),
              ],
            ),
          ),
        ],
        if (refunds.isNotEmpty) ...[
          const SectionHeader(title: '售后记录'),
          _panel(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                for (final refund in refunds)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Text(
                              '售后单 ${asText(refund['refundNo'])}',
                              style: const TextStyle(
                                color: AppColors.inkSoft,
                                fontSize: 11,
                              ),
                            ),
                            const Spacer(),
                            Text(
                              refundStatusText(refund['status']),
                              style: const TextStyle(
                                color: AppColors.brandBlue,
                                fontSize: 11,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 4),
                        Text(
                          '${money(refund['amount'])} · ${asText(refund['reason'], fallback: '未填写原因')}',
                          style: const TextStyle(
                            color: AppColors.ink,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
          ),
        ],
      ],
    );
  }

  Widget _panel({required Widget child}) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.line),
      ),
      child: child,
    );
  }

  Widget _buildActions(Map<String, dynamic> order) {
    final status = asText(order['status'], fallback: '');
    final canRefund = const {'PAID', 'SHIPPED', 'FINISHED', 'AFTER_SALE'}
        .contains(status);
    final canPay = status == 'PENDING_PAY';
    final canCancel = status == 'PENDING_PAY' || status == 'PAID';
    final canConfirm = status == 'SHIPPED';

    if (!canPay && !canCancel && !canRefund && !canConfirm) {
      return const SizedBox.shrink();
    }

    return SafeArea(
      top: false,
      child: Container(
        padding: const EdgeInsets.fromLTRB(16, 10, 16, 10),
        decoration: const BoxDecoration(
          color: Colors.white,
          border: Border(top: BorderSide(color: AppColors.line)),
        ),
        child: Wrap(
          alignment: WrapAlignment.end,
          spacing: 10,
          runSpacing: 8,
          children: [
            if (canCancel)
              OutlinedButton(
                onPressed: _busy ? null : _cancel,
                child: const Text('取消订单'),
              ),
            if (canRefund)
              OutlinedButton(
                onPressed:
                    _busy ? null : () => _applyRefund(asDouble(order['paidAmount'])),
                child: const Text('申请售后'),
              ),
            if (canConfirm)
              OutlinedButton(
                onPressed: _busy ? null : _confirmReceipt,
                child: const Text('确认收货'),
              ),
            if (canPay)
              FilledButton(
                onPressed: _busy ? null : _pay,
                style: FilledButton.styleFrom(
                  minimumSize: const Size(120, 44),
                ),
                child: const Text('去支付'),
              ),
          ],
        ),
      ),
    );
  }
}
