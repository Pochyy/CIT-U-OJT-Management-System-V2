import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import {
  apiDownload,
  apiFetch,
  resetHttpState,
  setAccessToken,
  setRefreshHandler,
} from '@/shared/lib/http'

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

describe('apiFetch', () => {
  beforeEach(() => {
    resetHttpState()
  })

  afterEach(() => {
    resetHttpState()
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('attaches the in-memory access token', async () => {
    setAccessToken('access-123')
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ ok: true }))
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiFetch<{ ok: boolean }>('/auth/me')

    expect(result).toEqual({ ok: true })
    const request = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(request[0]).toBe('/api/v1/auth/me')
    const headers = request[1].headers as Headers
    expect(headers.get('Authorization')).toBe('Bearer access-123')
  })

  it('refreshes once on 401 and retries the request', async () => {
    setAccessToken('expired')
    const refreshed = vi.fn(async () => 'fresh-token')
    setRefreshHandler(refreshed)

    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ detail: 'expired' }, 401))
      .mockResolvedValueOnce(jsonResponse({ ok: true }))
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiFetch<{ ok: boolean }>('/students/me')

    expect(refreshed).toHaveBeenCalledTimes(1)
    expect(fetchMock).toHaveBeenCalledTimes(2)
    expect(result).toEqual({ ok: true })
    const secondRequest = fetchMock.mock.calls[1] as [string, RequestInit]
    const headers = secondRequest[1].headers as Headers
    expect(headers.get('Authorization')).toBe('Bearer fresh-token')
  })

  it('does not retry when refresh fails', async () => {
    setAccessToken('expired')
    setRefreshHandler(async () => null)

    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ detail: 'expired' }, 401))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiFetch('/students/me')).rejects.toMatchObject({ status: 401 })
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })

  it('maps ProblemDetail responses to ApiError', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ detail: 'Not allowed', code: 'FORBIDDEN', errors: { login: 'bad' } }, 403),
    )
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiFetch('/students/me')).rejects.toMatchObject({
      name: 'ApiError',
      message: 'Not allowed',
      status: 403,
      code: 'FORBIDDEN',
      fieldErrors: { login: 'bad' },
    })
  })

  it('downloads a file with the access token and parses the filename', async () => {
    setAccessToken('download-token')
    const fetchMock = vi.fn().mockResolvedValue(
      new Response('file-bytes', {
        status: 200,
        headers: { 'Content-Disposition': 'attachment; filename="resume.pdf"' },
      }),
    )
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiDownload('/documents/5/download')

    expect(result.filename).toBe('resume.pdf')
    expect(result.blob.size).toBeGreaterThan(0)
    const request = fetchMock.mock.calls[0] as [string, RequestInit]
    const headers = request[1].headers as Headers
    expect(headers.get('Authorization')).toBe('Bearer download-token')
  })
})
