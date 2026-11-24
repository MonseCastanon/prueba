import 'package:dio/dio.dart';
import 'package:get_it/get_it.dart';
import '../../features/auth/data/datasources/auth_local_data_source.dart';
import '../../features/auth/data/datasources/auth_remote_data_source.dart';
import '../../features/auth/data/repositories/auth_repository_impl.dart';
import '../../features/auth/domain/repositories/auth_repository.dart';
import '../../features/auth/domain/usecases/login_usecase.dart';
import '../../features/auth/domain/usecases/logout_usecase.dart';
import '../../features/auth/domain/usecases/register_client_usecase.dart';
import '../../features/auth/domain/usecases/terminate_other_sessions_usecase.dart';
import '../../features/auth/domain/usecases/verify_otp_usecase.dart';
import '../../features/auth/presentation/bloc/auth_bloc.dart';
import '../../features/auth/presentation/bloc/auth_event.dart';
import '../../features/catalog/data/datasources/catalog_remote_data_source.dart';
import '../../features/catalog/data/repositories/catalog_repository_impl.dart';
import '../../features/catalog/domain/repositories/catalog_repository.dart';
import '../../features/catalog/domain/usecases/filter_products_usecase.dart';
import '../../features/catalog/domain/usecases/get_catalog_usecase.dart';
import '../../features/catalog/presentation/bloc/catalog_bloc.dart';
import '../../features/history/data/datasources/history_remote_data_source.dart';
import '../../features/history/data/repositories/history_repository_impl.dart';
import '../../features/history/domain/repositories/history_repository.dart';
import '../../features/history/domain/usecases/get_successful_history_usecase.dart';
import '../../features/history/presentation/bloc/history_bloc.dart';
import '../../features/purchase/data/datasources/purchase_remote_data_source.dart';
import '../../features/purchase/data/repositories/purchase_repository_impl.dart';
import '../../features/purchase/domain/repositories/purchase_repository.dart';
import '../../features/purchase/domain/usecases/execute_purchase_usecase.dart';
import '../../features/purchase/domain/usecases/verify_transaction_status_usecase.dart';
import '../../features/purchase/presentation/bloc/purchase_bloc.dart';
import '../network/api_client.dart';
import '../network/auth_interceptor.dart';
import '../security/secure_storage_service.dart';

final GetIt sl = GetIt.instance;

Future<void> initDependencies({
  SecureStoragePort? customStoragePort,
  Dio? customDio,
}) async {
  await sl.reset();

  // Core
  sl.registerLazySingleton<SecureStoragePort>(
    () => customStoragePort ?? FlutterSecureStorageAdapter(),
  );
  sl.registerLazySingleton<SecureStorageService>(
    () => SecureStorageService(sl<SecureStoragePort>()),
  );
  sl.registerLazySingleton<AuthInterceptor>(
    () => AuthInterceptor(storageService: sl<SecureStorageService>()),
  );
  sl.registerLazySingleton<ApiClient>(
    () => ApiClient(
      authInterceptor: sl<AuthInterceptor>(),
      dio: customDio,
    ),
  );
  sl.registerLazySingleton<Dio>(() => sl<ApiClient>().dio);

  // Data sources
  sl.registerLazySingleton<AuthLocalDataSource>(
    () => AuthLocalDataSourceImpl(sl<SecureStorageService>()),
  );
  sl.registerLazySingleton<AuthRemoteDataSource>(
    () => AuthRemoteDataSourceImpl(sl<Dio>()),
  );
  sl.registerLazySingleton<CatalogRemoteDataSource>(
    () => CatalogRemoteDataSourceImpl(sl<Dio>()),
  );
  sl.registerLazySingleton<PurchaseRemoteDataSource>(
    () => PurchaseRemoteDataSourceImpl(sl<Dio>()),
  );
  sl.registerLazySingleton<HistoryRemoteDataSource>(
    () => HistoryRemoteDataSourceImpl(sl<Dio>()),
  );

  // Repositories
  sl.registerLazySingleton<AuthRepository>(
    () => AuthRepositoryImpl(
      remoteDataSource: sl<AuthRemoteDataSource>(),
      localDataSource: sl<AuthLocalDataSource>(),
    ),
  );
  sl.registerLazySingleton<CatalogRepository>(
    () => CatalogRepositoryImpl(sl<CatalogRemoteDataSource>()),
  );
  sl.registerLazySingleton<PurchaseRepository>(
    () => PurchaseRepositoryImpl(sl<PurchaseRemoteDataSource>()),
  );
  sl.registerLazySingleton<HistoryRepository>(
    () => HistoryRepositoryImpl(sl<HistoryRemoteDataSource>()),
  );

  // Use cases
  sl.registerLazySingleton<LoginUseCase>(
    () => LoginUseCase(sl<AuthRepository>()),
  );
  sl.registerLazySingleton<VerifyOtpUseCase>(
    () => VerifyOtpUseCase(sl<AuthRepository>()),
  );
  sl.registerLazySingleton<TerminateOtherSessionsUseCase>(
    () => TerminateOtherSessionsUseCase(sl<AuthRepository>()),
  );
  sl.registerLazySingleton<LogoutUseCase>(
    () => LogoutUseCase(sl<AuthRepository>()),
  );
  sl.registerLazySingleton<RegisterClientUseCase>(
    () => RegisterClientUseCase(sl<AuthRepository>()),
  );
  sl.registerLazySingleton<GetCatalogUseCase>(
    () => GetCatalogUseCase(sl<CatalogRepository>()),
  );
  sl.registerLazySingleton<FilterProductsUseCase>(
    () => const FilterProductsUseCase(),
  );
  sl.registerLazySingleton<ExecutePurchaseUseCase>(
    () => ExecutePurchaseUseCase(sl<PurchaseRepository>()),
  );
  sl.registerLazySingleton<VerifyTransactionStatusUseCase>(
    () => VerifyTransactionStatusUseCase(sl<PurchaseRepository>()),
  );
  sl.registerLazySingleton<GetSuccessfulHistoryUseCase>(
    () => GetSuccessfulHistoryUseCase(sl<HistoryRepository>()),
  );

  // BLoCs
  sl.registerLazySingleton<AuthBloc>(() {
    final AuthBloc bloc = AuthBloc(
      loginUseCase: sl<LoginUseCase>(),
      verifyOtpUseCase: sl<VerifyOtpUseCase>(),
      terminateOtherSessionsUseCase: sl<TerminateOtherSessionsUseCase>(),
      logoutUseCase: sl<LogoutUseCase>(),
      registerClientUseCase: sl<RegisterClientUseCase>(),
    );
    sl<AuthInterceptor>().setOnSessionExpired((String reason) {
      bloc.add(AuthSessionExpiredEvent(reason: reason));
    });
    return bloc;
  });

  sl.registerFactory<CatalogBloc>(
    () => CatalogBloc(
      getCatalogUseCase: sl<GetCatalogUseCase>(),
      filterProductsUseCase: sl<FilterProductsUseCase>(),
    ),
  );

  sl.registerFactory<PurchaseBloc>(
    () => PurchaseBloc(
      executePurchaseUseCase: sl<ExecutePurchaseUseCase>(),
      verifyTransactionStatusUseCase: sl<VerifyTransactionStatusUseCase>(),
    ),
  );

  sl.registerFactory<HistoryBloc>(
    () => HistoryBloc(
      getHistoryUseCase: sl<GetSuccessfulHistoryUseCase>(),
    ),
  );
}
