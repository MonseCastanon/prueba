import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';

class CategoryFilterBar extends StatelessWidget {
  const CategoryFilterBar({
    super.key,
    required this.categories,
    required this.selectedCategory,
    this.selectedCategories = const <String>[],
    required this.onSelectCategory,
  });

  final List<String> categories;
  final String selectedCategory;
  final List<String> selectedCategories;
  final ValueChanged<String> onSelectCategory;

  @override
  Widget build(BuildContext context) {
    final List<String> selectableCategories =
        categories.where((String c) => c != 'TODAS').toList();
    final bool allSelected =
        selectedCategories.isEmpty && selectedCategory == 'TODAS';

    return Container(
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppColors.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            child: Row(
              children: <Widget>[
                const Icon(
                  Icons.filter_list,
                  size: 18,
                  color: AppColors.primary,
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    selectedCategories.isNotEmpty
                        ? 'Categorías (${selectedCategories.length} seleccionadas)'
                        : 'Categorías de servicio',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(
                      fontSize: 13.5,
                      fontWeight: FontWeight.w700,
                      color: AppColors.textPrimary,
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                OutlinedButton(
                  onPressed:
                      allSelected ? null : () => onSelectCategory('TODAS'),
                  style: OutlinedButton.styleFrom(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 10,
                      vertical: 4,
                    ),
                    minimumSize: const Size(60, 30),
                    tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                    textStyle: const TextStyle(
                      fontSize: 11.5,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  child: const Text('TODAS'),
                ),
              ],
            ),
          ),
          if (selectableCategories.isNotEmpty) ...<Widget>[
            const Divider(height: 1, color: AppColors.borderSubtle),
            ConstrainedBox(
              constraints: const BoxConstraints(maxHeight: 168),
              child: Scrollbar(
                thumbVisibility: selectableCategories.length > 4,
                child: ListView.separated(
                  shrinkWrap: true,
                  padding: EdgeInsets.zero,
                  itemCount: selectableCategories.length,
                  separatorBuilder: (BuildContext context, int index) =>
                      const Divider(height: 1, color: AppColors.borderSubtle),
                  itemBuilder: (BuildContext context, int index) {
                    final String category = selectableCategories[index];
                    final bool isChecked =
                        selectedCategories.contains(category) ||
                        (selectedCategories.isEmpty &&
                            selectedCategory == category);
                    return InkWell(
                      onTap: () => onSelectCategory(category),
                      child: Container(
                        height: 41,
                        color: isChecked
                            ? AppColors.primarySoft
                            : Colors.transparent,
                        padding: const EdgeInsets.symmetric(
                          horizontal: 14,
                        ),
                        child: Row(
                          children: <Widget>[
                            Icon(
                              isChecked
                                  ? Icons.check_box
                                  : Icons.check_box_outline_blank,
                              size: 20,
                              color: isChecked
                                  ? AppColors.primary
                                  : AppColors.textSecondary,
                            ),
                            const SizedBox(width: 10),
                            Expanded(
                              child: Text(
                                category,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(
                                  fontSize: 13.5,
                                  fontWeight: isChecked
                                      ? FontWeight.w700
                                      : FontWeight.w500,
                                  color: isChecked
                                      ? AppColors.primary
                                      : AppColors.textPrimary,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                    );
                  },
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}
