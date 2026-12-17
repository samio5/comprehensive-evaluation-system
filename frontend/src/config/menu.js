import {
  BarChart3,
  BookOpen,
  CalendarRange,
  ClipboardCheck,
  FileDown,
  FilePlus2,
  FileText,
  GraduationCap,
  LayoutDashboard,
  ListOrdered,
  MinusCircle,
  School,
  Settings2,
  Trophy,
  Users,
} from 'lucide-react'

/** Display names of the four roles. */
export const ROLE_LABELS = {
  STUDENT: 'Student',
  CLASS_REP: 'Class Representative',
  ADVISOR: 'Advisor',
  ADMIN: 'Administrator',
}

const ALL = ['STUDENT', 'CLASS_REP', 'ADVISOR', 'ADMIN']
const STUDENTS = ['STUDENT', 'CLASS_REP']
const STAFF = ['ADVISOR', 'ADMIN']

/**
 * Every page of the app with the roles that may open it (wireframes, section 0).
 * The sidebar and the routes are both built from this list.
 */
export const MENU = [
  { path: '/', label: 'Dashboard', icon: LayoutDashboard, roles: ALL,
    description: 'Overview of your evaluation.' },
  { path: '/applications', label: 'My Applications', icon: FileText, roles: STUDENTS,
    description: 'Your bonus-point applications and their review status.' },
  { path: '/applications/new', label: 'New Application', icon: FilePlus2, roles: STUDENTS,
    description: 'Apply for bonus points with supporting files.' },
  { path: '/my-score', label: 'My Score', icon: Trophy, roles: STUDENTS,
    description: 'Your total score with an itemized breakdown.' },
  { path: '/ranking', label: 'Class Ranking', icon: ListOrdered, roles: STUDENTS,
    description: 'The ranking of your class.' },
  { path: '/review', label: 'Review Queue', icon: ClipboardCheck, roles: ['CLASS_REP', 'ADVISOR'],
    description: 'Applications waiting for your review.' },
  { path: '/admin/majors', label: 'Majors', icon: GraduationCap, roles: ['ADMIN'],
    description: 'Create and edit majors.' },
  { path: '/admin/classes', label: 'Classes', icon: School, roles: ['ADMIN'],
    description: 'Create and edit classes.' },
  { path: '/admin/users', label: 'Users', icon: Users, roles: ['ADMIN'],
    description: 'User accounts, roles and advisor class assignments.' },
  { path: '/admin/categories', label: 'Categories & Rules', icon: Settings2, roles: ['ADMIN'],
    description: 'Evaluation categories, weights and scoring rules.' },
  { path: '/admin/periods', label: 'Periods', icon: CalendarRange, roles: ['ADMIN'],
    description: 'Evaluation periods and the score mode.' },
  { path: '/base-scores', label: 'Base Scores', icon: BookOpen, roles: STAFF,
    description: 'Enter or import base academic scores.' },
  { path: '/deductions', label: 'Deductions', icon: MinusCircle, roles: STAFF,
    description: 'Record disciplinary deductions.' },
  { path: '/rankings', label: 'Rankings', icon: ListOrdered, roles: STAFF,
    description: 'Rankings by class and by major.' },
  { path: '/statistics', label: 'Statistics', icon: BarChart3, roles: STAFF,
    description: 'Charts of scores and review progress.' },
  { path: '/export', label: 'Export', icon: FileDown, roles: STAFF,
    description: 'Download ranking sheets and student reports as Excel.' },
]

/** The menu items one role may see. */
export function menuFor(role) {
  return MENU.filter((item) => item.roles.includes(role))
}
