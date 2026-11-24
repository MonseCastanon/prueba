import 'package:equatable/equatable.dart';
import '../../domain/entities/purchase_record.dart';

class HistoryState extends Equatable {
  const HistoryState({
    this.loading = false,
    this.loadingMore = false,
    this.items = const <PurchaseRecord>[],
    this.page = 0,
    this.totalPages = 0,
    this.errorMessage,
  });

  final bool loading;
  final bool loadingMore;
  final List<PurchaseRecord> items;
  final int page;
  final int totalPages;
  final String? errorMessage;

  bool get hasMore => page + 1 < totalPages;

  HistoryState copyWith({
    bool? loading,
    bool? loadingMore,
    List<PurchaseRecord>? items,
    int? page,
    int? totalPages,
    String? errorMessage,
    bool clearError = false,
  }) {
    return HistoryState(
      loading: loading ?? this.loading,
      loadingMore: loadingMore ?? this.loadingMore,
      items: items ?? this.items,
      page: page ?? this.page,
      totalPages: totalPages ?? this.totalPages,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
    );
  }

  @override
  List<Object?> get props => <Object?>[
        loading,
        loadingMore,
        items,
        page,
        totalPages,
        errorMessage,
      ];
}
