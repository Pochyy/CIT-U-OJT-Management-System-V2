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

export function resetHttpState(): void {
  accessToken = null
  refreshHandler = null
}
