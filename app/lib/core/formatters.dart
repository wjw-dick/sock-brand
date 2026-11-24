/// 轻量数据转换与展示工具（后端返回 Map/List 结构）。
Map<String, dynamic> asMap(dynamic value) {
  if (value is Map) {
    return Map<String, dynamic>.from(value);
  }
  return <String, dynamic>{};
}

List<Map<String, dynamic>> asMapList(dynamic value) {
  if (value is List) {
    return value
        .whereType<Map>()
        .map((e) => Map<String, dynamic>.from(e))
        .toList();
  }
  return <Map<String, dynamic>>[];
}

String asText(dynamic value, {String fallback = '-'}) {
  if (value == null) {
    return fallback;
  }
  final text = '$value'.trim();
  return text.isEmpty ? fallback : text;
}

int asInt(dynamic value, {int fallback = 0}) {
  if (value is num) {
    return value.toInt();
  }
  return int.tryParse('$value') ?? fallback;
}

double asDouble(dynamic value, {double fallback = 0}) {
  if (value is num) {
    return value.toDouble();
  }
  return double.tryParse('$value') ?? fallback;
}

String money(dynamic value) {
  final amount = asDouble(value);
  return '¥${amount.toStringAsFixed(2)}';
}

/// 分页结果（/mall/public/products、/mall/order/page）。
class PageData {
  final List<Map<String, dynamic>> list;
  final int total;
  final int page;
  final int size;

  const PageData({
    required this.list,
    required this.total,
    required this.page,
    required this.size,
  });

  factory PageData.fromJson(dynamic json) {
    final map = asMap(json);
    return PageData(
      list: asMapList(map['list']),
      total: asInt(map['total']),
      page: asInt(map['page'], fallback: 1),
      size: asInt(map['size'], fallback: 20),
    );
  }

  bool get hasNext => page * size < total;
}

const Map<String, String> orderStatusLabels = {
  'PENDING_PAY': '待付款',
  'PAID': '待发货',
  'PICKING': '配货中',
  'SHIPPED': '待收货',
  'FINISHED': '已完成',
  'CANCELLED': '已取消',
  'AFTER_SALE': '售后中',
};

String orderStatusText(dynamic status) {
  final key = asText(status, fallback: '');
  return orderStatusLabels[key] ?? (key.isEmpty ? '-' : key);
}

String refundStatusText(dynamic status) {
  switch (asText(status, fallback: '')) {
    case 'APPLYING':
      return '待审核';
    case 'WAIT_RETURN':
      return '待寄回';
    case 'REFUNDED':
      return '已退款';
    case 'REJECTED':
      return '已驳回';
    default:
      return asText(status);
  }
}

List<Map<String, dynamic>> childrenOf(Map<String, dynamic> node) =>
    asMapList(node['children']);
