import { ArrowLeft, Pencil } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router-dom'

import { useAuth } from '@/auth/AuthContext'
import AttachmentList from '@/components/AttachmentList'
import PageHeader from '@/components/PageHeader'
import StatusBadge from '@/components/StatusBadge'
import { APPLICATION_REFRESH_MS, isEditable, STATUS_LABELS } from '@/lib/status'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatPoints } from '@/lib/format'

const ACTION_LABELS = {
  SUBMIT: 'Submitted',
  APPROVE: 'Approved',
  CONFIRM: 'Final approval',
  REJECT: 'Rejected',
  RETURN: 'Returned for changes',
}

const TIER_LABELS = {
  0: 'Student',
  1: 'Class representative',
  2: 'Advisor',
}

const WAITING = {
  PENDING_REP: 'Waiting for the class representative',
  PENDING_ADVISOR: 'Waiting for the advisor',
  RETURNED: 'Waiting for the student to resubmit',
  DRAFT: 'Not submitted yet',
}

function Row({ label, children }) {
  return (
    <div className="grid grid-cols-[8rem_1fr] gap-2 text-sm">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="min-w-0 break-words">{children}</dd>
    </div>
  )
}

/** One application with its proof files and review history (every role that may see it). */
export default function ApplicationDetailPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const refreshMs = ['STUDENT', 'CLASS_REP'].includes(user.role) ? APPLICATION_REFRESH_MS : 0
  const { data: app, error } = useApi(() => api.get(`/applications/${id}`), [id], refreshMs)

  if (error) {
    return <Alert variant="destructive"><AlertDescription>{error.message}</AlertDescription></Alert>
  }
  if (!app) {
    return <Skeleton className="h-96 w-full" />
  }

  const ownEditable = app.studentId === user.id && isEditable(app.status)

  return (
    <div className="flex flex-col gap-6">
      <div>
        <Button variant="ghost" size="sm" onClick={() => navigate(-1)}>
          <ArrowLeft data-icon="inline-start" />
          Back
        </Button>
      </div>
      <PageHeader title={app.title}>
        <StatusBadge status={app.status} />
        {ownEditable && (
          <Button asChild>
            <Link to={`/applications/${app.id}/edit`}>
              <Pencil data-icon="inline-start" />
              Edit
            </Link>
          </Button>
        )}
      </PageHeader>

      <div className="grid items-start gap-6 lg:grid-cols-[3fr_2fr]">
        <Card>
          <CardHeader><CardTitle>Details</CardTitle></CardHeader>
          <CardContent>
            <dl className="flex flex-col gap-3">
              <Row label="Student">{app.studentName}{app.className && ` (${app.className})`}</Row>
              <Row label="Period">{app.periodName}</Row>
              <Row label="Category">{app.categoryName} (max {formatPoints(app.categoryMaxPoints)})</Row>
              <Row label="Rule">{app.ruleName} (default {formatPoints(app.ruleDefaultPoints)})</Row>
              <Row label="Claimed">{formatPoints(app.claimedPoints)}</Row>
              <Row label="Final">{formatPoints(app.finalPoints)}</Row>
              <Row label="Description">{app.description || '–'}</Row>
              <Row label="Proof files"><AttachmentList files={app.attachments} /></Row>
            </dl>
          </CardContent>
        </Card>

        <Card>
          <CardHeader><CardTitle>Review history</CardTitle></CardHeader>
          <CardContent>
            <ol className="flex flex-col gap-4 border-l pl-4">
              {app.reviews.map((r) => (
                <li key={r.id} className="relative flex flex-col gap-1 text-sm">
                  <span className="absolute top-1.5 -left-[1.3rem] size-2 rounded-full bg-primary" />
                  <span className="font-medium">
                    {r.action === 'SUBMIT' && r.fromStatus === 'RETURNED' ? 'Resubmitted' : ACTION_LABELS[r.action]}
                  </span>
                  <span className="text-muted-foreground">
                    {TIER_LABELS[r.tier]} · Account #{r.reviewerId}
                    {r.reviewerName && ` · ${r.reviewerName}${r.reviewerNameRecorded ? '' : ' (current name)'}`}
                  </span>
                  <span className="text-muted-foreground">
                    <time dateTime={r.createdAt.replace(' ', 'T')}>{r.createdAt.replace('T', ' ')}</time>
                    {' · '}{STATUS_LABELS[r.fromStatus]} → {STATUS_LABELS[r.toStatus]}
                  </span>
                  {r.comment && <span className="whitespace-pre-wrap break-words text-muted-foreground">“{r.comment}”</span>}
                </li>
              ))}
              {WAITING[app.status] && (
                <li className="relative text-sm text-muted-foreground">
                  <span className="absolute top-1.5 -left-[1.3rem] size-2 rounded-full border bg-background" />
                  {WAITING[app.status]}
                </li>
              )}
            </ol>
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
