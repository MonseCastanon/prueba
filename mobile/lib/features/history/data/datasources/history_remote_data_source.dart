import 'package:dio/dio.dart';
import '../../../../core/constants/api_constants.dart';
import '../../../../core/network/error_interceptor.dart';
import '../../domain/entities/purchase_record.dart';
import '../models/history_item_model.dart';

abstract class HistoryRemoteDataSource {
  Future<PurchaseHistoryPage> fetchSuccessfulHistory({
    int page = 0,
    int size = 10,
  });
}

class HistoryRemoteDataSourceImpl implements HistoryRemoteDataSource {
  const HistoryRemoteDataSourceImpl(this._dio);

  final Dio _dio;

  @override
  Future<PurchaseHistoryPage> fetchSuccessfulHistory({
    int page = 0,
    int size = 10,
  }) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.get<Map<String, Object?>>(
        ApiConstants.historyEndpoint,
        queryParameters: <String, Object?>{
          'page': page,
          'size': size,
        },
      );
      final Map<String, Object?> body =
          response.data ?? const <String, Object?>{};
      final Object? datosObj = body['datos'];
      final Map<String, Object?> datos = datosObj is Map<String, Object?>
          ? datosObj
          : const <String, Object?>{};

      final Object? rawList = datos['contenido'];
      final List<HistoryItemModel> items = rawList is List<Object?>
          ? rawList
              .whereType<Map<String, Object?>>()
              .map(HistoryItemModel.fromJson)
              .toList()
          : const <HistoryItemModel>[];

      final Object? pagRaw = datos['pagina'];
      final Object? totPagRaw = datos['totalPaginas'];
      final Object? totElemRaw = datos['totalElementos'];

      final int parsedPage = pagRaw is num
          ? pagRaw.toInt()
          : (int.tryParse('$pagRaw') ?? page);
      final int parsedTotalPages = totPagRaw is num
          ? totPagRaw.toInt()
          : (int.tryParse('$totPagRaw') ?? 0);
      final int parsedTotalElem = totElemRaw is num
          ? totElemRaw.toInt()
          : (int.tryParse('$totElemRaw') ?? items.length);

      return PurchaseHistoryPage(
        items: items,
        page: parsedPage,
        totalPages: parsedTotalPages,
        totalElements: parsedTotalElem,
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }
}
