import type {
  AttendanceDay,
  CoordinatorAttendance,
  StudentAttendance,
} from '@/features/attendance/types'
import { apiDownload, apiFetch, saveBlob } from '@/shared/lib/http'

export function getStudentAttendance(): Promise<StudentAttendance> {
  return apiFetch<StudentAttendance>('/student/attendance')
}

export function timeIn(): Promise<AttendanceDay> {
  return apiFetch<AttendanceDay>('/student/attendance/time-in', { method: 'POST' })
}

export function timeOut(): Promise<AttendanceDay> {
  return apiFetch<AttendanceDay>('/student/attendance/time-out', { method: 'POST' })
}

export function getCoordinatorAttendance(
  from?: string,
  to?: string,
): Promise<CoordinatorAttendance> {
  const params = new URLSearchParams()
  if (from) params.set('from', from)
  if (to) params.set('to', to)
  const query = params.toString()
  return apiFetch<CoordinatorAttendance>(`/coordinator/attendance${query ? `?${query}` : ''}`)
}

export async function exportCoordinatorAttendance(from: string, to: string): Promise<void> {
  const params = new URLSearchParams({ from, to })
  const { blob, filename } = await apiDownload(
    `/coordinator/attendance/export?${params.toString()}`,
  )
  saveBlob(blob, filename)
}
