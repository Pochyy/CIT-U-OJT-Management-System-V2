import type { ApiProblem } from '@/shared/types/api'

const API_BASE = (import.meta.env.VITE_API_BASE_URL ?? '/api/v1').replace(/\/$/, '')

let accessToken: string | null = null
let refreshHandler: (() => Promise<string | null>) | null = null

export function setAccessToken(token: string | null): void {
  accessToken = token
}

export function getAccessToken(): string | null {
  return accessToken
}

export function setRefreshHandler(handler: (() => Promise<string | null>) | null): void {
  refreshHandler = handler
}

export class ApiError extends Error {
  readonly status: number
  readonly code?: string
  readonly fieldErrors?: Record<string, string>

  constructor(message: string, status: number, code?: string, fieldErrors?: Record<string, string>) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
  }
}

async function toApiError(response: Response): Promise<ApiError> {
  let problem: ApiProblem | null = null
  try {
    problem = (await response.json()) as ApiProblem
  } catch {
    // Non-JSON error body; fall back to the status text below.
  }

  const fallback = response.statusText || 'Request failed'
  const message = problem?.detail ?? problem?.title ?? fallback
  return new ApiError(message, response.status, problem?.code, problem?.errors)
}

export interface ApiOptions extends Omit<RequestInit, 'body'> {
  body?: BodyInit | object | null
  auth?: boolean
}

function buildBody(body: ApiOptions['body']): BodyInit | undefined {
  if (body === undefined || body === null) return undefined
  if (typeof body === 'string' || body instanceof FormData || body instanceof Blob || body instanceof URLSearchParams) {
    return body
  }
  return JSON.stringify(body)
}

export async function apiFetch<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const { auth = true, body, headers: rawHeaders, ...rest } = options
  const headers = new Headers(rawHeaders)

  if (body !== undefined && !(body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (auth && accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`)
  }

  const send = (): Promise<Response> =>
    fetch(`${API_BASE}${path}`, {
      ...rest,
      headers,
      body: buildBody(body),
      credentials: 'include',
    })

  let response = await send()

  if (response.status === 401 && auth && refreshHandler) {
    const renewed = await refreshHandler()
    if (renewed) {
      headers.set('Authorization', `Bearer ${renewed}`)
      response = await send()
    }
  }

  if (!response.ok) {
    throw await toApiError(response)
  }

  if (response.status === 204) {
    return undefined as T
  }

  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export interface DownloadedBlob {
  blob: Blob
  filename: string
}

export async function apiDownload(path: string): Promise<DownloadedBlob> {
  const headers = new Headers()
  if (accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`)
  }

  const send = (): Promise<Response> =>
    fetch(`${API_BASE}${path}`, { headers, credentials: 'include' })

  let response = await send()

  if (response.status === 401 && refreshHandler) {
    const renewed = await refreshHandler()
    if (renewed) {
      headers.set('Authorization', `Bearer ${renewed}`)
      response = await send()
    }
  }

  if (!response.ok) {
    throw await toApiError(response)
  }

  return {
    blob: await response.blob(),
    filename: filenameFromDisposition(response.headers.get('Content-Disposition')),
  }
}

export function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

function filenameFromDisposition(value: string | null): string {
  if (!value) return 'document'
  const encoded = /filename\*=UTF-8''([^;]+)/i.exec(value)
  if (encoded?.[1]) {
    try {
      return decodeURIComponent(encoded[1])
    } catch {
      return 'document'
    }
  }
  const quoted = /filename="([^"]+)"/i.exec(value)
  return quoted?.[1] ?? 'document'
}

export function resetHttpState(): void {
  accessToken = null
  refreshHandler = null
}
