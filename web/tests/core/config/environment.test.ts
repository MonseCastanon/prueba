import { describe, expect, it } from 'vitest'
import { loadEnvironment } from '../../../src/core/config/environment'

describe('loadEnvironment', () => {
  it('usa valores por defecto cuando no hay variables', () => {
    expect(loadEnvironment({})).toEqual({
      apiBaseUrl: 'http://localhost:8080',
      requestTimeoutMs: 30000,
    })
  })

  it('usa valores por defecto cuando las variables estan vacias', () => {
    expect(loadEnvironment({ VITE_API_BASE_URL: '  ', VITE_REQUEST_TIMEOUT_MS: '' })).toEqual({
      apiBaseUrl: 'http://localhost:8080',
      requestTimeoutMs: 30000,
    })
  })

  it('normaliza la URL eliminando barras finales', () => {
    const env = loadEnvironment({ VITE_API_BASE_URL: 'https://api.example.com//' })
    expect(env.apiBaseUrl).toBe('https://api.example.com')
  })

  it('lee el timeout configurado', () => {
    expect(loadEnvironment({ VITE_REQUEST_TIMEOUT_MS: '5000' }).requestTimeoutMs).toBe(5000)
  })

  it('rechaza una URL malformada', () => {
    expect(() => loadEnvironment({ VITE_API_BASE_URL: 'no-es-url' })).toThrow('no es una URL valida')
  })

  it('rechaza protocolos distintos de http/https', () => {
    expect(() => loadEnvironment({ VITE_API_BASE_URL: 'ftp://host' })).toThrow('http o https')
  })

  it.each(['abc', '0', '-5', '1.5'])('rechaza el timeout invalido %s', (value) => {
    expect(() => loadEnvironment({ VITE_REQUEST_TIMEOUT_MS: value })).toThrow('entero positivo')
  })
})
