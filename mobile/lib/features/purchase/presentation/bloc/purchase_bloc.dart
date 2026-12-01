import 'dart:math';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/error/exceptions.dart';
import '../../domain/entities/transaction_result.dart';
import '../../domain/usecases/execute_purchase_usecase.dart';
import '../../domain/usecases/verify_transaction_status_usecase.dart';
import 'purchase_event.dart';
import 'purchase_state.dart';

class PurchaseBloc extends Bloc<PurchaseEvent, PurchaseState> {
  PurchaseBloc({
    required ExecutePurchaseUseCase executePurchaseUseCase,
    required VerifyTransactionStatusUseCase verifyTransactionStatusUseCase,
  })  : _executePurchase = executePurchaseUseCase,
        _verifyStatus = verifyTransactionStatusUseCase,
        super(const PurchaseState()) {
    on<PurchaseSubmittedEvent>(_onSubmitted);
    on<PurchaseVerifyRequestedEvent>(_onVerifyRequested);
    on<PurchaseResetEvent>(_onReset);
  }

  final ExecutePurchaseUseCase _executePurchase;
  final VerifyTransactionStatusUseCase _verifyStatus;
  bool _inFlightLock = false;
  String? _lastOperationSignature;
  String? _lastIdDocumento;

  static String generateUuidV4() {
    final Random rnd = Random.secure();
    final List<int> bytes = List<int>.generate(16, (_) => rnd.nextInt(256));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;

    String hex(int byte) => byte.toRadixString(16).padLeft(2, '0');
    return '${hex(bytes[0])}${hex(bytes[1])}${hex(bytes[2])}${hex(bytes[3])}-'
        '${hex(bytes[4])}${hex(bytes[5])}-'
        '${hex(bytes[6])}${hex(bytes[7])}-'
        '${hex(bytes[8])}${hex(bytes[9])}-'
        '${hex(bytes[10])}${hex(bytes[11])}${hex(bytes[12])}${hex(bytes[13])}${hex(bytes[14])}${hex(bytes[15])}';
  }

  static String generateIdDocumento() {
    final DateTime now = DateTime.now();
    final String yyyy = now.year.toString().padLeft(4, '0');
    final String mm = now.month.toString().padLeft(2, '0');
    final String dd = now.day.toString().padLeft(2, '0');
    final Random rnd = Random.secure();
    final String hex = List<int>.generate(4, (_) => rnd.nextInt(256))
        .map((int b) => b.toRadixString(16).padLeft(2, '0'))
        .join()
        .toUpperCase();
    return 'DOC-$yyyy$mm$dd-$hex';
  }

  static String _buildSignature(PurchaseSubmittedEvent event) {
    return '${event.numeroCuenta.trim()}|${event.idServicio}|${event.idProducto}|'
        '${event.referencia.trim()}|${event.monto.toStringAsFixed(2)}';
  }

  Future<void> _onSubmitted(
    PurchaseSubmittedEvent event,
    Emitter<PurchaseState> emit,
  ) async {
    if (_inFlightLock || state.isBusy) {
      return;
    }
    _inFlightLock = true;
    final String signature = _buildSignature(event);
    final String idDoc = event.customIdDocumento ??
        (_lastOperationSignature == signature && _lastIdDocumento != null
            ? _lastIdDocumento!
            : generateIdDocumento());
    _lastOperationSignature = signature;
    _lastIdDocumento = idDoc;

    emit(
      state.copyWith(
        status: PurchaseFlowStatus.processing,
        idDocumento: idDoc,
        clearError: true,
      ),
    );

    try {
      final TransactionResult result = await _executePurchase(
        numeroCuenta: event.numeroCuenta,
        idServicio: event.idServicio,
        idProducto: event.idProducto,
        idDocumento: idDoc,
        referencia: event.referencia,
        monto: event.monto,
        pin: event.pin,
      );
      if (!result.isPending) {
        _lastOperationSignature = null;
        _lastIdDocumento = null;
      }
      emit(
        state.copyWith(
          status: PurchaseFlowStatus.completed,
          result: result,
        ),
      );
    } on NetworkTimeoutException {
      emit(state.copyWith(status: PurchaseFlowStatus.verifying));
      try {
        final TransactionResult verified =
            await _verifyStatus(
          idDocumento: idDoc,
          numeroCuenta: event.numeroCuenta,
        );
        emit(
          state.copyWith(
            status: PurchaseFlowStatus.completed,
            result: verified,
          ),
        );
      } on AppException catch (verifyErr) {
        emit(
          state.copyWith(
            status: PurchaseFlowStatus.error,
            errorMessage: verifyErr.message,
          ),
        );
      }
    } on AppException catch (err) {
      emit(
        state.copyWith(
          status: PurchaseFlowStatus.error,
          errorMessage: err.message,
        ),
      );
    } finally {
      _inFlightLock = false;
    }
  }

  Future<void> _onVerifyRequested(
    PurchaseVerifyRequestedEvent event,
    Emitter<PurchaseState> emit,
  ) async {
    emit(
      state.copyWith(
        status: PurchaseFlowStatus.verifying,
        clearError: true,
      ),
    );
    try {
      final TransactionResult verified = await _verifyStatus(
        idDocumento: event.idDocumento,
        numeroCuenta: event.numeroCuenta,
      );
      emit(
        state.copyWith(
          status: PurchaseFlowStatus.completed,
          result: verified,
        ),
      );
    } on AppException catch (err) {
      emit(
        state.copyWith(
          status: PurchaseFlowStatus.error,
          errorMessage: err.message,
        ),
      );
    }
  }

  void _onReset(PurchaseResetEvent event, Emitter<PurchaseState> emit) {
    _inFlightLock = false;
    _lastOperationSignature = null;
    _lastIdDocumento = null;
    emit(const PurchaseState());
  }
}
