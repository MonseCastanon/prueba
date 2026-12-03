import '../entities/transaction_result.dart';
import '../repositories/purchase_repository.dart';

class ExecutePurchaseUseCase {
  const ExecutePurchaseUseCase(this._repository);

  final PurchaseRepository _repository;

  Future<TransactionResult> call({
    required String numeroCuenta,
    required int idServicio,
    required int idProducto,
    required String idDocumento,
    required String referencia,
    required double monto,
    required String pin,
  }) {
    return _repository.executePurchase(
      numeroCuenta: numeroCuenta,
      idServicio: idServicio,
      idProducto: idProducto,
      idDocumento: idDocumento,
      referencia: referencia,
      monto: monto,
      pin: pin,
    );
  }
}
