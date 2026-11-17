import { useContext, type ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { AuthContext } from '../../features/auth/context/AuthContext'

interface AuthGuardProps {
  readonly children: ReactNode
}

export function AuthGuard({ children }: AuthGuardProps) {
  const context = useContext(AuthContext)
  const location = useLocation()

  if (!context || !context.isAuthenticated) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />
  }

  return <>{children}</>
}
