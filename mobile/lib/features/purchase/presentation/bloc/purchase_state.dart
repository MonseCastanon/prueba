import 'package:equatable/equatable.dart';
import '../../domain/entities/transaction_result.dart';

enum PurchaseFlowStatus {
  idle,
  processing,
  verifying,
  completed,
  error,
}

class PurchaseState extends Equatable {
  const PurchaseState({
    this.status = PurchaseFlowStatus.idle,
    this.result,
    this.idDocumento,
    this.errorMessage,
  });

  final PurchaseFlowStatus status;
  final TransactionResult? result;
  final String? idDocumento;
  final String? errorMessage;

  bool get isBusy =>
      status == PurchaseFlowStatus.processing ||
      status == PurchaseFlowStatus.verifying;

  PurchaseState copyWith({
    PurchaseFlowStatus? status,
    TransactionResult? result,
    String? idDocumento,
    String? errorMessage,
    bool clearError = false,
  }) {
    return PurchaseState(
      status: status ?? this.status,
      result: result ?? this.result,
      idDocumento: idDocumento ?? this.idDocumento,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
    );
  }

  @override
  List<Object?> get props => <Object?>[
        status,
        result,
        idDocumento,
        errorMessage,
      ];
}
