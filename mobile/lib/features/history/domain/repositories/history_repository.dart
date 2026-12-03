import '../entities/purchase_record.dart';

abstract class HistoryRepository {
  Future<PurchaseHistoryPage> getSuccessfulHistory({
    int page = 0,
    int size = 10,
  });
}
