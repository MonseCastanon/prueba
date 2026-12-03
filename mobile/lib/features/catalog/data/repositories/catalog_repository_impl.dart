import '../../domain/entities/product.dart';
import '../../domain/repositories/catalog_repository.dart';
import '../datasources/catalog_remote_data_source.dart';
import '../models/product_model.dart';

class CatalogRepositoryImpl implements CatalogRepository {
  CatalogRepositoryImpl(this._remote);

  final CatalogRemoteDataSource _remote;
  List<ProductModel>? _cache;

  @override
  Future<List<Product>> getCatalog({bool forceRefresh = false}) async {
    if (!forceRefresh && _cache != null) {
      return _cache!;
    }
    final List<ProductModel> products = await _remote.fetchCatalog();
    _cache = products;
    return products;
  }
}
