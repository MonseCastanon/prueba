import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../features/auth/hooks/useAuth'

export function Header() {
  const { session, logout } = useAuth()
  const navigate = useNavigate()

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
        <Link to="/catalogo" className="nav-link">
          Catálogo
        </Link>
        <Link to="/historial" className="nav-link">
          Historial
        </Link>
      </nav>
      <div className="header-user">
        {session && <span className="user-email">{session.correo}</span>}
        <button type="button" onClick={() => void handleLogout()} className="btn-logout">
          Cerrar Sesión
        </button>
      </div>
    </header>
  )
}
