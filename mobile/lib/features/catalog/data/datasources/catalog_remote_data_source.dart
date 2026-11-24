import 'package:dio/dio.dart';
import 'package:flutter/foundation.dart';
import '../../../../core/constants/api_constants.dart';
import '../../../../core/network/error_interceptor.dart';
import '../models/product_model.dart';

List<ProductModel> parseProductModelsIsolate(List<Object?> rawList) {
  return rawList
      .whereType<Map<String, Object?>>()
      .map(ProductModel.fromJson)
      .toList();
}

abstract class CatalogRemoteDataSource {
  Future<List<ProductModel>> fetchCatalog();
}

class CatalogRemoteDataSourceImpl implements CatalogRemoteDataSource {
  const CatalogRemoteDataSourceImpl(this._dio);

  final Dio _dio;

  @override
  Future<List<ProductModel>> fetchCatalog() async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.get<Map<String, Object?>>(ApiConstants.catalogEndpoint);
      final Map<String, Object?> data =
          response.data ?? const <String, Object?>{};
      final Object? rawProducts = data['productos'];
      if (rawProducts is! List<Object?>) {
        return const <ProductModel>[];
      }
      if (rawProducts.length > 500) {
        return await compute(parseProductModelsIsolate, rawProducts);
      }
      return parseProductModelsIsolate(rawProducts);
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }
}
