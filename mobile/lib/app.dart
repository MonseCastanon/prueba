import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'core/constants/app_colors.dart';
import 'core/di/injection_container.dart';
import 'core/theme/app_theme.dart';
import 'features/auth/domain/entities/auth_status.dart';
import 'features/auth/domain/entities/client_profile.dart';
import 'features/auth/presentation/bloc/auth_bloc.dart';
import 'features/auth/presentation/bloc/auth_event.dart';
import 'features/auth/presentation/bloc/auth_state.dart';
import 'features/auth/presentation/pages/login_page.dart';
import 'features/auth/presentation/pages/otp_verification_page.dart';
import 'features/auth/presentation/pages/profile_page.dart';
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
  String? _loadedProfileShortName;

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
                    productLegend: product.legend,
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

  Future<void> _confirmLogout(BuildContext context) async {
    final bool? confirmed = await showDialog<bool>(
      context: context,
      builder: (BuildContext dialogContext) {
        return AlertDialog(
          title: const Text('¿Cerrar sesión?'),
          content: const Text(
            '¿Está seguro de que desea cerrar su sesión actual?',
          ),
          actions: <Widget>[
            OutlinedButton(
              key: const Key('logout_confirm_cancel_button'),
              onPressed: () => Navigator.of(dialogContext).pop(false),
              child: const Text('Cancelar'),
            ),
            ElevatedButton(
              key: const Key('logout_confirm_accept_button'),
              style: ElevatedButton.styleFrom(
                backgroundColor: AppColors.danger,
              ),
              onPressed: () => Navigator.of(dialogContext).pop(true),
              child: const Text('Cerrar sesión'),
            ),
          ],
        );
      },
    );

    if (confirmed == true && mounted) {
      setState(() {
        _selectedIndex = 0;
        _loadedProfileShortName = null;
      });
      if (context.mounted) {
        context.read<AuthBloc>().add(const AuthLogoutRequestedEvent());
      }
    }
  }

  String _resolveAppBarTitle() {
    if (_selectedIndex == 0) {
      return 'Catálogo Gesto Pago';
    }
    if (_selectedIndex == 1) {
      return 'Historial de Tickets';
    }
    return 'Mi Perfil';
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

        final String userLabel = (_loadedProfileShortName != null &&
                _loadedProfileShortName!.isNotEmpty)
            ? _loadedProfileShortName!
            : (state.session?.displayShortName ?? '');

        return Scaffold(
          appBar: AppBar(
            title: Text(_resolveAppBarTitle()),
            actions: <Widget>[
              if (userLabel.isNotEmpty)
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 8),
                  child: Center(
                    child: InkWell(
                      key: const Key('appbar_user_profile_button'),
                      borderRadius: BorderRadius.circular(8),
                      onTap: () {
                        setState(() {
                          _selectedIndex = 2;
                        });
                      },
                      child: Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 10,
                          vertical: 6,
                        ),
                        decoration: BoxDecoration(
                          color: _selectedIndex == 2
                              ? AppColors.primary
                              : AppColors.primarySoft,
                          borderRadius: BorderRadius.circular(8),
                          border: Border.all(
                            color: _selectedIndex == 2
                                ? AppColors.primary
                                : AppColors.primaryBorder,
                          ),
                        ),
                        child: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: <Widget>[
                            Icon(
                              Icons.person_outline,
                              size: 16,
                              color: _selectedIndex == 2
                                  ? Colors.white
                                  : AppColors.primary,
                            ),
                            const SizedBox(width: 6),
                            Text(
                              userLabel,
                              key: const Key('appbar_user_display_name'),
                              style: TextStyle(
                                fontSize: 13,
                                fontWeight: FontWeight.w700,
                                color: _selectedIndex == 2
                                    ? Colors.white
                                    : AppColors.primary,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              IconButton(
                key: const Key('appbar_logout_button'),
                tooltip: 'Cerrar sesión',
                icon: const Icon(Icons.logout, color: AppColors.textPrimary),
                onPressed: () => _confirmLogout(context),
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
              : _selectedIndex == 1
                  ? const HistoryPage()
                  : ProfilePage(
                      onProfileLoaded: (ClientProfile profile) {
                        final String firstName = profile.nombre
                            .trim()
                            .split(RegExp(r'\s+'))
                            .first;
                        final String firstLastName = profile.apellidoPaterno
                            .trim()
                            .split(RegExp(r'\s+'))
                            .first;
                        final String shortName =
                            '$firstName $firstLastName'.trim();
                        if (shortName.isNotEmpty &&
                            shortName != _loadedProfileShortName) {
                          setState(() {
                            _loadedProfileShortName = shortName;
                          });
                        }
                      },
                    ),
          bottomNavigationBar: Container(
            decoration: const BoxDecoration(
              color: AppColors.surface,
              border: Border(
                top: BorderSide(color: AppColors.border),
              ),
            ),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: <Widget>[
                Row(
                  children: <Widget>[
                    Expanded(
                      child: Container(
                        height: 3,
                        color: _selectedIndex == 0
                            ? AppColors.primary
                            : Colors.transparent,
                      ),
                    ),
                    Expanded(
                      child: Container(
                        height: 3,
                        color: _selectedIndex == 1
                            ? AppColors.primary
                            : Colors.transparent,
                      ),
                    ),
                  ],
                ),
                BottomNavigationBar(
                  backgroundColor: AppColors.surface,
                  elevation: 0,
                  selectedItemColor: _selectedIndex == 2
                      ? AppColors.textSecondary
                      : AppColors.primary,
                  unselectedItemColor: AppColors.textSecondary,
                  selectedLabelStyle: TextStyle(
                    fontWeight: _selectedIndex == 2
                        ? FontWeight.w500
                        : FontWeight.w700,
                  ),
                  currentIndex: _selectedIndex > 1 ? 0 : _selectedIndex,
                  onTap: (int idx) {
                    setState(() {
                      _selectedIndex = idx;
                    });
                    if (idx == 1) {
                      context
                          .read<HistoryBloc>()
                          .add(const HistoryStartedEvent());
                    }
                  },
                  items: const <BottomNavigationBarItem>[
                    BottomNavigationBarItem(
                      icon: Icon(Icons.storefront_outlined),
                      label: 'Catálogo',
                    ),
                    BottomNavigationBarItem(
                      icon: Icon(Icons.receipt_long_outlined),
                      label: 'Historial',
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}
