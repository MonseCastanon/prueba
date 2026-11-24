import 'package:equatable/equatable.dart';

abstract class CatalogEvent extends Equatable {
  const CatalogEvent();

  @override
  List<Object?> get props => const <Object?>[];
}

class CatalogStartedEvent extends CatalogEvent {
  const CatalogStartedEvent({this.forceRefresh = false});

  final bool forceRefresh;

  @override
  List<Object?> get props => <Object?>[forceRefresh];
}

class CatalogCategorySelectedEvent extends CatalogEvent {
  const CatalogCategorySelectedEvent(this.category);

  final String category;

  @override
  List<Object?> get props => <Object?>[category];
}

class CatalogSearchChangedEvent extends CatalogEvent {
  const CatalogSearchChangedEvent(this.query);

  final String query;

  @override
  List<Object?> get props => <Object?>[query];
}
