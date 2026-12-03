import { useCallback, useEffect, useState } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import {
  historyService,
  type HistorialCompraItem,
  type HistorialPaginaResponse,
} from '../services/historyService'

export interface UseHistoryReturn {
  readonly items: HistorialCompraItem[]
  readonly page: number
  readonly size: number
  readonly totalElements: number
  readonly totalPages: number
  readonly loading: boolean
  readonly error: string | null
  readonly selectedItem: HistorialCompraItem | null
  readonly setSelectedItem: (item: HistorialCompraItem | null) => void
  readonly goToPage: (nextPage: number) => Promise<void>
  readonly refresh: () => Promise<void>
}

export function useHistory(initialPage = 0, initialSize = 10): UseHistoryReturn {
  const [data, setData] = useState<HistorialPaginaResponse>({
    contenido: [],
    pagina: initialPage,
    tamano: initialSize,
    totalElementos: 0,
    totalPaginas: 0,
  })
  const [loading, setLoading] = useState<boolean>(true)
  const [error, setError] = useState<string | null>(null)
  const [selectedItem, setSelectedItem] = useState<HistorialCompraItem | null>(null)

  const loadPage = useCallback(
    async (targetPage: number) => {
      setLoading(true)
      setError(null)
      try {
        const result = await historyService.getSuccessfulPurchases(targetPage, initialSize)
        setData(result)
      } catch (err: unknown) {
        const classified = classifyError(err)
        setError(classified.message)
      } finally {
        setLoading(false)
      }
    },
    [initialSize],
  )

  useEffect(() => {
    void loadPage(initialPage)
  }, [loadPage, initialPage])

  const goToPage = useCallback(
    async (nextPage: number) => {
      if (nextPage < 0) {
        return
      }
      await loadPage(nextPage)
    },
    [loadPage],
  )

  const refresh = useCallback(async () => {
    await loadPage(data.pagina)
  }, [loadPage, data.pagina])

  return {
    items: data.contenido,
    page: data.pagina,
    size: data.tamano,
    totalElements: data.totalElementos,
    totalPages: data.totalPaginas,
    loading,
    error,
    selectedItem,
    setSelectedItem,
    goToPage,
    refresh,
  }
}
