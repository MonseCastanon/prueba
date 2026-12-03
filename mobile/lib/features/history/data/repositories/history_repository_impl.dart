import '../../domain/entities/purchase_record.dart';
import '../../domain/repositories/history_repository.dart';
import '../datasources/history_remote_data_source.dart';

class HistoryRepositoryImpl implements HistoryRepository {
  const HistoryRepositoryImpl(this._remote);

  final HistoryRemoteDataSource _remote;

  @override
  Future<PurchaseHistoryPage> getSuccessfulHistory({
    int page = 0,
    int size = 10,
  }) {
    return _remote.fetchSuccessfulHistory(page: page, size: size);
  }
}
