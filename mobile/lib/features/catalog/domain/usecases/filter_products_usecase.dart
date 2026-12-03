import '../entities/product.dart';

class FilterProductsUseCase {
  const FilterProductsUseCase();

  List<Product> call({
    required List<Product> products,
    String category = 'TODAS',
    List<String> selectedCategories = const <String>[],
    String query = '',
  }) {
    final String normalizedQuery = query.trim().toLowerCase();
    final List<String> activeCategories = selectedCategories.isNotEmpty
        ? selectedCategories
        : (category != 'TODAS' ? <String>[category] : const <String>[]);

    return products.where((Product p) {
      final bool matchesCategory =
          activeCategories.isEmpty || activeCategories.contains(p.servicio);
      final bool matchesQuery = normalizedQuery.isEmpty ||
          p.producto.toLowerCase().contains(normalizedQuery) ||
          p.servicio.toLowerCase().contains(normalizedQuery);
      return matchesCategory && matchesQuery;
    }).toList();
  }

  List<String> extractCategories(List<Product> products) {
    final Set<String> unique = <String>{};
    for (final Product p in products) {
      if (p.servicio.trim().isNotEmpty) {
        unique.add(p.servicio.trim());
      }
    }
    return <String>['TODAS', ...unique];
  }
}
