import { useCallback, useEffect, useState } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import { useAuth } from '../../auth/hooks/useAuth'
import type {
  ClienteRegistradoResponse,
  EstadoCivil,
} from '../../auth/types/authTypes'
import {
  profileService,
  type ClientePatchEditableInput,
} from '../services/profileService'

export interface ProfileEditableValues {
  readonly correo: string
  readonly telefonoMovil: string
  readonly telefonoAlternativo: string
  readonly estadoCivil: EstadoCivil
  readonly ocupacion: string
  readonly empresa: string
  readonly ingresoMensual: number
}

export interface UseProfileReturn {
  readonly profile: ClienteRegistradoResponse | null
  readonly loading: boolean
  readonly saving: boolean
  readonly error: string | null
  readonly successMessage: string | null
  readonly refreshProfile: () => Promise<void>
  readonly saveProfile: (values: ProfileEditableValues) => Promise<boolean>
  readonly clearFeedback: () => void
}

export function useProfile(): UseProfileReturn {
  const { session, updateSessionProfile } = useAuth()
  const [profile, setProfile] = useState<ClienteRegistradoResponse | null>(null)
  const [loading, setLoading] = useState<boolean>(true)
  const [saving, setSaving] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)

  const refreshProfile = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const fetched = await profileService.getAuthenticatedProfile()
      if (!fetched) {
        setError('No fue posible obtener la información del perfil del titular.')
        setProfile(null)
        return
      }
      setProfile(fetched)
      updateSessionProfile({
        correo: fetched.correo,
        nombre: fetched.nombre,
        apellidoPaterno: fetched.apellidoPaterno,
      })
    } catch (err: unknown) {
      const classified = classifyError(err)
      setError(classified.message)
    } finally {
      setLoading(false)
    }
  }, [updateSessionProfile])

  useEffect(() => {
    void refreshProfile()
  }, [refreshProfile])

  const saveProfile = useCallback(
    async (values: ProfileEditableValues): Promise<boolean> => {
      const clienteId = profile?.id ?? session?.clienteId ?? null
      if (!clienteId) {
        setError('No se identificó el ID del cliente en la sesión activa.')
        return false
      }

      setSaving(true)
      setError(null)
      setSuccessMessage(null)

      const patchInput: ClientePatchEditableInput = {
        id: clienteId,
        correo: values.correo,
        telefonoMovil: values.telefonoMovil,
        telefonoAlternativo: values.telefonoAlternativo,
        estadoCivil: values.estadoCivil,
        ocupacion: values.ocupacion,
        empresa: values.empresa,
        ingresoMensual: values.ingresoMensual,
      }

      try {
        const updated = await profileService.patchProfile(patchInput)
        setProfile(updated)
        updateSessionProfile({
          correo: updated.correo,
          nombre: updated.nombre,
          apellidoPaterno: updated.apellidoPaterno,
        })
        setSuccessMessage(
          'Sus datos de contacto e información laboral se actualizaron correctamente.',
        )
        return true
      } catch (err: unknown) {
        const classified = classifyError(err)
        setError(classified.message)
        return false
      } finally {
        setSaving(false)
      }
    },
    [profile?.id, session?.clienteId, updateSessionProfile],
  )

  const clearFeedback = useCallback(() => {
    setError(null)
    setSuccessMessage(null)
  }, [])

  return {
    profile,
    loading,
    saving,
    error,
    successMessage,
    refreshProfile,
    saveProfile,
    clearFeedback,
  }
}
