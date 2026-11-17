import { useCallback, useEffect, useMemo, useState } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import { catalogService, type CatalogProduct } from '../services/catalogService'

export interface UseCatalogReturn {
  readonly products: CatalogProduct[]
  readonly filteredProducts: CatalogProduct[]
  readonly categories: string[]
  readonly selectedCategory: string
  readonly searchQuery: string
  readonly loading: boolean
  readonly error: string | null
  readonly setSelectedCategory: (category: string) => void
  readonly setSearchQuery: (query: string) => void
  readonly refresh: () => Promise<void>
  readonly findById: (idProducto: number) => CatalogProduct | undefined
}

export function useCatalog(): UseCatalogReturn {
  const [products, setProducts] = useState<CatalogProduct[]>([])
  const [selectedCategory, setSelectedCategory] = useState<string>('TODAS')
  const [searchQuery, setSearchQuery] = useState<string>('')
  const [loading, setLoading] = useState<boolean>(true)
  const [error, setError] = useState<string | null>(null)

  const loadCatalog = useCallback(async (forceRefresh = false) => {
    setLoading(true)
    setError(null)
    try {
      const list = await catalogService.getCatalog(forceRefresh)
      setProducts(list)
    } catch (err: unknown) {
      const classified = classifyError(err)
      setError(classified.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadCatalog(false)
  }, [loadCatalog])

  const categories = useMemo(() => {
    const unique = new Set<string>()
    for (const item of products) {
      if (item.servicio && item.servicio.trim() !== '') {
        unique.add(item.servicio.trim())
      }
    }
    return ['TODAS', ...Array.from(unique)]
  }, [products])

  const filteredProducts = useMemo(() => {
    const normalizedQuery = searchQuery.trim().toLowerCase()
    return products.filter((item) => {
      const matchesCategory =
        selectedCategory === 'TODAS' || item.servicio === selectedCategory
      const matchesQuery =
        normalizedQuery === '' ||
        item.producto.toLowerCase().includes(normalizedQuery) ||
        item.servicio.toLowerCase().includes(normalizedQuery)
      return matchesCategory && matchesQuery
    })
  }, [products, selectedCategory, searchQuery])

  const refresh = useCallback(async () => {
    await loadCatalog(true)
  }, [loadCatalog])

  const findById = useCallback(
    (idProducto: number) => products.find((p) => p.idProducto === idProducto),
    [products],
  )

  return {
    products,
    filteredProducts,
    categories,
    selectedCategory,
    searchQuery,
    loading,
    error,
    setSelectedCategory,
    setSearchQuery,
    refresh,
    findById,
  }
}
