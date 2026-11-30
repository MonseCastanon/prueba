import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { ProfileEditForm } from '../components/ProfileEditForm'
import { ProfileReadOnlyCard } from '../components/ProfileReadOnlyCard'
import { ProfileSkeleton } from '../components/ProfileSkeleton'
import { useProfile } from '../hooks/useProfile'

export function ProfilePage() {
  const {
    profile,
    loading,
    saving,
    error,
    successMessage,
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
        <ProfileSkeleton />
      ) : profile ? (
        <div className="profile-two-column-layout">
          <ProfileReadOnlyCard profile={profile} />
          <ProfileEditForm profile={profile} saving={saving} onSave={saveProfile} />
        </div>
      ) : null}
    </div>
  )
}
