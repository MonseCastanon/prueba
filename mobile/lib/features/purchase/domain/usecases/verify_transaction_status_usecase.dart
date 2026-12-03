import '../entities/transaction_result.dart';
import '../repositories/purchase_repository.dart';

class VerifyTransactionStatusUseCase {
  const VerifyTransactionStatusUseCase(this._repository);

  final PurchaseRepository _repository;

  Future<TransactionResult> call({
    required String idDocumento,
    String? numeroCuenta,
  }) {
    return _repository.verifyTransactionStatus(
      idDocumento: idDocumento,
      numeroCuenta: numeroCuenta,
    );
  }
}
