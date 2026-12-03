import { useState } from 'react'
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
  const [confirmLogoutOpen, setConfirmLogoutOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  const isHistorial = location.pathname.startsWith('/historial')
  const isPerfil = location.pathname.startsWith('/perfil')
  const isCatalogo = !isHistorial && !isPerfil

  const handleConfirmLogout = async () => {
    setLoggingOut(true)
    try {
      await logout()
      setConfirmLogoutOpen(false)
      await navigate('/login', { replace: true })
    } finally {
      setLoggingOut(false)
    }
  }

  return (
    <>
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
              className={
                isPerfil
                  ? 'user-email user-profile-chip active'
                  : 'user-email user-profile-chip'
              }
              aria-current={isPerfil ? 'page' : undefined}
              title={`Ir a Mi Perfil (${session.correo})`}
            >
              <span className="material-symbols-outlined user-chip-icon" aria-hidden="true">
                account_circle
              </span>
              <span>{formatUserDisplayName(session)}</span>
            </Link>
          )}
          <button
            type="button"
            onClick={() => setConfirmLogoutOpen(true)}
            className="btn-logout"
          >
            Cerrar Sesión
          </button>
        </div>
      </header>

      {confirmLogoutOpen && (
        <div
          className="modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-labelledby="logout-confirm-title"
        >
          <div className="modal-card">
            <h2 id="logout-confirm-title">¿Cerrar sesión?</h2>
            <p className="modal-subtitle">
              ¿Está seguro de que desea cerrar su sesión actual?
            </p>
            <div className="modal-actions">
              <button
                type="button"
                onClick={() => setConfirmLogoutOpen(false)}
                disabled={loggingOut}
                className="btn-secondary"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={() => void handleConfirmLogout()}
                disabled={loggingOut}
                aria-busy={loggingOut}
                className="btn-danger"
              >
                {loggingOut ? 'Cerrando...' : 'Sí, cerrar sesión'}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
