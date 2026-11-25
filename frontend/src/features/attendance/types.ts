export type AttendanceStatus = 'PRESENT' | 'LATE' | 'ABSENT' | 'LEAVE' | 'HALF_DAY' | 'NOT_STARTED' | 'HOLIDAY'

export interface AttendanceDay {
  date: string
  timeIn: string | null
  timeOut: string | null
  status: AttendanceStatus
  minutesWorked: number | null
  remarks: string | null
}

export interface StudentAttendanceSummary {
  applicationId: number
  positionTitle: string
  companyName: string
  startDate: string
  requiredHours: number
  completedHours: number
  expectedDays: number
  presentDays: number
  lateDays: number
  absentDays: number
  leaveDays: number
  attendanceRate: number
  progressPercent: number
  todayStatus: AttendanceStatus
  todayTimeIn: string | null
  todayTimeOut: string | null
  canTimeIn: boolean
  canTimeOut: boolean
}

export interface StudentAttendance {
  summary: StudentAttendanceSummary
  recent: AttendanceDay[]
}

export interface CoordinatorAttendanceRow {
  applicationId: number
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  requiredHours: number
  completedHours: number
  progressPercent: number
  presentDays: number
  lateDays: number
  absentDays: number
  days: Record<string, AttendanceDay>
}

export interface CoordinatorAttendance {
  from: string
  to: string
  rows: CoordinatorAttendanceRow[]
}
