import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../../../../core/constants/app_colors.dart';

class SearchableCatalogField extends StatefulWidget {
  const SearchableCatalogField({
    super.key,
    required this.fieldKey,
    required this.controller,
    required this.labelText,
    required this.options,
    this.enabled = true,
    this.strictCatalog = false,
    this.hintText,
    this.errorText,
    this.inputFormatters,
    this.onChanged,
  });

  final Key fieldKey;
  final TextEditingController controller;
  final String labelText;
  final List<String> options;
  final bool enabled;
  final bool strictCatalog;
  final String? hintText;
  final String? errorText;
  final List<TextInputFormatter>? inputFormatters;
  final ValueChanged<String>? onChanged;

  @override
  State<SearchableCatalogField> createState() => _SearchableCatalogFieldState();
}

class _SearchableCatalogFieldState extends State<SearchableCatalogField> {
  final FocusNode _focusNode = FocusNode();
  bool _hasFocus = false;

  @override
  void initState() {
    super.initState();
    _focusNode.addListener(_handleFocusChange);
    widget.controller.addListener(_handleTextChange);
  }

  @override
  void didUpdateWidget(covariant SearchableCatalogField oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.controller != widget.controller) {
      oldWidget.controller.removeListener(_handleTextChange);
      widget.controller.addListener(_handleTextChange);
    }
  }

  void _handleFocusChange() {
    if (mounted) {
      setState(() {
        _hasFocus = _focusNode.hasFocus;
      });
    }
  }

  void _handleTextChange() {
    if (mounted && _hasFocus) {
      setState(() {});
    }
  }

  @override
  void dispose() {
    _focusNode
      ..removeListener(_handleFocusChange)
      ..dispose();
    widget.controller.removeListener(_handleTextChange);
    super.dispose();
  }

  List<String> _computeFilteredOptions() {
    final String query = widget.controller.text.trim().toLowerCase();
    if (query.isEmpty) {
      return widget.options.take(6).toList();
    }
    return widget.options
        .where((String opt) => opt.toLowerCase().contains(query))
        .take(6)
        .toList();
  }

  void _selectOption(String option) {
    widget.controller.text = option;
    widget.controller.selection = TextSelection.collapsed(
      offset: option.length,
    );
    widget.onChanged?.call(option);
    _focusNode.unfocus();
  }

  Future<void> _openCatalogModal() async {
    final String? chosen = await showModalBottomSheet<String>(
      context: context,
      isScrollControlled: true,
      backgroundColor: AppColors.surface,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(16)),
      ),
      builder: (BuildContext sheetContext) {
        return _CatalogPickerSheet(
          title: widget.labelText.replaceAll('*', '').trim(),
          options: widget.options,
          currentValue: widget.controller.text.trim(),
        );
      },
    );
    if (chosen != null && mounted) {
      _selectOption(chosen);
    }
  }

  @override
  Widget build(BuildContext context) {
    final List<String> suggestions =
        (_hasFocus && widget.enabled && !widget.strictCatalog)
            ? _computeFilteredOptions()
            : const <String>[];
    final bool showInlineSuggestions = suggestions.isNotEmpty &&
        !(suggestions.length == 1 &&
            suggestions.first.toLowerCase() ==
                widget.controller.text.trim().toLowerCase());

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      mainAxisSize: MainAxisSize.min,
      children: <Widget>[
        TextFormField(
          key: widget.fieldKey,
          controller: widget.controller,
          focusNode: _focusNode,
          enabled: widget.enabled,
          readOnly: widget.strictCatalog,
          onTap: (widget.strictCatalog && widget.enabled && widget.options.isNotEmpty)
              ? _openCatalogModal
              : null,
          inputFormatters: widget.inputFormatters,
          onChanged: (String val) {
            widget.onChanged?.call(val);
            setState(() {});
          },
          decoration: InputDecoration(
            labelText: widget.labelText,
            hintText: widget.hintText,
            errorText: widget.errorText,
            suffixIcon: widget.options.isNotEmpty
                ? IconButton(
                    tooltip: 'Ver catálogo',
                    icon: const Icon(
                      Icons.arrow_drop_down,
                      color: AppColors.primary,
                    ),
                    onPressed: widget.enabled ? _openCatalogModal : null,
                  )
                : null,
          ),
        ),
        if (showInlineSuggestions)
          Container(
            margin: const EdgeInsets.only(top: 4),
            constraints: const BoxConstraints(maxHeight: 165),
            decoration: BoxDecoration(
              color: AppColors.surface,
              borderRadius: BorderRadius.circular(8),
              border: Border.all(color: AppColors.primaryBorder),
            ),
            child: ListView.separated(
              shrinkWrap: true,
              padding: EdgeInsets.zero,
              itemCount: suggestions.length,
              separatorBuilder: (BuildContext context, int index) =>
                  const Divider(height: 1, color: AppColors.borderSubtle),
              itemBuilder: (BuildContext context, int index) {
                final String item = suggestions[index];
                return InkWell(
                  onTap: () => _selectOption(item),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 10,
                    ),
                    child: Text(
                      item,
                      style: const TextStyle(
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                        color: AppColors.textPrimary,
                      ),
                    ),
                  ),
                );
              },
            ),
          ),
      ],
    );
  }
}

class _CatalogPickerSheet extends StatefulWidget {
  const _CatalogPickerSheet({
    required this.title,
    required this.options,
    required this.currentValue,
  });

  final String title;
  final List<String> options;
  final String currentValue;

  @override
  State<_CatalogPickerSheet> createState() => _CatalogPickerSheetState();
}

class _CatalogPickerSheetState extends State<_CatalogPickerSheet> {
  String _search = '';

  @override
  Widget build(BuildContext context) {
    final List<String> filtered = widget.options.where((String item) {
      if (_search.trim().isEmpty) {
        return true;
      }
      return item.toLowerCase().contains(_search.trim().toLowerCase());
    }).toList();

    return SafeArea(
      child: Padding(
        padding: EdgeInsets.only(
          left: 16,
          right: 16,
          top: 16,
          bottom: MediaQuery.of(context).viewInsets.bottom + 16,
        ),
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxHeight: 420),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            mainAxisSize: MainAxisSize.min,
            children: <Widget>[
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: <Widget>[
                  Expanded(
                    child: Text(
                      widget.title,
                      style: const TextStyle(
                        fontSize: 16,
                        fontWeight: FontWeight.w800,
                        color: AppColors.textPrimary,
                      ),
                    ),
                  ),
                  IconButton(
                    icon: const Icon(Icons.close),
                    onPressed: () => Navigator.of(context).pop(),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              TextField(
                autofocus: true,
                onChanged: (String val) => setState(() => _search = val),
                decoration: const InputDecoration(
                  hintText: 'Escribir para filtrar opciones...',
                  prefixIcon: Icon(Icons.search, color: AppColors.primary),
                ),
              ),
              const SizedBox(height: 10),
              Expanded(
                child: filtered.isEmpty
                    ? const Center(
                        child: Text('No se encontraron coincidencias.'),
                      )
                    : ListView.separated(
                        itemCount: filtered.length,
                        separatorBuilder: (BuildContext context, int index) =>
                            const Divider(
                          height: 1,
                          color: AppColors.borderSubtle,
                        ),
                        itemBuilder: (BuildContext context, int index) {
                          final String opt = filtered[index];
                          final bool selected = opt.toLowerCase() ==
                              widget.currentValue.toLowerCase();
                          return ListTile(
                            dense: true,
                            title: Text(
                              opt,
                              style: TextStyle(
                                fontWeight: selected
                                    ? FontWeight.w700
                                    : FontWeight.w500,
                                color: selected
                                    ? AppColors.primary
                                    : AppColors.textPrimary,
                              ),
                            ),
                            trailing: selected
                                ? const Icon(
                                    Icons.check_circle,
                                    color: AppColors.primary,
                                    size: 18,
                                  )
                                : null,
                            onTap: () => Navigator.of(context).pop(opt),
                          );
                        },
                      ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
