interface LoadingSpinnerProps {
  readonly label?: string
}

export function LoadingSpinner({ label = 'Cargando...' }: LoadingSpinnerProps) {
  return (
    <output aria-live="polite" className="loading-spinner">
      <span className="spinner-circle" aria-hidden="true" />
      <span>{label}</span>
    </output>
  )
}
