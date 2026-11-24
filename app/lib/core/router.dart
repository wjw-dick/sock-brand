import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/auth_store.dart';
import '../core/providers.dart';
import '../features/cart_page.dart';
import '../features/catalog_page.dart';
import '../features/checkout_page.dart';
import '../features/home_page.dart';
import '../features/login_page.dart';
import '../features/member/addresses_page.dart';
import '../features/member/coupons_page.dart';
import '../features/member/favorites_page.dart';
import '../features/member/points_page.dart';
import '../features/member/size_archive_page.dart';
import '../features/member_page.dart';
import '../features/order_detail_page.dart';
import '../features/orders_page.dart';
import '../features/product_detail_page.dart';
import '../features/shell_page.dart';
import '../features/splash_page.dart';

/// 需要登录的路由前缀。
const List<String> _protectedPrefixes = ['/cart', '/checkout', '/orders', '/member'];

bool _isProtected(String location) {
  for (final prefix in _protectedPrefixes) {
    if (location == prefix || location.startsWith('$prefix/')) {
      return true;
    }
  }
  return false;
}

GoRouter buildRouter(AuthStore store) {
  return GoRouter(
    initialLocation: '/splash',
    redirect: (context, state) {
      final location = state.uri.path;
      if (location == '/splash') {
        return null;
      }
      final loggedIn = store.isLoggedIn;
      if (location == '/login') {
        return loggedIn ? '/home' : null;
      }
      if (!loggedIn && _isProtected(location)) {
        return '/login';
      }
      return null;
    },
    routes: [
      GoRoute(path: '/splash', builder: (context, state) => const SplashPage()),
      GoRoute(path: '/login', builder: (context, state) => const LoginPage()),
      StatefulShellRoute.indexedStack(
        builder: (context, state, navigationShell) =>
            MainShell(navigationShell: navigationShell),
        branches: [
          StatefulShellBranch(
            routes: [
              GoRoute(path: '/home', builder: (context, state) => const HomePage()),
            ],
          ),
          StatefulShellBranch(
            routes: [
              GoRoute(
                path: '/catalog',
                builder: (context, state) => const CatalogPage(),
              ),
            ],
          ),
          StatefulShellBranch(
            routes: [
              GoRoute(path: '/cart', builder: (context, state) => const CartPage()),
            ],
          ),
          StatefulShellBranch(
            routes: [
              GoRoute(
                path: '/member',
                builder: (context, state) => const MemberPage(),
              ),
            ],
          ),
        ],
      ),
      GoRoute(
        path: '/product/:id',
        builder: (context, state) => ProductDetailPage(
          productId: int.tryParse(state.pathParameters['id'] ?? '') ?? 0,
        ),
      ),
      GoRoute(
        path: '/checkout',
        builder: (context, state) => const CheckoutPage(),
      ),
      GoRoute(
        path: '/orders',
        builder: (context, state) => const OrdersPage(),
      ),
      GoRoute(
        path: '/orders/:id',
        builder: (context, state) => OrderDetailPage(
          orderId: int.tryParse(state.pathParameters['id'] ?? '') ?? 0,
        ),
      ),
      GoRoute(
        path: '/member/points',
        builder: (context, state) => const PointsPage(),
      ),
      GoRoute(
        path: '/member/coupons',
        builder: (context, state) => const CouponsPage(),
      ),
      GoRoute(
        path: '/member/favorites',
        builder: (context, state) => const FavoritesPage(),
      ),
      GoRoute(
        path: '/member/addresses',
        builder: (context, state) => const AddressesPage(),
      ),
      GoRoute(
        path: '/member/size-profile',
        builder: (context, state) => const SizeArchivePage(),
      ),
    ],
  );
}

final routerProvider = Provider<GoRouter>((ref) {
  final store = ref.watch(authStoreProvider);
  return buildRouter(store);
});
