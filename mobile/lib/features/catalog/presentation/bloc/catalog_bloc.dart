import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/error/exceptions.dart';
import '../../domain/entities/product.dart';
import '../../domain/usecases/filter_products_usecase.dart';
import '../../domain/usecases/get_catalog_usecase.dart';
import 'catalog_event.dart';
import 'catalog_state.dart';

class CatalogBloc extends Bloc<CatalogEvent, CatalogState> {
  CatalogBloc({
    required GetCatalogUseCase getCatalogUseCase,
    FilterProductsUseCase filterProductsUseCase = const FilterProductsUseCase(),
  })  : _getCatalog = getCatalogUseCase,
        _filterProducts = filterProductsUseCase,
        super(const CatalogState()) {
    on<CatalogStartedEvent>(_onStarted);
    on<CatalogCategorySelectedEvent>(_onCategorySelected);
    on<CatalogSearchChangedEvent>(_onSearchChanged);
  }

  final GetCatalogUseCase _getCatalog;
  final FilterProductsUseCase _filterProducts;

  Future<void> _onStarted(
    CatalogStartedEvent event,
    Emitter<CatalogState> emit,
  ) async {
    emit(state.copyWith(loading: true, clearError: true));
    try {
      final List<Product> products = await _getCatalog(
        forceRefresh: event.forceRefresh,
      );
      final List<String> categories =
          _filterProducts.extractCategories(products);
      final List<Product> filtered = _filterProducts(
        products: products,
        category: state.selectedCategory,
        selectedCategories: state.selectedCategories,
        query: state.searchQuery,
      );
      emit(
        state.copyWith(
          loading: false,
          products: products,
          categories: categories,
          filteredProducts: filtered,
        ),
      );
    } on AppException catch (err) {
      emit(state.copyWith(loading: false, errorMessage: err.message));
    }
  }

  void _onCategorySelected(
    CatalogCategorySelectedEvent event,
    Emitter<CatalogState> emit,
  ) {
    List<String> updatedCategories;
    String primaryCategory;

    if (event.category == 'TODAS') {
      updatedCategories = const <String>[];
      primaryCategory = 'TODAS';
    } else if (state.selectedCategories.contains(event.category)) {
      updatedCategories = state.selectedCategories
          .where((String c) => c != event.category)
          .toList();
      primaryCategory =
          updatedCategories.isEmpty ? 'TODAS' : updatedCategories.first;
    } else {
      updatedCategories = <String>[...state.selectedCategories, event.category];
      primaryCategory = event.category;
    }

    final List<Product> filtered = _filterProducts(
      products: state.products,
      category: primaryCategory,
      selectedCategories: updatedCategories,
      query: state.searchQuery,
    );
    emit(
      state.copyWith(
        selectedCategory: primaryCategory,
        selectedCategories: updatedCategories,
        filteredProducts: filtered,
      ),
    );
  }

  void _onSearchChanged(
    CatalogSearchChangedEvent event,
    Emitter<CatalogState> emit,
  ) {
    final List<Product> filtered = _filterProducts(
      products: state.products,
      category: state.selectedCategory,
      selectedCategories: state.selectedCategories,
      query: event.query,
    );
    emit(
      state.copyWith(
        searchQuery: event.query,
        filteredProducts: filtered,
      ),
    );
  }
}
