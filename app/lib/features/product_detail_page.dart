import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/api_client.dart';
import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

class ProductDetailPage extends ConsumerStatefulWidget {
  final int productId;

  const ProductDetailPage({super.key, required this.productId});

  @override
  ConsumerState<ProductDetailPage> createState() => _ProductDetailPageState();
}

class _ProductDetailPageState extends ConsumerState<ProductDetailPage> {
  final PageController _gallery = PageController();
  int _galleryIndex = 0;
  int? _colorId;
  int? _sizeId;
  int _qty = 1;
  bool _favorite = false;
  bool _adding = false;

  @override
  void dispose() {
    _gallery.dispose();
    super.dispose();
  }

  Map<String, dynamic>? _skuOf(
    List<Map<String, dynamic>> skus,
    int? colorId,
    int? sizeId,
  ) {
    for (final sku in skus) {
      final colorMatched = colorId == null || asInt(sku['colorId']) == colorId;
      final sizeMatched = sizeId == null || asInt(sku['sizeId']) == sizeId;
      if (colorMatched && sizeMatched) {
        return sku;
      }
    }
    return null;
  }

  void _ensureSelection(List<Map<String, dynamic>> skus) {
    if (_colorId == null && skus.isNotEmpty) {
      _colorId = asInt(skus.first['colorId']);
    }
    if (_sizeId == null) {
      for (final sku in skus) {
        if (asInt(sku['colorId']) == _colorId && asInt(sku['available']) > 0) {
          _sizeId = asInt(sku['sizeId']);
          break;
        }
      }
      if (_sizeId == null && skus.isNotEmpty) {
        _sizeId = asInt(skus.first['sizeId']);
      }
    }
  }

  Future<void> _addToCart({bool checkout = false}) async {
    final detail = ref.read(productProvider(widget.productId)).valueOrNull;
    if (detail == null) {
      return;
    }
    final skus = asMapList(detail['skus']);
    _ensureSelection(skus);
    final sku = _skuOf(skus, _colorId, _sizeId);
    if (sku == null) {
      showToast(context, '请选择颜色与尺码');
      return;
    }
    if (asInt(sku['available']) <= 0) {
      showToast(context, '该规格暂时缺货');
      return;
    }
    if (!ref.read(authProvider).isLoggedIn) {
      context.push('/login');
      return;
    }
    setState(() => _adding = true);
    try {
      await ref.read(apiClientProvider).post(
        '/member/cart/add',
        data: {'skuId': asInt(sku['id']), 'qty': _qty},
      );
      ref.invalidate(cartProvider);
      if (!mounted) {
        return;
      }
      if (checkout) {
        context.push('/checkout');
      } else {
        showToast(context, '已加入购物车');
      }
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    } finally {
      if (mounted) {
        setState(() => _adding = false);
      }
    }
  }

  Future<void> _toggleFavorite() async {
    if (!ref.read(authProvider).isLoggedIn) {
      context.push('/login');
      return;
    }
    final api = ref.read(apiClientProvider);
    try {
      if (_favorite) {
        await api.delete('/member/favorite/${widget.productId}');
      } else {
        await api.post('/member/favorite/${widget.productId}');
      }
      setState(() => _favorite = !_favorite);
      ref.invalidate(favoritesProvider);
      if (mounted) {
        showToast(context, _favorite ? '已收藏' : '已取消收藏');
      }
    } on ApiException catch (e) {
      if (mounted) {
        showToast(context, e.message);
      }
    }
  }

  void _openSizeAssistant(List<Map<String, dynamic>> sizes) {
    final controller = TextEditingController();
    String result = '输入脚长（cm），为你推荐合适的袜号';
    bool loading = false;

    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (sheetContext) {
        return StatefulBuilder(
          builder: (context, setSheetState) {
            Future<void> submit() async {
              final text = controller.text.trim();
              final foot = double.tryParse(text);
              if (foot == null) {
                setSheetState(() => result = '请输入数字脚长，例如 24.5');
                return;
              }
              setSheetState(() => loading = true);
              try {
                final data = asMap(
                  await ref.read(apiClientProvider).get(
                    '/mall/public/size/recommend',
                    query: {'footLength': foot},
                  ),
                );
                if (!sheetContext.mounted) {
                  return;
                }
                setSheetState(() {
                  result = asText(data['tip'], fallback: '暂无推荐');
                  loading = false;
                });
              } catch (e) {
                if (!sheetContext.mounted) {
                  return;
                }
                setSheetState(() {
                  result = '$e';
                  loading = false;
                });
              }
            }

            return Padding(
              padding: EdgeInsets.fromLTRB(
                20,
                20,
                20,
                20 + MediaQuery.of(context).viewInsets.bottom,
              ),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    '尺码助手',
                    style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 6),
                  const Text(
                    '赤脚站立测量脚跟到最长脚趾的距离；介于两码之间建议选大一码。',
                    style: TextStyle(color: AppColors.inkSoft, fontSize: 12),
                  ),
                  const SizedBox(height: 16),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: controller,
                          keyboardType:
                              const TextInputType.numberWithOptions(decimal: true),
                          decoration: const InputDecoration(
                            hintText: '脚长 cm',
                            isDense: true,
                          ),
                        ),
                      ),
                      const SizedBox(width: 10),
                      FilledButton(
                        onPressed: loading ? null : submit,
                        style: FilledButton.styleFrom(
                          minimumSize: const Size(88, 46),
                        ),
                        child: loading
                            ? const SizedBox(
                                width: 16,
                                height: 16,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2,
                                  color: Colors.white,
                                ),
                              )
                            : const Text('推荐'),
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: AppColors.blueSoft,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Text(
                      result,
                      style: const TextStyle(
                        color: AppColors.brandBlue,
                        fontSize: 13,
                        height: 1.5,
                      ),
                    ),
                  ),
                  if (sizes.isNotEmpty) ...[
                    const SizedBox(height: 16),
                    const Text(
                      '尺码表',
                      style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                    ),
                    const SizedBox(height: 8),
                    for (final size in sizes.take(5))
                      InfoRow(
                        label: asText(size['sizeName']),
                        value:
                            '脚长 ${asText(size['footMin'])}-${asText(size['footMax'])} cm · 鞋码 ${asText(size['shoeMin'])}-${asText(size['shoeMax'])}',
                      ),
                  ],
                ],
              ),
            );
          },
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final detail = ref.watch(productProvider(widget.productId));
    return Scaffold(
      body: asyncView(
        detail,
        (data) => _buildDetail(context, data),
        onRetry: () => ref.invalidate(productProvider(widget.productId)),
      ),
      bottomNavigationBar: detail.maybeWhen(
        data: (data) => _buildBottomBar(context, data),
        orElse: () => const SizedBox.shrink(),
      ),
    );
  }

  Widget _buildDetail(BuildContext context, Map<String, dynamic> data) {
    final images = asMapList(data['images']);
    final skus = asMapList(data['skus']);
    final colors = asMapList(data['colors']);
    final sizes = asMapList(data['sizes']);
    final fibers = asMapList(data['fibers']);
    final reviews = asMapList(data['reviews']);
    _ensureSelection(skus);
    final sku = asMap(_skuOf(skus, _colorId, _sizeId));
    final galleryUrls = images.isEmpty
        ? [asText(data['image'], fallback: '')]
        : images.map((e) => asText(e['url'], fallback: '')).toList();

    return CustomScrollView(
      slivers: [
        SliverAppBar(
          pinned: true,
          backgroundColor: AppColors.warmWhite,
          leading: IconButton(
            icon: const Icon(Icons.arrow_back),
            onPressed: () {
              if (context.canPop()) {
                context.pop();
              } else {
                context.go('/home');
              }
            },
          ),
          actions: [
            IconButton(
              icon: Icon(
                _favorite ? Icons.favorite : Icons.favorite_border,
                color: _favorite ? AppColors.brandBlue : AppColors.ink,
              ),
              onPressed: _toggleFavorite,
            ),
          ],
        ),
        SliverToBoxAdapter(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              AspectRatio(
                aspectRatio: 1,
                child: PageView.builder(
                  controller: _gallery,
                  itemCount: galleryUrls.length,
                  onPageChanged: (value) => setState(() => _galleryIndex = value),
                  itemBuilder: (context, index) {
                    return NetworkPhoto(
                      url: galleryUrls[index],
                      prompt: '${asText(data['name'], fallback: 'socks')} socks',
                    );
                  },
                ),
              ),
              if (galleryUrls.length > 1)
                Padding(
                  padding: const EdgeInsets.only(top: 10),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: List.generate(galleryUrls.length, (index) {
                      final active = index == _galleryIndex;
                      return AnimatedContainer(
                        duration: const Duration(milliseconds: 200),
                        margin: const EdgeInsets.symmetric(horizontal: 3),
                        width: active ? 16 : 6,
                        height: 6,
                        decoration: BoxDecoration(
                          color: active ? AppColors.ink : AppColors.line,
                          borderRadius: BorderRadius.circular(3),
                        ),
                      );
                    }),
                  ),
                ),
              Padding(
                padding: const EdgeInsets.fromLTRB(20, 18, 20, 0),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      asText(data['name']),
                      style: const TextStyle(
                        color: AppColors.ink,
                        fontSize: 22,
                        fontWeight: FontWeight.w700,
                        height: 1.35,
                      ),
                    ),
                    if (asText(data['nameEn'], fallback: '').isNotEmpty) ...[
                      const SizedBox(height: 4),
                      Text(
                        asText(data['nameEn'], fallback: ''),
                        style: const TextStyle(
                          color: AppColors.inkSoft,
                          fontSize: 11,
                          letterSpacing: 0.8,
                        ),
                      ),
                    ],
                    const SizedBox(height: 12),
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.end,
                      children: [
                        PriceText(
                          value: sku['retailPrice'] ?? data['priceLow'] ?? 0,
                          fontSize: 26,
                        ),
                        if (sku['memberPrice'] != null) ...[
                          const SizedBox(width: 10),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 8,
                              vertical: 3,
                            ),
                            decoration: BoxDecoration(
                              color: AppColors.blueSoft,
                              borderRadius: BorderRadius.circular(6),
                            ),
                            child: Text(
                              '会员价 ${money(sku['memberPrice'])}',
                              style: const TextStyle(
                                color: AppColors.brandBlue,
                                fontSize: 11,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ),
                        ],
                      ],
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        if (asInt(sku['available']) > 0)
                          const Text(
                            '现货充足',
                            style: TextStyle(
                              color: AppColors.brandBlue,
                              fontSize: 12,
                            ),
                          )
                        else
                          const Text(
                            '暂时缺货',
                            style: TextStyle(color: AppColors.danger, fontSize: 12),
                          ),
                        const SizedBox(width: 12),
                        Text(
                          '货号 ${asText(data['spuNo'])}',
                          style: const TextStyle(
                            color: AppColors.inkSoft,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              if (colors.isNotEmpty)
                Padding(
                  padding: const EdgeInsets.fromLTRB(20, 22, 20, 0),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text(
                        '颜色',
                        style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                      ),
                      const SizedBox(height: 10),
                      Wrap(
                        spacing: 10,
                        runSpacing: 10,
                        children: [
                          for (final color in colors)
                            _ColorOption(
                              label: asText(color['colorName']),
                              color: _parseColor(asText(color['rgb'], fallback: '')),
                              selected: asInt(color['id']) == _colorId,
                              onTap: () {
                                setState(() {
                                  _colorId = asInt(color['id']);
                                  _sizeId = null;
                                });
                              },
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
              if (sizes.isNotEmpty)
                Padding(
                  padding: const EdgeInsets.fromLTRB(20, 20, 20, 0),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          const Text(
                            '尺码',
                            style: TextStyle(
                              fontSize: 13,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                          const Spacer(),
                          TextButton.icon(
                            onPressed: () => _openSizeAssistant(sizes),
                            icon: const Icon(Icons.straighten, size: 16),
                            label: const Text(
                              '尺码助手',
                              style: TextStyle(fontSize: 12),
                            ),
                          ),
                        ],
                      ),
                      Wrap(
                        spacing: 8,
                        runSpacing: 8,
                        children: [
                          for (final size in sizes)
                            _SizeOption(
                              label: asText(size['sizeName']),
                              selected: asInt(size['id']) == _sizeId,
                              available: asInt(
                                    asMap(
                                      _skuOf(
                                        skus,
                                        _colorId,
                                        asInt(size['id']),
                                      ),
                                    )['available'],
                                  ) >
                                  0,
                              onTap: () =>
                                  setState(() => _sizeId = asInt(size['id'])),
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
              Padding(
                padding: const EdgeInsets.fromLTRB(20, 20, 20, 0),
                child: Row(
                  children: [
                    const Text(
                      '数量',
                      style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                    ),
                    const Spacer(),
                    _QtyStepper(
                      qty: _qty,
                      onChanged: (value) => setState(() => _qty = value),
                    ),
                  ],
                ),
              ),
              const SectionHeader(title: '商品参数', subtitle: '从纱线到成袜的细节'),
              Container(
                margin: const EdgeInsets.symmetric(horizontal: 20),
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.line),
                ),
                child: Column(
                  children: [
                    InfoRow(label: '针数', value: asText(data['needleCount'])),
                    InfoRow(label: '工艺', value: asText(data['craft'])),
                    InfoRow(label: '材质', value: asText(data['material'])),
                    InfoRow(label: '厚度', value: asText(data['thickness'])),
                    InfoRow(label: '季节', value: asText(data['season'])),
                    InfoRow(label: '适用场景', value: asText(data['scene'])),
                    InfoRow(label: '规格', value: asText(data['spec'])),
                    InfoRow(label: '产地', value: asText(data['origin'])),
                    InfoRow(label: '品牌', value: asText(data['brand'])),
                    InfoRow(label: '安全类别', value: asText(data['safetyCategory'])),
                    InfoRow(label: '执行标准', value: asText(data['execStandard'])),
                    InfoRow(label: '质量等级', value: asText(data['qualityGrade'])),
                  ],
                ),
              ),
              if (fibers.isNotEmpty) ...[
                const SectionHeader(title: '纤维含量', subtitle: '成分透明，穿着更安心'),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 20),
                  child: Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final fiber in fibers)
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 12,
                            vertical: 8,
                          ),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(color: AppColors.line),
                          ),
                          child: Text(
                            '${asText(fiber['fiberName'])} ${asText(fiber['percent'])}%',
                            style: const TextStyle(
                              color: AppColors.ink,
                              fontSize: 12,
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
              ],
              const SectionHeader(title: '洗护说明', subtitle: '正确洗护，延长陪伴'),
              Container(
                margin: const EdgeInsets.symmetric(horizontal: 20),
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: AppColors.blueSoft,
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Text(
                  asText(data['careMethod'], fallback: '30℃ 以下轻柔手洗，阴凉平铺晾干，避免漂白与高温熨烫。'),
                  style: const TextStyle(
                    color: AppColors.ink,
                    fontSize: 13,
                    height: 1.6,
                  ),
                ),
              ),
              const SectionHeader(title: '色差说明', subtitle: '屏幕与实物存在轻微差异'),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: Text(
                  asText(
                    data['colorDiffNotice'],
                    fallback: '因拍摄光线与屏幕显示差异，实物颜色可能与图片略有不同，以实物为准。',
                  ),
                  style: const TextStyle(
                    color: AppColors.inkSoft,
                    fontSize: 12,
                    height: 1.6,
                  ),
                ),
              ),
              if (asMapList(data['reviews']).isNotEmpty) ...[
                const SectionHeader(title: '用户评价', subtitle: '真实穿着反馈'),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 20),
                  child: Column(
                    children: [
                      for (final review in reviews.take(3))
                        Container(
                          width: double.infinity,
                          margin: const EdgeInsets.only(bottom: 10),
                          padding: const EdgeInsets.all(14),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(12),
                            border: Border.all(color: AppColors.line),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Row(
                                children: [
                                  const Icon(
                                    Icons.star,
                                    size: 14,
                                    color: AppColors.brandBlue,
                                  ),
                                  const SizedBox(width: 4),
                                  Text(
                                    '${asText(review['rating'], fallback: '5')} 分',
                                    style: const TextStyle(
                                      color: AppColors.ink,
                                      fontSize: 12,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 6),
                              Text(
                                asText(review['content'], fallback: '穿着舒适。'),
                                style: const TextStyle(
                                  color: AppColors.ink,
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
              ],
              const SizedBox(height: 28),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildBottomBar(BuildContext context, Map<String, dynamic> data) {
    final skus = asMapList(data['skus']);
    _ensureSelection(skus);
    final sku = asMap(_skuOf(skus, _colorId, _sizeId));
    final available = asInt(sku['available']) > 0;
    return SafeArea(
      top: false,
      child: Container(
        padding: const EdgeInsets.fromLTRB(16, 10, 16, 10),
        decoration: const BoxDecoration(
          color: Colors.white,
          border: Border(top: BorderSide(color: AppColors.line)),
        ),
        child: Row(
          children: [
            IconButton(
              onPressed: () => context.go('/cart'),
              icon: const Icon(Icons.shopping_bag_outlined),
              tooltip: '购物车',
            ),
            IconButton(
              onPressed: _toggleFavorite,
              icon: Icon(
                _favorite ? Icons.favorite : Icons.favorite_border,
                color: _favorite ? AppColors.brandBlue : AppColors.ink,
              ),
              tooltip: '收藏',
            ),
            const SizedBox(width: 8),
            Expanded(
              child: OutlinedButton(
                onPressed: (_adding || !available) ? null : () => _addToCart(),
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size.fromHeight(46),
                ),
                child: const Text('加入购物车'),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: FilledButton(
                onPressed: (_adding || !available)
                    ? null
                    : () => _addToCart(checkout: true),
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(46),
                ),
                child: _adding
                    ? const SizedBox(
                        width: 18,
                        height: 18,
                        child: CircularProgressIndicator(
                          strokeWidth: 2,
                          color: Colors.white,
                        ),
                      )
                    : const Text('立即购买'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _ColorOption extends StatelessWidget {
  final String label;
  final Color color;
  final bool selected;
  final VoidCallback onTap;

  const _ColorOption({
    required this.label,
    required this.color,
    required this.selected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
        decoration: BoxDecoration(
          color: selected ? AppColors.ink : Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: selected ? AppColors.ink : AppColors.line,
          ),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 14,
              height: 14,
              decoration: BoxDecoration(
                color: color,
                shape: BoxShape.circle,
                border: Border.all(color: AppColors.line),
              ),
            ),
            const SizedBox(width: 8),
            Text(
              label,
              style: TextStyle(
                color: selected ? Colors.white : AppColors.ink,
                fontSize: 12,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SizeOption extends StatelessWidget {
  final String label;
  final bool selected;
  final bool available;
  final VoidCallback onTap;

  const _SizeOption({
    required this.label,
    required this.selected,
    required this.available,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(10),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 9),
        decoration: BoxDecoration(
          color: selected ? AppColors.ink : Colors.white,
          borderRadius: BorderRadius.circular(10),
          border: Border.all(color: selected ? AppColors.ink : AppColors.line),
        ),
        child: Text(
          available ? label : '$label (缺货)',
          style: TextStyle(
            color: selected
                ? Colors.white
                : (available ? AppColors.ink : AppColors.inkSoft),
            fontSize: 12,
            decoration: available ? null : TextDecoration.lineThrough,
          ),
        ),
      ),
    );
  }
}

class _QtyStepper extends StatelessWidget {
  final int qty;
  final ValueChanged<int> onChanged;

  const _QtyStepper({required this.qty, required this.onChanged});

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: AppColors.line),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          IconButton(
            visualDensity: VisualDensity.compact,
            onPressed: qty <= 1 ? null : () => onChanged(qty - 1),
            icon: const Icon(Icons.remove, size: 16),
          ),
          SizedBox(
            width: 28,
            child: Text(
              '$qty',
              textAlign: TextAlign.center,
              style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
            ),
          ),
          IconButton(
            visualDensity: VisualDensity.compact,
            onPressed: () => onChanged(qty + 1),
            icon: const Icon(Icons.add, size: 16),
          ),
        ],
      ),
    );
  }
}

Color _parseColor(String rgb) {
  final value = rgb.trim();
  if (value.startsWith('#') && value.length >= 7) {
    final hex = value.substring(1, 7);
    final parsed = int.tryParse(hex, radix: 16);
    if (parsed != null) {
      return Color(0xFF000000 | parsed);
    }
  }
  final parts = value.split(',');
  if (parts.length == 3) {
    final r = int.tryParse(parts[0].trim());
    final g = int.tryParse(parts[1].trim());
    final b = int.tryParse(parts[2].trim());
    if (r != null && g != null && b != null) {
      return Color.fromARGB(255, r, g, b);
    }
  }
  return const Color(0xFFD8D2C7);
}
