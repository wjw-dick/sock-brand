import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'app.dart';
import 'core/auth_store.dart';
import 'core/providers.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final authStore = AuthStore();
  await authStore.init();
  runApp(
    ProviderScope(
      overrides: [authStoreProvider.overrideWithValue(authStore)],
      child: const SockBrandApp(),
    ),
  );
}
