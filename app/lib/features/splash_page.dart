import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/providers.dart';
import '../core/theme.dart';

class SplashPage extends ConsumerStatefulWidget {
  const SplashPage({super.key});

  @override
  ConsumerState<SplashPage> createState() => _SplashPageState();
}

class _SplashPageState extends ConsumerState<SplashPage> {
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    _timer = Timer(const Duration(milliseconds: 900), _next);
  }

  void _next() {
    if (!mounted) {
      return;
    }
    final loggedIn = ref.read(authStoreProvider).isLoggedIn;
    context.go(loggedIn ? '/home' : '/login');
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.warmWhite,
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Image.asset(
              'assets/brand-logo.png',
              height: 118,
              fit: BoxFit.contain,
            ),
            const SizedBox(height: 12),
            const Text(
              '一针一线，温暖日常',
              style: TextStyle(color: AppColors.inkSoft, fontSize: 13, letterSpacing: 1),
            ),
          ],
        ),
      ),
    );
  }
}
