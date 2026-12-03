import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/error/exceptions.dart';
import '../../domain/entities/purchase_record.dart';
import '../../domain/usecases/get_successful_history_usecase.dart';
import 'history_event.dart';
import 'history_state.dart';

class HistoryBloc extends Bloc<HistoryEvent, HistoryState> {
  HistoryBloc({required GetSuccessfulHistoryUseCase getHistoryUseCase})
      : _getHistory = getHistoryUseCase,
        super(const HistoryState()) {
    on<HistoryStartedEvent>(_onStarted);
    on<HistoryLoadMoreEvent>(_onLoadMore);
  }

  final GetSuccessfulHistoryUseCase _getHistory;

  Future<void> _onStarted(
    HistoryStartedEvent event,
    Emitter<HistoryState> emit,
  ) async {
    emit(state.copyWith(loading: true, clearError: true));
    try {
      final PurchaseHistoryPage pageResult = await _getHistory(
        page: 0,
      );
      emit(
        state.copyWith(
          loading: false,
          items: pageResult.items,
          page: pageResult.page,
          totalPages: pageResult.totalPages,
        ),
      );
    } on AppException catch (err) {
      emit(state.copyWith(loading: false, errorMessage: err.message));
    }
  }

  Future<void> _onLoadMore(
    HistoryLoadMoreEvent event,
    Emitter<HistoryState> emit,
  ) async {
    if (state.loadingMore || !state.hasMore) {
      return;
    }
    emit(state.copyWith(loadingMore: true, clearError: true));
    try {
      final int nextPage = state.page + 1;
      final PurchaseHistoryPage pageResult = await _getHistory(
        page: nextPage,
      );
      emit(
        state.copyWith(
          loadingMore: false,
          items: <PurchaseRecord>[...state.items, ...pageResult.items],
          page: pageResult.page,
          totalPages: pageResult.totalPages,
        ),
      );
    } on AppException catch (err) {
      emit(state.copyWith(loadingMore: false, errorMessage: err.message));
    }
  }
}
