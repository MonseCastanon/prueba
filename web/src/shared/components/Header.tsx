import { Link, useLocation, useNavigate } from 'react-router-dom'
import type { StoredSession } from '../../core/security/sessionStore'
import { useAuth } from '../../features/auth/hooks/useAuth'

function formatUserDisplayName(session: StoredSession): string {
  const firstName = session.nombre?.trim().split(/\s+/)[0] ?? ''
  const firstLastName = session.apellidoPaterno?.trim().split(/\s+/)[0] ?? ''
  const combined = `${firstName} ${firstLastName}`.trim()
  return combined !== '' ? combined : session.correo
}

export function Header() {
  const { session, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const isHistorial = location.pathname.startsWith('/historial')
  const isPerfil = location.pathname.startsWith('/perfil')
  const isCatalogo = !isHistorial && !isPerfil

  const handleLogout = async () => {
    await logout()
    await navigate('/login', { replace: true })
  }

  return (
    <header className="app-header">
      <div className="header-brand">
        <Link to="/catalogo" className="brand-link">
          GestoPago Comercio Digital
        </Link>
      </div>
      <nav className="header-nav" aria-label="Navegación principal">
        <Link
          to="/catalogo"
          className={isCatalogo ? 'nav-link active' : 'nav-link'}
          aria-current={isCatalogo ? 'page' : undefined}
        >
          Catálogo
        </Link>
        <Link
          to="/historial"
          className={isHistorial ? 'nav-link active' : 'nav-link'}
          aria-current={isHistorial ? 'page' : undefined}
        >
          Historial
        </Link>
      </nav>
      <div className="header-user">
        {session && (
          <Link
            to="/perfil"
            className={isPerfil ? 'user-email user-profile-chip active' : 'user-email user-profile-chip'}
            aria-current={isPerfil ? 'page' : undefined}
            title={`Ir a Mi Perfil (${session.correo})`}
          >
            <span className="material-symbols-outlined user-chip-icon" aria-hidden="true">
              account_circle
            </span>
            <span>{formatUserDisplayName(session)}</span>
          </Link>
        )}
        <button type="button" onClick={() => void handleLogout()} className="btn-logout">
          Cerrar Sesión
        </button>
      </div>
    </header>
  )
}
