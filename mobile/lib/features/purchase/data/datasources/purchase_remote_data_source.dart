import 'package:dio/dio.dart';
import '../../../../core/constants/api_constants.dart';
import '../../../../core/error/exceptions.dart';
import '../../../../core/network/error_interceptor.dart';
import '../models/purchase_request_model.dart';
import '../models/purchase_response_model.dart';

abstract class PurchaseRemoteDataSource {
  Future<PurchaseResponseModel> executePurchase(PurchaseRequestModel request);
  Future<PurchaseResponseModel> verifyTransactionStatus({
    required String idDocumento,
    String? numeroCuenta,
  });
}

class PurchaseRemoteDataSourceImpl implements PurchaseRemoteDataSource {
  const PurchaseRemoteDataSourceImpl(this._dio);

  final Dio _dio;

  @override
  Future<PurchaseResponseModel> executePurchase(
    PurchaseRequestModel request,
  ) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.purchaseEndpoint,
        data: request.toJson(),
      );
      final Map<String, Object?> body =
          response.data ?? const <String, Object?>{};
      final Object? datos = body['datos'];
      if (datos is Map<String, Object?>) {
        return PurchaseResponseModel.fromJson(datos);
      }
      return PurchaseResponseModel.fromJson(body);
    } on DioException catch (e) {
      final AppException mapped = ErrorInterceptor.mapDioException(e);
      if (mapped is TransactionRejectedException && mapped.payload != null) {
        return PurchaseResponseModel.fromJson(mapped.payload!);
      }
      throw mapped;
    }
  }

  @override
  Future<PurchaseResponseModel> verifyTransactionStatus({
    required String idDocumento,
    String? numeroCuenta,
  }) async {
    try {
      final Map<String, Object?> payload = <String, Object?>{
        'idDocumento': idDocumento,
      };
      if (numeroCuenta != null) {
        payload['numeroCuenta'] = numeroCuenta;
      }
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.verifyPurchaseEndpoint,
        data: payload,
      );
      final Map<String, Object?> body =
          response.data ?? const <String, Object?>{};
      final Object? datos = body['datos'];
      if (datos is Map<String, Object?>) {
        return PurchaseResponseModel.fromJson(datos);
      }
      return PurchaseResponseModel.fromJson(body);
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }
}
