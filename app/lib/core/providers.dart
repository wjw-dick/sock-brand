import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'api_client.dart';
import 'auth_store.dart';
import 'formatters.dart';

/// 由 main() 在启动时 override 为已完成 init 的实例。
final authStoreProvider = Provider<AuthStore>((ref) {
  throw UnimplementedError('authStoreProvider 必须在 ProviderScope 中 override');
});

final apiClientProvider = Provider<ApiClient>((ref) {
  final store = ref.watch(authStoreProvider);
  return ApiClient(
    tokenProvider: () => store.token,
    tenantCodeProvider: () => store.tenantCode,
    onUnauthorized: store.clear,
  );
});

// ----------------------------- 登录态 -----------------------------

class AuthState {
  final String? token;
  final int? memberId;
  final String nickname;
  final String phone;

  const AuthState({
    this.token,
    this.memberId,
    this.nickname = '袜粉',
    this.phone = '',
  });

  bool get isLoggedIn => token != null && token!.isNotEmpty;

  factory AuthState.fromStore(AuthStore store) {
    return AuthState(
      token: store.token,
      memberId: store.memberId,
      nickname: store.nickname,
      phone: store.phone,
    );
  }
}

class AuthNotifier extends StateNotifier<AuthState> {
  final AuthStore _store;
  final ApiClient _api;

  AuthNotifier(this._store, this._api) : super(AuthState.fromStore(_store));

  Future<void> login(String phone, String code) async {
    final data = await _api.post(
      '/auth/member/login',
      data: {
        'tenantCode': _store.tenantCode,
        'phone': phone,
        'code': code,
      },
    );
    final map = asMap(data);
    final token = asText(map['token'], fallback: '');
    if (token.isEmpty) {
      throw const ApiException(-1, '登录失败：未返回 token');
    }
    final memberId = map['memberId'] is num
        ? (map['memberId'] as num).toInt()
        : null;
    final nickname = asText(map['nickname'], fallback: '袜粉');
    await _store.save(
      token: token,
      memberId: memberId,
      nickname: nickname,
      phone: phone,
    );
    state = AuthState(
      token: token,
      memberId: memberId,
      nickname: nickname,
      phone: phone,
    );
  }

  Future<void> logout() async {
    try {
      await _api.post('/auth/logout');
    } catch (_) {
      // 本地登出优先，忽略服务端失败。
    }
    await _store.clear();
    state = const AuthState();
  }
}

final authProvider = StateNotifierProvider<AuthNotifier, AuthState>((ref) {
  return AuthNotifier(
    ref.watch(authStoreProvider),
    ref.watch(apiClientProvider),
  );
});

// ----------------------------- 公共数据 -----------------------------

final homeProvider = FutureProvider<Map<String, dynamic>>((ref) async {
  final api = ref.watch(apiClientProvider);
  return asMap(await api.get('/mall/public/home'));
});

final categoriesProvider =
    FutureProvider<List<Map<String, dynamic>>>((ref) async {
  final home = await ref.watch(homeProvider.future);
  return asMapList(home['categories']);
});

class ProductQuery {
  final int? categoryId;
  final String keyword;
  final int page;

  const ProductQuery({this.categoryId, this.keyword = '', this.page = 1});

  ProductQuery copyWith({
    int? categoryId,
    String? keyword,
    int? page,
    bool clearCategory = false,
  }) {
    return ProductQuery(
      categoryId: clearCategory ? null : (categoryId ?? this.categoryId),
      keyword: keyword ?? this.keyword,
      page: page ?? this.page,
    );
  }

  @override
  bool operator ==(Object other) =>
      other is ProductQuery &&
      other.categoryId == categoryId &&
      other.keyword == keyword &&
      other.page == page;

  @override
  int get hashCode => Object.hash(categoryId, keyword, page);
}

final productQueryProvider =
    StateProvider<ProductQuery>((ref) => const ProductQuery());

final productsProvider = FutureProvider<PageData>((ref) async {
  final query = ref.watch(productQueryProvider);
  final api = ref.watch(apiClientProvider);
  final data = await api.get(
    '/mall/public/products',
    query: {
      'page': query.page,
      'size': 20,
      if (query.categoryId != null) 'categoryId': query.categoryId,
      if (query.keyword.trim().isNotEmpty) 'keyword': query.keyword.trim(),
    },
  );
  return PageData.fromJson(data);
});

final productProvider =
    FutureProvider.family<Map<String, dynamic>, int>((ref, id) async {
  final api = ref.watch(apiClientProvider);
  return asMap(await api.get('/mall/public/product/$id'));
});

// ----------------------------- 会员数据 -----------------------------

final profileProvider = FutureProvider<Map<String, dynamic>>((ref) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return <String, dynamic>{};
  }
  final api = ref.watch(apiClientProvider);
  return asMap(await api.get('/member/profile'));
});

final cartProvider = FutureProvider<List<Map<String, dynamic>>>((ref) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return <Map<String, dynamic>>[];
  }
  final api = ref.watch(apiClientProvider);
  return asMapList(await api.get('/member/cart'));
});

final addressesProvider =
    FutureProvider<List<Map<String, dynamic>>>((ref) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return <Map<String, dynamic>>[];
  }
  final api = ref.watch(apiClientProvider);
  return asMapList(await api.get('/member/addresses'));
});

final couponsProvider =
    FutureProvider<List<Map<String, dynamic>>>((ref) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return <Map<String, dynamic>>[];
  }
  final api = ref.watch(apiClientProvider);
  return asMapList(await api.get('/member/coupons'));
});

final favoritesProvider =
    FutureProvider<List<Map<String, dynamic>>>((ref) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return <Map<String, dynamic>>[];
  }
  final api = ref.watch(apiClientProvider);
  return asMapList(await api.get('/member/favorites'));
});

final pointsLogsProvider =
    FutureProvider<List<Map<String, dynamic>>>((ref) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return <Map<String, dynamic>>[];
  }
  final api = ref.watch(apiClientProvider);
  return asMapList(await api.get('/member/points/logs'));
});

final ordersProvider =
    FutureProvider.family<PageData, String?>((ref, status) async {
  final auth = ref.watch(authProvider);
  if (!auth.isLoggedIn) {
    return const PageData(list: [], total: 0, page: 1, size: 20);
  }
  final api = ref.watch(apiClientProvider);
  final data = await api.get(
    '/mall/order/page',
    query: {
      'page': 1,
      'size': 20,
      if (status != null && status.isNotEmpty) 'status': status,
    },
  );
  return PageData.fromJson(data);
});

final orderDetailProvider =
    FutureProvider.family<Map<String, dynamic>, int>((ref, id) async {
  final api = ref.watch(apiClientProvider);
  return asMap(await api.get('/mall/order/$id'));
});

final sizeGuideProvider = FutureProvider<Map<String, dynamic>>((ref) async {
  final api = ref.watch(apiClientProvider);
  return asMap(await api.get('/mall/public/size-guide'));
});
