import { useState } from 'react'
import { toast } from 'sonner'

import AttachmentList from '@/components/AttachmentList'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatDateTime, formatPoints } from '@/lib/format'

export default function ReviewDialog({ item, advisor, onClose, onRefresh }) {
  const { data: application, error } = useApi(() => api.get(`/applications/${item.id}`), [item.id])
  const [comment, setComment] = useState('')
  const [points, setPoints] = useState('')
  const [saving, setSaving] = useState(false)
  const firstTier = application?.reviews.findLast((record) => record.tier === 1 && record.action === 'APPROVE')

  async function decide(event) {
    event.preventDefault()
    const action = event.nativeEvent.submitter.value
    if (['RETURN', 'REJECT'].includes(action) && !comment.trim()) {
      toast.error('Enter a comment before returning or rejecting this application.')
      return
    }
    setSaving(true)
    try {
      await api.post(`/review/${item.id}/decision`, {
        action,
        version: application.version,
        comment: comment.trim() || null,
        finalPoints: action === 'CONFIRM' && points !== '' ? points : null,
      })
      toast.success('Review decision saved')
      onRefresh()
    } catch (error) {
      toast.error(error.message)
      if ([403, 404, 409].includes(error.status)) onRefresh()
    } finally {
      setSaving(false)
    }
  }

  return (
    <Dialog open onOpenChange={(open) => !open && !saving && onClose()}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{item.title}</DialogTitle>
          <DialogDescription>{item.studentName} · {item.className}</DialogDescription>
        </DialogHeader>
        {error && (
          <>
            <Alert variant="destructive"><AlertDescription>{error.message}</AlertDescription></Alert>
            <Button variant="outline" onClick={onRefresh}>Refresh queue</Button>
          </>
        )}
        {!error && !application && <Skeleton className="h-32 w-full" />}
        {application && (
          <form onSubmit={decide} className="flex flex-col gap-4">
            <dl className="grid grid-cols-[7rem_1fr] gap-2 text-sm">
              <dt className="text-muted-foreground">Period</dt><dd>{application.periodName}</dd>
              <dt className="text-muted-foreground">Category</dt><dd>{application.categoryName}</dd>
              <dt className="text-muted-foreground">Rule</dt><dd>{application.ruleName}</dd>
              <dt className="text-muted-foreground">Claimed points</dt><dd>{formatPoints(application.claimedPoints)}</dd>
            </dl>
            {application.description && <p className="whitespace-pre-wrap text-sm">{application.description}</p>}
            <div className="flex flex-col gap-2">
              <p className="text-sm font-medium">Proof files</p>
              <AttachmentList files={application.attachments} />
            </div>
            {advisor && (
              <>
                <div className="rounded-md border p-3 text-sm">
                  <p className="font-medium">First-tier decision</p>
                  {firstTier ? (
                    <>
                      <p>{firstTier.reviewerName} approved · {formatDateTime(firstTier.createdAt)}</p>
                      {firstTier.comment && <p className="whitespace-pre-wrap">{firstTier.comment}</p>}
                    </>
                  ) : <p className="text-muted-foreground">No first-tier entry recorded.</p>}
                </div>
                <div className="flex flex-col gap-2">
                  <Label htmlFor="review-points">Final points</Label>
                  <Input id="review-points" type="number" min="0" max={application.categoryMaxPoints} step="0.01"
                    placeholder={formatPoints(Math.min(application.claimedPoints, application.categoryMaxPoints))}
                    value={points} onChange={(event) => setPoints(event.target.value)}
                    aria-describedby="review-points-help" />
                  <p id="review-points-help" className="text-sm text-muted-foreground">
                    Leave blank to use the claim up to the category maximum of {formatPoints(application.categoryMaxPoints)}.
                  </p>
                </div>
              </>
            )}
            <div className="flex flex-col gap-2">
              <Label htmlFor="review-comment">Comment</Label>
              <Textarea id="review-comment" value={comment} maxLength={500}
                onChange={(event) => setComment(event.target.value)} aria-describedby="review-comment-help" />
              <p id="review-comment-help" className="text-sm text-muted-foreground">Required for return or rejection.</p>
            </div>
            <DialogFooter>
              <Button type="submit" value={advisor ? 'CONFIRM' : 'APPROVE'} disabled={saving}>
                {advisor ? 'Confirm' : 'Approve'}
              </Button>
              <Button type="submit" formNoValidate value="RETURN" variant="outline" disabled={saving}>Return</Button>
              <Button type="submit" formNoValidate value="REJECT" variant="destructive" disabled={saving}>Reject</Button>
            </DialogFooter>
          </form>
        )}
      </DialogContent>
    </Dialog>
  )
}
