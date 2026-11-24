import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'core/di/injection_container.dart';
import 'core/theme/app_theme.dart';
import 'features/auth/domain/entities/auth_status.dart';
import 'features/auth/presentation/bloc/auth_bloc.dart';
import 'features/auth/presentation/bloc/auth_event.dart';
import 'features/auth/presentation/bloc/auth_state.dart';
import 'features/auth/presentation/pages/login_page.dart';
import 'features/auth/presentation/pages/otp_verification_page.dart';
import 'features/catalog/domain/entities/product.dart';
import 'features/catalog/presentation/bloc/catalog_bloc.dart';
import 'features/catalog/presentation/bloc/catalog_event.dart';
import 'features/catalog/presentation/pages/catalog_page.dart';
import 'features/catalog/presentation/pages/product_detail_page.dart';
import 'features/history/presentation/bloc/history_bloc.dart';
import 'features/history/presentation/bloc/history_event.dart';
import 'features/history/presentation/pages/history_page.dart';
import 'features/purchase/domain/entities/transaction_result.dart';
import 'features/purchase/presentation/bloc/purchase_bloc.dart';
import 'features/purchase/presentation/pages/checkout_page.dart';
import 'features/purchase/presentation/pages/transaction_result_page.dart';

class EcommerceApp extends StatelessWidget {
  const EcommerceApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MultiBlocProvider(
      providers: <BlocProvider<Object?>>[
        BlocProvider<AuthBloc>.value(value: sl<AuthBloc>()),
        BlocProvider<CatalogBloc>(
          create: (_) => sl<CatalogBloc>()..add(const CatalogStartedEvent()),
        ),
        BlocProvider<PurchaseBloc>(create: (_) => sl<PurchaseBloc>()),
        BlocProvider<HistoryBloc>(
          create: (_) => sl<HistoryBloc>()..add(const HistoryStartedEvent()),
        ),
      ],
      child: MaterialApp(
        title: 'GestoPago Comercio Digital',
        debugShowCheckedModeBanner: false,
        theme: AppTheme.lightTheme,
        home: const AuthShellRouter(),
      ),
    );
  }
}

class AuthShellRouter extends StatefulWidget {
  const AuthShellRouter({super.key});

  @override
  State<AuthShellRouter> createState() => _AuthShellRouterState();
}

class _AuthShellRouterState extends State<AuthShellRouter> {
  int _selectedIndex = 0;

  void _openProductDetail(BuildContext context, Product product) {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (BuildContext routeContext) => ProductDetailPage(
          product: product,
          onBuyPressed: () {
            Navigator.of(routeContext).pop();
            _openCheckout(context, product);
          },
        ),
      ),
    );
  }

  void _openCheckout(BuildContext context, Product product) {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (BuildContext routeContext) => BlocProvider<PurchaseBloc>(
          create: (_) => sl<PurchaseBloc>(),
          child: CheckoutPage(
            product: product,
            onTransactionFinished: (TransactionResult result) {
              Navigator.of(routeContext).pushReplacement(
                MaterialPageRoute<void>(
                  builder: (BuildContext resultContext) => TransactionResultPage(
                    result: result,
                    onBackToCatalog: () {
                      Navigator.of(resultContext).pop();
                    },
                  ),
                ),
              );
            },
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return BlocBuilder<AuthBloc, AuthState>(
      builder: (BuildContext context, AuthState state) {
        if (state.status == AuthStatusKind.otpRequired) {
          return const OtpVerificationPage();
        }
        if (state.status != AuthStatusKind.authenticated) {
          return const LoginPage();
        }

        return Scaffold(
          appBar: AppBar(
            title: Text(
              _selectedIndex == 0
                  ? 'Catálogo Gesto Pago'
                  : 'Historial de Compras Exitosas',
            ),
            actions: <Widget>[
              IconButton(
                key: const Key('appbar_logout_button'),
                tooltip: 'Cerrar sesión',
                icon: const Icon(Icons.logout),
                onPressed: () => context
                    .read<AuthBloc>()
                    .add(const AuthLogoutRequestedEvent()),
              ),
            ],
          ),
          body: _selectedIndex == 0
              ? CatalogPage(
                  onSelectProductDetail: (Product p) =>
                      _openProductDetail(context, p),
                  onSelectProductCheckout: (Product p) =>
                      _openCheckout(context, p),
                )
              : const HistoryPage(),
          bottomNavigationBar: BottomNavigationBar(
            currentIndex: _selectedIndex,
            onTap: (int idx) {
              setState(() {
                _selectedIndex = idx;
              });
              if (idx == 1) {
                context.read<HistoryBloc>().add(const HistoryStartedEvent());
              }
            },
            items: const <BottomNavigationBarItem>[
              BottomNavigationBarItem(
                icon: Icon(Icons.storefront),
                label: 'Catálogo',
              ),
              BottomNavigationBarItem(
                icon: Icon(Icons.receipt_long),
                label: 'Historial',
              ),
            ],
          ),
        );
      },
    );
  }
}
