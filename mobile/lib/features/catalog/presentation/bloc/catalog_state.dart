import 'package:equatable/equatable.dart';
import '../../domain/entities/product.dart';

class CatalogState extends Equatable {
  const CatalogState({
    this.loading = false,
    this.products = const <Product>[],
    this.filteredProducts = const <Product>[],
    this.categories = const <String>['TODAS'],
    this.selectedCategory = 'TODAS',
    this.searchQuery = '',
    this.errorMessage,
  });

  final bool loading;
  final List<Product> products;
  final List<Product> filteredProducts;
  final List<String> categories;
  final String selectedCategory;
  final String searchQuery;
  final String? errorMessage;

  CatalogState copyWith({
    bool? loading,
    List<Product>? products,
    List<Product>? filteredProducts,
    List<String>? categories,
    String? selectedCategory,
    String? searchQuery,
    String? errorMessage,
    bool clearError = false,
  }) {
    return CatalogState(
      loading: loading ?? this.loading,
      products: products ?? this.products,
      filteredProducts: filteredProducts ?? this.filteredProducts,
      categories: categories ?? this.categories,
      selectedCategory: selectedCategory ?? this.selectedCategory,
      searchQuery: searchQuery ?? this.searchQuery,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
    );
  }

  @override
  List<Object?> get props => <Object?>[
        loading,
        products,
        filteredProducts,
        categories,
        selectedCategory,
        searchQuery,
        errorMessage,
      ];
}
