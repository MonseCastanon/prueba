import '../entities/transaction_result.dart';

abstract class PurchaseRepository {
  Future<TransactionResult> executePurchase({
    required String numeroCuenta,
    required int idServicio,
    required int idProducto,
    required String idDocumento,
    required String referencia,
    required double monto,
    required String pin,
  });

  Future<TransactionResult> verifyTransactionStatus({
    required String idDocumento,
    String? numeroCuenta,
  });
}
