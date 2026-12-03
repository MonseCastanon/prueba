import 'package:equatable/equatable.dart';

abstract class HistoryEvent extends Equatable {
  const HistoryEvent();

  @override
  List<Object?> get props => const <Object?>[];
}

class HistoryStartedEvent extends HistoryEvent {
  const HistoryStartedEvent();
}

class HistoryLoadMoreEvent extends HistoryEvent {
  const HistoryLoadMoreEvent();
}
