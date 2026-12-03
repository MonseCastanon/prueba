import '../entities/product.dart';

abstract class CatalogRepository {
  Future<List<Product>> getCatalog({bool forceRefresh = false});
}
