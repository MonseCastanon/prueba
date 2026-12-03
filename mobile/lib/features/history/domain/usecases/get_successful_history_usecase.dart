import '../entities/purchase_record.dart';
import '../repositories/history_repository.dart';

class GetSuccessfulHistoryUseCase {
  const GetSuccessfulHistoryUseCase(this._repository);

  final HistoryRepository _repository;

  Future<PurchaseHistoryPage> call({int page = 0, int size = 10}) {
    return _repository.getSuccessfulHistory(page: page, size: size);
  }
}
