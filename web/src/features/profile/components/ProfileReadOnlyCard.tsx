import { formatCurrency } from '../../../shared/utils/formatters'
import type {
  ClienteRegistradoResponse,
  CuentaRegistradaResumen,
} from '../../auth/types/authTypes'

interface ProfileReadOnlyCardProps {
  readonly profile: ClienteRegistradoResponse
}

function formatFullName(profile: ClienteRegistradoResponse): string {
  return [
    profile.nombre,
    profile.segundoNombre,
    profile.apellidoPaterno,
    profile.apellidoMaterno,
  ]
    .filter((part): part is string => Boolean(part && part.trim() !== ''))
    .map((part) => part.trim())
    .join(' ')
}

function formatSexLabel(sexo?: string): string {
  if (!sexo) {
    return 'No especificado'
  }
  const normalized = sexo.trim().toUpperCase()
  if (normalized === 'M') return 'Masculino (M)'
  if (normalized === 'F') return 'Femenino (F)'
  if (normalized === 'X') return 'No binario (X)'
  return normalized
}

function selectActiveAccount(
  cuentas: readonly CuentaRegistradaResumen[],
): CuentaRegistradaResumen | null {
  if (!cuentas || cuentas.length === 0) {
    return null
  }
  return cuentas.find((cuenta) => cuenta.activa) ?? cuentas[0]
}

export function ProfileReadOnlyCard({ profile }: ProfileReadOnlyCardProps) {
  const fullName = formatFullName(profile)
  const activeAccount = selectActiveAccount(profile.cuentas)

  return (
    <section
      className="profile-readonly-card"
      aria-labelledby="profile-readonly-heading"
    >
      <div className="profile-card-header profile-card-header-navy">
        <div className="profile-header-title-group">
          <h2 id="profile-readonly-heading">Identidad Oficial y Cuenta Bancaria</h2>
        </div>
      </div>

      <div className="profile-card-body">
        <div className="profile-account-banner">
          <div className="profile-account-banner-top">
            <div className="profile-account-title-wrap">
              <span
                className="material-symbols-outlined profile-account-icon"
                aria-hidden="true"
              >
                account_balance
              </span>
              <div>
                <span className="profile-account-caption">Cuenta Bancaria Activa</span>
                <strong
                  className="profile-account-number"
                  data-testid="profile-account-number"
                >
                  {activeAccount ? activeAccount.numeroCuenta : 'Sin cuenta asignada'}
                </strong>
              </div>
            </div>
            {activeAccount && (
              <span
                className={
                  activeAccount.activa
                    ? 'profile-account-status status-active'
                    : 'profile-account-status status-inactive'
                }
                data-testid="profile-account-status"
              >
                {activeAccount.estatus}
              </span>
            )}
          </div>

          <div className="profile-account-balance-box">
            <span className="profile-balance-label">Saldo actual disponible</span>
            <strong
              className="profile-balance-amount"
              data-testid="profile-account-balance"
            >
              {activeAccount ? `${formatCurrency(activeAccount.saldo)} MXN` : '$0.00 MXN'}
            </strong>
          </div>
        </div>

        <div className="profile-readonly-notice">
          <span className="material-symbols-outlined profile-lock-icon" aria-hidden="true">
            lock
          </span>
          <span>
            Datos oficiales protegidos por normativa bancaria (solo lectura). La CURP y el
            RFC son inmutables.
          </span>
        </div>

        <dl className="profile-readonly-grid">
          <div className="profile-readonly-item profile-readonly-item-full">
            <dt>
              <span>Nombre completo del titular</span>
              <span
                className="material-symbols-outlined profile-field-lock"
                aria-hidden="true"
              >
                lock
              </span>
            </dt>
            <dd data-testid="profile-fullname">{fullName}</dd>
          </div>

          <div className="profile-readonly-item">
            <dt>
              <span>CURP</span>
              <span className="profile-immutable-pill">Verificado</span>
            </dt>
            <dd className="profile-mono-value" data-testid="profile-curp">
              {profile.curp}
            </dd>
          </div>

          <div className="profile-readonly-item">
            <dt>
              <span>RFC</span>
              <span className="profile-immutable-pill">Verificado</span>
            </dt>
            <dd className="profile-mono-value" data-testid="profile-rfc">
              {profile.rfc}
            </dd>
          </div>

          <div className="profile-readonly-item">
            <dt>
              <span>Fecha de nacimiento</span>
              <span
                className="material-symbols-outlined profile-field-lock"
                aria-hidden="true"
              >
                lock
              </span>
            </dt>
            <dd data-testid="profile-birthdate">
              {profile.fechaNacimiento ?? 'No disponible'}
            </dd>
          </div>

          <div className="profile-readonly-item">
            <dt>
              <span>Sexo</span>
              <span
                className="material-symbols-outlined profile-field-lock"
                aria-hidden="true"
              >
                lock
              </span>
            </dt>
            <dd data-testid="profile-sex">{formatSexLabel(profile.sexo)}</dd>
          </div>

          <div className="profile-readonly-item">
            <dt>
              <span>Nacionalidad</span>
              <span
                className="material-symbols-outlined profile-field-lock"
                aria-hidden="true"
              >
                lock
              </span>
            </dt>
            <dd data-testid="profile-nationality">{profile.nacionalidad ?? 'MEX'}</dd>
          </div>
        </dl>
      </div>
    </section>
  )
}
