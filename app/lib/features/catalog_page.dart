import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/formatters.dart';
import '../core/providers.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

class CatalogPage extends ConsumerStatefulWidget {
  const CatalogPage({super.key});

  @override
  ConsumerState<CatalogPage> createState() => _CatalogPageState();
}

class _CatalogPageState extends ConsumerState<CatalogPage> {
  final TextEditingController _keyword = TextEditingController();
  int? _expandedCategory;

  @override
  void initState() {
    super.initState();
    _keyword.text = ref.read(productQueryProvider).keyword;
  }

  @override
  void dispose() {
    _keyword.dispose();
    super.dispose();
  }

  void _apply({int? categoryId, bool clearCategory = false, int page = 1}) {
    final current = ref.read(productQueryProvider);
    ref.read(productQueryProvider.notifier).state = current.copyWith(
      categoryId: categoryId,
      clearCategory: clearCategory,
      keyword: _keyword.text,
      page: page,
    );
  }

  void _changePage(int page) {
    final current = ref.read(productQueryProvider);
    ref.read(productQueryProvider.notifier).state =
        current.copyWith(page: page < 1 ? 1 : page);
  }

  @override
  Widget build(BuildContext context) {
    final categories = ref.watch(categoriesProvider);
    final products = ref.watch(productsProvider);
    final query = ref.watch(productQueryProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('分类 / 搜索'),
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(60),
          child: Padding(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
            child: TextField(
              controller: _keyword,
              textInputAction: TextInputAction.search,
              onSubmitted: (value) => _apply(clearCategory: true),
              decoration: InputDecoration(
                hintText: '搜索袜子 / 货号',
                prefixIcon: const Icon(Icons.search, size: 20),
                suffixIcon: IconButton(
                  icon: const Icon(Icons.arrow_forward, size: 18),
                  onPressed: () => _apply(clearCategory: true),
                ),
              ),
            ),
          ),
        ),
      ),
      body: Column(
        children: [
          SizedBox(
            height: 46,
            child: asyncView(
              categories,
              (list) => ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 16),
                children: [
                  _CategoryChip(
                    label: '全部',
                    selected: query.categoryId == null,
                    onTap: () => _apply(clearCategory: true),
                  ),
                  for (final category in list) ...[
                    const SizedBox(width: 8),
                    _CategoryChip(
                      label: asText(category['name']),
                      selected: query.categoryId == asInt(category['id']),
                      onTap: () {
                        final id = asInt(category['id']);
                        setState(() {
                          _expandedCategory =
                              _expandedCategory == id ? null : id;
                        });
                        _apply(categoryId: id);
                      },
                    ),
                  ],
                ],
              ),
              loading: const SizedBox.shrink(),
            ),
          ),
          if (_expandedCategory != null)
            SizedBox(
              height: 36,
              child: categories.maybeWhen(
                data: (list) {
                  final target = list.firstWhere(
                    (element) => asInt(element['id']) == _expandedCategory,
                    orElse: () => <String, dynamic>{},
                  );
                  final children = childrenOf(target);
                  if (children.isEmpty) {
                    return const SizedBox.shrink();
                  }
                  return ListView.separated(
                    scrollDirection: Axis.horizontal,
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    itemCount: children.length,
                    separatorBuilder: (context, index) => const SizedBox(width: 8),
                    itemBuilder: (context, index) {
                      final child = children[index];
                      return ActionChip(
                        label: Text(
                          asText(child['name']),
                          style: const TextStyle(fontSize: 12),
                        ),
                        backgroundColor: Colors.white,
                        side: const BorderSide(color: AppColors.line),
                        onPressed: () => _apply(categoryId: asInt(child['id'])),
                      );
                    },
                  );
                },
                orElse: () => const SizedBox.shrink(),
              ),
            ),
          Expanded(
            child: asyncView(
              products,
              (pageData) {
                if (pageData.list.isEmpty) {
                  return const EmptyState(
                    text: '没有找到相关商品，换个关键词试试',
                    icon: Icons.search_off,
                  );
                }
                return RefreshIndicator(
                  color: AppColors.brandBlue,
                  onRefresh: () async {
                    ref.invalidate(productsProvider);
                    await ref.read(productsProvider.future);
                  },
                  child: ListView(
                    padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
                    children: [
                      GridView.builder(
                        shrinkWrap: true,
                        physics: const NeverScrollableScrollPhysics(),
                        itemCount: pageData.list.length,
                        gridDelegate:
                            const SliverGridDelegateWithFixedCrossAxisCount(
                          crossAxisCount: 2,
                          crossAxisSpacing: 12,
                          mainAxisSpacing: 12,
                          childAspectRatio: 0.68,
                        ),
                        itemBuilder: (context, index) {
                          final product = pageData.list[index];
                          return ProductCard(
                            product: product,
                            onTap: () =>
                                context.push('/product/${product['id']}'),
                          );
                        },
                      ),
                      const SizedBox(height: 16),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          OutlinedButton(
                            onPressed: pageData.page <= 1
                                ? null
                                : () => _changePage(pageData.page - 1),
                            child: const Text('上一页'),
                          ),
                          Padding(
                            padding: const EdgeInsets.symmetric(horizontal: 14),
                            child: Text(
                              '${pageData.page} / ${_pageCount(pageData)} · 共 ${pageData.total} 件',
                              style: Theme.of(context).textTheme.bodySmall,
                            ),
                          ),
                          OutlinedButton(
                            onPressed: pageData.hasNext
                                ? () => _changePage(pageData.page + 1)
                                : null,
                            child: const Text('下一页'),
                          ),
                        ],
                      ),
                    ],
                  ),
                );
              },
              onRetry: () => ref.invalidate(productsProvider),
            ),
          ),
        ],
      ),
    );
  }

  int _pageCount(PageData data) {
    if (data.size <= 0) {
      return 1;
    }
    final count = (data.total + data.size - 1) ~/ data.size;
    return count < 1 ? 1 : count;
  }
}

class _CategoryChip extends StatelessWidget {
  final String label;
  final bool selected;
  final VoidCallback onTap;

  const _CategoryChip({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return ChoiceChip(
      label: Text(label),
      selected: selected,
      onSelected: (_) => onTap(),
      showCheckmark: false,
      selectedColor: AppColors.ink,
      backgroundColor: Colors.white,
      side: BorderSide(color: selected ? AppColors.ink : AppColors.line),
      labelStyle: TextStyle(
        color: selected ? Colors.white : AppColors.ink,
        fontSize: 12,
      ),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
    );
  }
}
