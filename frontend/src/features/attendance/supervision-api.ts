import { apiFetch } from '@/shared/lib/http'

export type LeaveType = 'SICK' | 'VACATION' | 'EMERGENCY' | 'OTHER'
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'

export interface LeaveRequest {
  id: number
  applicationId: number
  studentId: number
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  startDate: string
  endDate: string
  leaveType: LeaveType
  reason: string
  status: LeaveStatus
  reviewNotes: string | null
  reviewedAt: string | null
  createdAt: string
}

export type TimesheetStatus = 'SUBMITTED' | 'APPROVED' | 'REJECTED'

export interface Timesheet {
  id: number
  applicationId: number
  studentId: number
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  weekStart: string
  weekEnd: string
  status: TimesheetStatus
  submittedAt: string
  reviewedAt: string | null
  reviewNotes: string | null
  totalMinutes: number
}

export interface AttendanceSession {
  id: number
  applicationId: number
  workDate: string
  timeIn: string | null
  timeOut: string | null
  status: string
  minutesWorked: number | null
  source: string
  remarks: string | null
}

export interface TimesheetDetail {
  timesheet: Timesheet
  sessions: AttendanceSession[]
}

export interface WeeklyJournal {
  id: number
  applicationId: number
  studentId: number
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  weekStart: string
  weekEnd: string
  summary: string
  status: 'SUBMITTED' | 'REVIEWED'
  submittedAt: string
  reviewedAt: string | null
  reviewNotes: string | null
}

export interface Holiday {
  id: number
  date: string
  name: string
}

export function getMyLeaveRequests(): Promise<LeaveRequest[]> {
  return apiFetch('/student/leave-requests')
}

export function createLeaveRequest(input: {
  startDate: string
  endDate: string
  leaveType: LeaveType
  reason: string
}): Promise<LeaveRequest> {
  return apiFetch('/student/leave-requests', { method: 'POST', body: input })
}

export function cancelLeaveRequest(id: number): Promise<LeaveRequest> {
  return apiFetch(`/student/leave-requests/${id}/cancel`, { method: 'POST' })
}

export function getMyTimesheets(): Promise<Timesheet[]> {
  return apiFetch('/student/timesheets')
}

export function submitTimesheet(weekStart: string): Promise<Timesheet> {
  return apiFetch('/student/timesheets', { method: 'POST', body: { weekStart } })
}

export function getMyJournals(): Promise<WeeklyJournal[]> {
  return apiFetch('/student/journals')
}

export function submitJournal(weekStart: string, summary: string): Promise<WeeklyJournal> {
  return apiFetch('/student/journals', { method: 'POST', body: { weekStart, summary } })
}

export function getCompanyLeaveRequests(): Promise<LeaveRequest[]> {
  return apiFetch('/company/leave-requests')
}

export function reviewCompanyLeave(
  id: number,
  status: 'APPROVED' | 'REJECTED',
  notes?: string,
): Promise<LeaveRequest> {
  return apiFetch(`/company/leave-requests/${id}/review`, {
    method: 'POST',
    body: { status, notes },
  })
}

export function getCompanyTimesheets(): Promise<Timesheet[]> {
  return apiFetch('/company/timesheets')
}

export function getCompanyTimesheetDetail(id: number): Promise<TimesheetDetail> {
  return apiFetch(`/company/timesheets/${id}`)
}

export function reviewCompanyTimesheet(
  id: number,
  status: 'APPROVED' | 'REJECTED',
  notes?: string,
): Promise<Timesheet> {
  return apiFetch(`/company/timesheets/${id}/review`, {
    method: 'POST',
    body: { status, notes },
  })
}

export function correctAttendance(
  sessionId: number,
  input: {
    timeIn: string | null
    timeOut: string | null
    status: string
    remarks?: string
  },
): Promise<AttendanceSession> {
  return apiFetch(`/company/attendance/${sessionId}`, { method: 'PATCH', body: input })
}

export function getCompanyJournals(): Promise<WeeklyJournal[]> {
  return apiFetch('/company/journals')
}

export function reviewCompanyJournal(id: number, notes?: string): Promise<WeeklyJournal> {
  return apiFetch(`/company/journals/${id}/review`, { method: 'POST', body: { notes } })
}

export function getHolidays(termId: number): Promise<Holiday[]> {
  return apiFetch(`/coordinator/terms/${termId}/holidays`)
}

export function createHoliday(termId: number, date: string, name: string): Promise<Holiday> {
  return apiFetch(`/coordinator/terms/${termId}/holidays`, {
    method: 'POST',
    body: { date, name },
  })
}

export function deleteHoliday(termId: number, holidayId: number): Promise<void> {
  return apiFetch(`/coordinator/terms/${termId}/holidays/${holidayId}`, { method: 'DELETE' })
}
