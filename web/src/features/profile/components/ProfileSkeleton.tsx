export function ProfileSkeleton() {
  return (
    <div
      className="profile-two-column-layout"
      aria-busy="true"
      aria-label="Cargando información del perfil"
      data-testid="profile-skeleton"
    >
      <section className="profile-readonly-card">
        <div className="profile-card-header profile-card-header-navy">
          <span
            className="skeleton-block"
            style={{ width: '65%', height: '1.25rem', opacity: 0.35 }}
          />
        </div>
        <div className="profile-card-body">
          <div
            className="skeleton-block"
            style={{ width: '100%', height: '110px', borderRadius: '0.75rem', marginBottom: '1.25rem' }}
          />
          <div className="profile-readonly-grid">
            {[0, 1, 2, 3, 4].map((idx) => (
              <div
                key={idx}
                className={
                  idx === 0
                    ? 'profile-readonly-item profile-readonly-item-full'
                    : 'profile-readonly-item'
                }
              >
                <span
                  className="skeleton-block"
                  style={{ width: '48%', height: '0.75rem', marginBottom: '0.5rem' }}
                />
                <span
                  className="skeleton-block"
                  style={{ width: '80%', height: '1rem' }}
                />
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="profile-editable-card">
        <div className="profile-card-header profile-card-header-blue">
          <span
            className="skeleton-block"
            style={{ width: '55%', height: '1.25rem', opacity: 0.35 }}
          />
        </div>
        <div className="profile-card-body">
          <div className="register-grid">
            {[0, 1, 2, 3, 4, 5].map((idx) => (
              <div key={idx} className="form-group">
                <span
                  className="skeleton-block"
                  style={{ width: '50%', height: '0.8rem', marginBottom: '0.35rem' }}
                />
                <span
                  className="skeleton-block"
                  style={{ width: '100%', height: '2.5rem', borderRadius: '0.5rem' }}
                />
              </div>
            ))}
          </div>
        </div>
      </section>
    </div>
  )
}
