import { Badge } from '@/components/ui/badge'
import { STATUS_LABELS } from '@/lib/status'

/** Badge colours from the wireframes: draft grey, pending blue, returned amber, rejected red, approved green. */
const VARIANTS = {
  DRAFT: 'secondary',
  PENDING_REP: 'info',
  PENDING_ADVISOR: 'info',
  APPROVED: 'success',
  REJECTED: 'destructive',
  RETURNED: 'warning',
}

export default function StatusBadge({ status }) {
  return <Badge variant={VARIANTS[status]}>{STATUS_LABELS[status]}</Badge>
}
