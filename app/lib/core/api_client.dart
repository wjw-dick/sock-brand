import 'dart:async';

import 'package:dio/dio.dart';

import 'config.dart';

/// 业务/网络统一异常。
class ApiException implements Exception {
  final int code;
  final String message;

  const ApiException(this.code, this.message);

  /// 后端业务码：请先登录 / 登录过期。
  bool get isAuthError => code == 40101 || code == 40103;

  @override
  String toString() => message;
}

/// 把 Dio 异常、后端 Result 错误转成可读的 ApiException。
ApiException toApiException(Object error) {
  if (error is ApiException) {
    return error;
  }
  if (error is DioException) {
    final inner = error.error;
    if (inner is ApiException) {
      return inner;
    }
    final data = error.response?.data;
    if (data is Map) {
      final code = data['code'];
      final message = data['message'];
      return ApiException(
        code is num ? code.toInt() : (error.response?.statusCode ?? -1),
        (message == null || '$message'.isEmpty) ? '请求失败' : '$message',
      );
    }
    switch (error.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.sendTimeout:
      case DioExceptionType.receiveTimeout:
        return const ApiException(-1, '网络连接超时，请稍后重试');
      case DioExceptionType.connectionError:
        return const ApiException(-1, '网络不可用，请检查网络后重试');
      case DioExceptionType.cancel:
        return const ApiException(-1, '请求已取消');
      case DioExceptionType.badCertificate:
        return const ApiException(-1, '安全证书校验失败');
      case DioExceptionType.badResponse:
        final status = error.response?.statusCode;
        return ApiException(status ?? -1, '服务异常（HTTP $status）');
      case DioExceptionType.unknown:
        return const ApiException(-1, '网络异常，请稍后重试');
    }
  }
  return const ApiException(-1, '操作失败，请稍后重试');
}

/// Dio 封装：注入 token / tenantCode，统一解包 Result，统一错误。
class ApiClient {
  final Dio dio;

  ApiClient({
    required String? Function() tokenProvider,
    required String Function() tenantCodeProvider,
    void Function()? onUnauthorized,
  }) : dio = Dio(
          BaseOptions(
            baseUrl: AppConfig.baseUrl,
            connectTimeout: const Duration(seconds: 12),
            receiveTimeout: const Duration(seconds: 20),
            sendTimeout: const Duration(seconds: 20),
            headers: const {'Accept': 'application/json'},
          ),
        ) {
    dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) {
          final token = tokenProvider();
          if (token != null && token.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $token';
          }
          options.headers['X-Tenant-Code'] = tenantCodeProvider();
          handler.next(options);
        },
        onResponse: (response, handler) {
          final body = response.data;
          if (body is Map) {
            final rawCode = body['code'];
            final code = rawCode is num ? rawCode.toInt() : 0;
            if (rawCode != null && code != 0) {
              final apiError = ApiException(
                code,
                '${body['message'] ?? '请求失败'}',
              );
              if (apiError.isAuthError) {
                onUnauthorized?.call();
              }
              handler.reject(
                DioException(
                  requestOptions: response.requestOptions,
                  response: response,
                  type: DioExceptionType.badResponse,
                  error: apiError,
                ),
              );
              return;
            }
            response.data = body['data'];
          }
          handler.next(response);
        },
      ),
    );
  }

  Future<dynamic> get(String path, {Map<String, dynamic>? query}) async {
    try {
      final response = await dio.get<dynamic>(path, queryParameters: query);
      return response.data;
    } catch (e) {
      throw toApiException(e);
    }
  }

  Future<dynamic> post(String path, {Object? data}) async {
    try {
      final response = await dio.post<dynamic>(path, data: data);
      return response.data;
    } catch (e) {
      throw toApiException(e);
    }
  }

  Future<dynamic> delete(String path) async {
    try {
      final response = await dio.delete<dynamic>(path);
      return response.data;
    } catch (e) {
      throw toApiException(e);
    }
  }
}
