import '../../domain/entities/transaction_result.dart';
import '../../domain/repositories/purchase_repository.dart';
import '../datasources/purchase_remote_data_source.dart';
import '../models/purchase_request_model.dart';

class PurchaseRepositoryImpl implements PurchaseRepository {
  const PurchaseRepositoryImpl(this._remote);

  final PurchaseRemoteDataSource _remote;

  @override
  Future<TransactionResult> executePurchase({
    required String numeroCuenta,
    required int idServicio,
    required int idProducto,
    required String idDocumento,
    required String referencia,
    required double monto,
    required String pin,
  }) {
    return _remote.executePurchase(
      PurchaseRequestModel(
        numeroCuenta: numeroCuenta,
        idServicio: idServicio,
        idProducto: idProducto,
        idDocumento: idDocumento,
        referencia: referencia,
        monto: monto,
        pin: pin,
      ),
    );
  }

  @override
  Future<TransactionResult> verifyTransactionStatus({
    required String idDocumento,
    String? numeroCuenta,
  }) {
    return _remote.verifyTransactionStatus(
      idDocumento: idDocumento,
      numeroCuenta: numeroCuenta,
    );
  }
}
