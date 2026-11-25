import {
  Activity,
  Award,
  BarChart3,
  Bell,
  BriefcaseBusiness,
  Building2,
  CalendarCheck,
  ClipboardCheck,
  Clock,
  FileText,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  MailWarning,
  MessagesSquare,
  Megaphone,
  ShieldCheck,
  UserRound,
  Users,
  type LucideIcon,
} from 'lucide-react'
import type { ReactNode } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { cn } from '@/shared/lib/cn'
import type { Role } from '@/shared/types/api'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'

interface NavItem {
  label: string
  icon: LucideIcon
  to?: string
}

const NAVIGATION: Record<Role, NavItem[]> = {
  STUDENT: [
    { label: 'Dashboard', icon: LayoutDashboard, to: '/student' },
    { label: 'Profile', icon: UserRound, to: '/student/profile' },
    { label: 'Opportunities', icon: BriefcaseBusiness, to: '/student/opportunities' },
    { label: 'My applications', icon: FileText, to: '/student/applications' },
    { label: 'Requirements', icon: ClipboardCheck, to: '/student/requirements' },
    { label: 'Attendance', icon: CalendarCheck, to: '/student/attendance' },
    { label: 'Self-evaluation', icon: ClipboardCheck, to: '/student/evaluations' },
    { label: 'Messages', icon: MessagesSquare, to: '/student/messages' },
    { label: 'Announcements', icon: Megaphone, to: '/student/announcements' },
    { label: 'Notifications', icon: Bell, to: '/student/notifications' },
    { label: 'Certificates', icon: Award, to: '/student/certificates' },
    { label: 'Security', icon: ShieldCheck, to: '/settings' },
  ],
  COMPANY: [
    { label: 'Dashboard', icon: LayoutDashboard, to: '/company' },
    { label: 'Company profile', icon: Building2, to: '/company/profile' },
    { label: 'Verification', icon: ShieldCheck, to: '/company/verification' },
    { label: 'Internship postings', icon: BriefcaseBusiness, to: '/company/postings' },
    { label: 'Applicants', icon: Users, to: '/company/applicants' },
    { label: 'OJT placements', icon: BriefcaseBusiness, to: '/company/placements' },
    { label: 'Supervisors', icon: UserRound, to: '/company/supervisors' },
    { label: 'Timesheets', icon: Clock, to: '/company/timesheets' },
    { label: 'Leave requests', icon: CalendarCheck, to: '/company/leave-requests' },
    { label: 'Journals', icon: FileText, to: '/company/journals' },
    { label: 'Evaluations', icon: ClipboardCheck, to: '/company/evaluations' },
    { label: 'Certificates', icon: Award, to: '/company/certificates' },
    { label: 'Messages', icon: MessagesSquare, to: '/company/messages' },
    { label: 'Announcements', icon: Megaphone, to: '/company/announcements' },
    { label: 'Notifications', icon: Bell, to: '/company/notifications' },
    { label: 'Security', icon: ShieldCheck, to: '/settings' },
  ],
  COORDINATOR: [
    { label: 'Dashboard', icon: LayoutDashboard, to: '/coordinator' },
    { label: 'Profile', icon: UserRound, to: '/coordinator/profile' },
    { label: 'Verification queue', icon: ShieldCheck, to: '/coordinator/verification' },
    { label: 'Students', icon: Users, to: '/coordinator/students' },
    { label: 'Companies', icon: Building2, to: '/coordinator/companies' },
    { label: 'Academic terms', icon: CalendarCheck, to: '/coordinator/terms' },
    { label: 'Progress monitoring', icon: BarChart3, to: '/coordinator/progress' },
    { label: 'Evaluation templates', icon: ClipboardCheck, to: '/coordinator/evaluation-templates' },
    { label: 'Certificate registry', icon: Award, to: '/coordinator/certificates' },
    { label: 'Audit log', icon: Activity, to: '/coordinator/audit' },
    { label: 'Announcements', icon: Megaphone, to: '/coordinator/announcements' },
    { label: 'Messages', icon: MessagesSquare, to: '/coordinator/messages' },
    { label: 'Notifications', icon: Bell, to: '/coordinator/notifications' },
    { label: 'Security', icon: ShieldCheck, to: '/settings' },
  ],
  ADMIN: [
    { label: 'Dashboard', icon: LayoutDashboard, to: '/coordinator' },
    { label: 'Security', icon: ShieldCheck, to: '/settings' },
  ],
}

function initials(firstName: string | null, lastName: string | null, email: string | null): string {
  const fromName = `${firstName?.[0] ?? ''}${lastName?.[0] ?? ''}`.trim()
  if (fromName) return fromName.toUpperCase()
  return (email?.[0] ?? 'U').toUpperCase()
}

export function PortalShell({
  title,
  description,
  children,
}: {
  title: string
  description: string
  children: ReactNode
}) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  if (!user) return null

  const items = NAVIGATION[user.role]
  const displayName =
    [user.firstName, user.lastName].filter(Boolean).join(' ') || user.email || 'Account'

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="flex min-h-screen bg-slate-100">
      <aside className="hidden w-64 shrink-0 flex-col bg-brand-800 text-white md:flex">
        <div className="flex items-center gap-3 border-b border-white/10 px-5 py-6">
          <span className="flex size-10 items-center justify-center rounded-lg bg-white/10 ring-1 ring-white/20">
            <GraduationCap className="size-5" aria-hidden="true" />
          </span>
          <div>
            <p className="text-[10px] font-semibold tracking-[0.2em] text-brand-100">CIT-U</p>
            <p className="text-sm font-semibold leading-tight">OJT System</p>
          </div>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-5" aria-label="Portal navigation">
          {items.map((item) => {
            const Icon = item.icon
            if (!item.to) {
              return (
                <div
                  key={item.label}
                  className="flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm text-white/45"
                  title="Available in a later phase"
                >
                  <Icon className="size-4 shrink-0" aria-hidden="true" />
                  <span className="flex-1">{item.label}</span>
                  <span className="rounded bg-white/10 px-1.5 py-0.5 text-[9px] font-bold uppercase tracking-wide text-white/60">
                    soon
                  </span>
                </div>
              )
            }

            return (
              <NavLink
                key={item.label}
                to={item.to}
                end
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
                    isActive
                      ? 'bg-white text-brand-800'
                      : 'text-white/85 hover:bg-white/10 hover:text-white',
                  )
                }
              >
                <Icon className="size-4 shrink-0" aria-hidden="true" />
                {item.label}
              </NavLink>
            )
          })}
        </nav>

        <div className="border-t border-white/10 p-4">
          <div className="flex items-center gap-3 rounded-lg bg-white/5 p-3">
            <span className="flex size-9 items-center justify-center rounded-full bg-gold-500 text-sm font-bold text-brand-900">
              {initials(user.firstName, user.lastName, user.email)}
            </span>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-semibold">{displayName}</p>
              <p className="truncate text-xs text-white/55">{user.role.toLowerCase()}</p>
            </div>
          </div>
          <Button
            variant="ghost"
            fullWidth
            className="mt-3 justify-start text-white/80 hover:bg-white/10 hover:text-white"
            onClick={handleLogout}
          >
            <LogOut className="size-4" aria-hidden="true" />
            Sign out
          </Button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between gap-4 border-b border-slate-200 bg-white px-5 py-4 sm:px-8">
          <div className="flex items-center gap-3 md:hidden">
            <span className="flex size-9 items-center justify-center rounded-lg bg-brand-800 text-white">
              <GraduationCap className="size-5" aria-hidden="true" />
            </span>
            <span className="text-sm font-semibold text-slate-900">CIT-U OJT</span>
          </div>

          <div className="hidden md:block">
            <p className="text-xs font-semibold uppercase tracking-[0.16em] text-slate-400">
              {user.role} portal
            </p>
            <p className="text-sm font-semibold text-slate-800">{displayName}</p>
          </div>

          <div className="flex items-center gap-3">
            <Badge tone={user.status === 'ACTIVE' ? 'success' : 'warning'}>
              {user.status.replaceAll('_', ' ')}
            </Badge>
            <Button variant="secondary" className="md:hidden" onClick={handleLogout}>
              Sign out
            </Button>
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 px-5 py-8 sm:px-8">
          {!user.emailVerified ? (
            <Alert tone="info" className="mb-6">
              <div className="flex flex-wrap items-center gap-2">
                <MailWarning className="size-4 shrink-0" aria-hidden="true" />
                <span>
                  Your email is not verified.{' '}
                  <Link to="/settings" className="font-semibold underline">
                    Verify it from Security
                  </Link>{' '}
                  so you can recover your account.
                </span>
              </div>
            </Alert>
          ) : null}

          <div className="mb-8">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
              {title}
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-relaxed text-slate-500">{description}</p>
          </div>
          {children}
        </main>
      </div>
    </div>
  )
}
