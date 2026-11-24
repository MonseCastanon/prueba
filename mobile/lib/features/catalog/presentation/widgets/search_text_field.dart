import 'package:flutter/material.dart';

class SearchTextField extends StatelessWidget {
  const SearchTextField({
    super.key,
    required this.onChanged,
  });

  final ValueChanged<String> onChanged;

  @override
  Widget build(BuildContext context) {
    return TextField(
      key: const Key('catalog_search_field'),
      onChanged: onChanged,
      decoration: const InputDecoration(
        hintText: 'Buscar por producto o servicio...',
        prefixIcon: Icon(Icons.search),
      ),
    );
  }
}
