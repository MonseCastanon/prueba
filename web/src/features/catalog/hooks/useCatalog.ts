import { useCallback, useEffect, useMemo, useState } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import { catalogService, type CatalogProduct } from '../services/catalogService'

export interface UseCatalogReturn {
  readonly products: CatalogProduct[]
  readonly filteredProducts: CatalogProduct[]
  readonly categories: string[]
  readonly selectedCategories: string[]
  readonly searchQuery: string
  readonly loading: boolean
  readonly error: string | null
  readonly toggleCategory: (category: string) => void
  readonly clearCategories: () => void
  readonly setSearchQuery: (query: string) => void
  readonly refresh: () => Promise<void>
  readonly findById: (idProducto: number) => CatalogProduct | undefined
}

export function useCatalog(): UseCatalogReturn {
  const [products, setProducts] = useState<CatalogProduct[]>([])
  const [selectedCategories, setSelectedCategories] = useState<string[]>([])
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
    return Array.from(unique)
  }, [products])

  const toggleCategory = useCallback((category: string) => {
    if (category === 'TODAS') {
      setSelectedCategories([])
      return
    }
    setSelectedCategories((prev) =>
      prev.includes(category)
        ? prev.filter((item) => item !== category)
        : [...prev, category],
    )
  }, [])

  const clearCategories = useCallback(() => {
    setSelectedCategories([])
  }, [])

  const filteredProducts = useMemo(() => {
    const normalizedQuery = searchQuery.trim().toLowerCase()
    return products.filter((item) => {
      const matchesCategory =
        selectedCategories.length === 0 ||
        selectedCategories.includes(item.servicio)
      const matchesQuery =
        normalizedQuery === '' ||
        item.producto.toLowerCase().includes(normalizedQuery) ||
        item.servicio.toLowerCase().includes(normalizedQuery)
      return matchesCategory && matchesQuery
    })
  }, [products, selectedCategories, searchQuery])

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
    selectedCategories,
    searchQuery,
    loading,
    error,
    toggleCategory,
    clearCategories,
    setSearchQuery,
    refresh,
    findById,
  }
}
