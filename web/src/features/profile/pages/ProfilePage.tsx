import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { LoadingSpinner } from '../../../shared/components/LoadingSpinner'
import { ProfileEditForm } from '../components/ProfileEditForm'
import { ProfileReadOnlyCard } from '../components/ProfileReadOnlyCard'
import { useProfile } from '../hooks/useProfile'

export function ProfilePage() {
  const {
    profile,
    loading,
    saving,
    error,
    successMessage,
    refreshProfile,
    saveProfile,
  } = useProfile()

  return (
    <div className="profile-page">
      <div className="page-header profile-page-header">
        <div>
          <span className="checkout-step-tag">EXPEDIENTE DEL TITULAR</span>
          <h1>Mi Perfil</h1>
          <p className="checkout-subtitle">
            Consulte su identidad oficial verificada y actualice sus medios de contacto o
            datos laborales.
          </p>
        </div>
        <button
          type="button"
          onClick={() => void refreshProfile()}
          disabled={loading || saving}
          aria-busy={loading}
          className="btn-secondary"
        >
          <span className="material-symbols-outlined profile-btn-icon" aria-hidden="true">
            refresh
          </span>
          <span>Actualizar datos</span>
        </button>
      </div>

      <ErrorAlert message={error} />

      {successMessage && (
        <div role="status" className="success-alert profile-success-banner">
          <span className="material-symbols-outlined profile-success-icon" aria-hidden="true">
            check_circle
          </span>
          <span>{successMessage}</span>
        </div>
      )}

      {loading && !profile ? (
        <LoadingSpinner label="Consultando información oficial del titular..." />
      ) : profile ? (
        <div className="profile-two-column-layout">
          <ProfileReadOnlyCard profile={profile} />
          <ProfileEditForm profile={profile} saving={saving} onSave={saveProfile} />
        </div>
      ) : null}
    </div>
  )
}
