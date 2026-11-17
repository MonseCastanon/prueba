interface ErrorAlertProps {
  readonly message: string | null
  readonly onDismiss?: () => void
}

export function ErrorAlert({ message, onDismiss }: ErrorAlertProps) {
  if (!message) {
    return null
  }

  return (
    <div role="alert" className="error-alert">
      <span>{message}</span>
      {onDismiss && (
        <button type="button" onClick={onDismiss} className="btn-dismiss" aria-label="Cerrar alerta">
          ×
        </button>
      )}
    </div>
  )
}
