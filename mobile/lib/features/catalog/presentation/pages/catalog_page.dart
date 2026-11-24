import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../domain/entities/product.dart';
import '../bloc/catalog_bloc.dart';
import '../bloc/catalog_event.dart';
import '../bloc/catalog_state.dart';
import '../widgets/category_filter_bar.dart';
import '../widgets/product_card.dart';
import '../widgets/search_text_field.dart';

class CatalogPage extends StatelessWidget {
  const CatalogPage({
    super.key,
    required this.onSelectProductDetail,
    required this.onSelectProductCheckout,
  });

  final ValueChanged<Product> onSelectProductDetail;
  final ValueChanged<Product> onSelectProductCheckout;

  @override
  Widget build(BuildContext context) {
    return BlocBuilder<CatalogBloc, CatalogState>(
      builder: (BuildContext context, CatalogState state) {
        return Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: <Widget>[
              SearchTextField(
                onChanged: (String query) => context
                    .read<CatalogBloc>()
                    .add(CatalogSearchChangedEvent(query)),
              ),
              const SizedBox(height: 12),
              CategoryFilterBar(
                categories: state.categories,
                selectedCategory: state.selectedCategory,
                onSelectCategory: (String category) => context
                    .read<CatalogBloc>()
                    .add(CatalogCategorySelectedEvent(category)),
              ),
              const SizedBox(height: 12),
              if (state.errorMessage != null)
                Padding(
                  padding: const EdgeInsets.only(bottom: 12),
                  child: Text(
                    state.errorMessage!,
                    style: const TextStyle(color: Colors.red),
                  ),
                ),
              Expanded(
                child: state.loading
                    ? const Center(child: CircularProgressIndicator())
                    : RefreshIndicator(
                        onRefresh: () async {
                          context.read<CatalogBloc>().add(
                                const CatalogStartedEvent(forceRefresh: true),
                              );
                        },
                        child: state.filteredProducts.isEmpty
                            ? const Center(
                                child: Text(
                                  'No se encontraron productos disponibles.',
                                ),
                              )
                            : LayoutBuilder(
                                builder: (
                                  BuildContext context,
                                  BoxConstraints constraints,
                                ) {
                                  final int crossAxisCount =
                                      constraints.maxWidth > 680 ? 2 : 1;
                                  return GridView.builder(
                                    gridDelegate:
                                        SliverGridDelegateWithFixedCrossAxisCount(
                                      crossAxisCount: crossAxisCount,
                                      mainAxisExtent: 190,
                                      crossAxisSpacing: 12,
                                      mainAxisSpacing: 12,
                                    ),
                                    itemCount: state.filteredProducts.length,
                                    itemBuilder: (
                                      BuildContext context,
                                      int index,
                                    ) {
                                      final Product product =
                                          state.filteredProducts[index];
                                      return ProductCard(
                                        product: product,
                                        onTapDetail: () =>
                                            onSelectProductDetail(product),
                                        onTapBuy: () =>
                                            onSelectProductCheckout(product),
                                      );
                                    },
                                  );
                                },
                              ),
                      ),
              ),
            ],
          ),
        );
      },
    );
  }
}
