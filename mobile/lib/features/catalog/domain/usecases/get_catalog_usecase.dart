import '../entities/product.dart';
import '../repositories/catalog_repository.dart';

class GetCatalogUseCase {
  const GetCatalogUseCase(this._repository);

  final CatalogRepository _repository;

  Future<List<Product>> call({bool forceRefresh = false}) {
    return _repository.getCatalog(forceRefresh: forceRefresh);
  }
}
