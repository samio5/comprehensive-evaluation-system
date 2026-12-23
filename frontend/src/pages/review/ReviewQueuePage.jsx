import { useState } from 'react'
import { toast } from 'sonner'

import { useAuth } from '@/auth/AuthContext'
import ConfirmDialog from '@/components/ConfirmDialog'
import DataTableCard from '@/components/DataTableCard'
import PageHeader from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatPoints } from '@/lib/format'
import ReviewDialog from './ReviewDialog'

const ALL = 'all'
const COLUMNS = ['Student', 'Application', 'Category', 'Claimed points']

export default function ReviewQueuePage() {
  const { user } = useAuth()
  const advisor = user.role === 'ADVISOR'
  const [classFilter, setClassFilter] = useState(ALL)
  const [selected, setSelected] = useState({})
  const [reviewing, setReviewing] = useState(null)
  const [batch, setBatch] = useState(null)
  const [saving, setSaving] = useState(false)
  const { data, loading, error, reload } = useApi(() => api.get('/review', {
    params: { classId: classFilter === ALL ? undefined : classFilter },
  }), [classFilter])
  const chosen = (data?.applications ?? []).filter((item) => selected[item.id]?.version === item.version)

  function refresh() {
    setReviewing(null)
    setSelected({})
    reload()
  }

  function selectItem(item, checked) {
    setSelected((previous) => ({
      ...previous,
      [item.id]: checked ? { version: item.version, finalPoints: '' } : null,
    }))
  }

  async function confirmBatch(items) {
    setBatch(null)
    setSaving(true)
    try {
      await api.post('/review/batch-confirm', {
        items: items.map(({ id, version }) => ({
          applicationId: id,
          version,
          finalPoints: selected[id].finalPoints || null,
        })),
      })
      toast.success(`Confirmed ${items.length} applications`)
      refresh()
    } catch (error) {
      const number = error.message.match(/^Batch item (\d+):/)?.[1]
      const index = error.message.match(/^items\[(\d+)\]/)?.[1]
      const failed = number ? items[Number(number) - 1] : items[index]
      toast.error(failed ? `${failed.title} · ${error.message}` : error.message)
      if ([403, 409].includes(error.status)) refresh()
    } finally {
      setSaving(false)
    }
  }

  const columns = advisor ? ['Select', ...COLUMNS, 'Final points', ''] : [...COLUMNS, '']

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="Review Queue" description={advisor ? undefined : data?.classes[0]?.name}>
        {advisor && (
          <Button disabled={saving || loading || !chosen.length} onClick={() => setBatch(chosen)}>
            Confirm selected ({chosen.length})
          </Button>
        )}
      </PageHeader>
      {advisor && (
        <Select value={classFilter} disabled={saving} onValueChange={(value) => {
          setClassFilter(value)
          setSelected({})
        }}>
          <SelectTrigger className="w-64" aria-label="Class"><SelectValue /></SelectTrigger>
          <SelectContent>
            <SelectGroup>
              <SelectItem value={ALL}>All assigned classes</SelectItem>
              {data?.classes.map((clazz) => (
                <SelectItem key={clazz.id} value={String(clazz.id)}>{clazz.name}</SelectItem>
              ))}
            </SelectGroup>
          </SelectContent>
        </Select>
      )}
      <DataTableCard columns={columns} items={data?.applications} loading={loading} error={error}
        empty="No applications are waiting for your review." renderRow={(item) => {
          const selection = selected[item.id]?.version === item.version ? selected[item.id] : null
          return (
            <TableRow key={item.id}>
              {advisor && (
                <TableCell>
                  <Checkbox checked={!!selection} onCheckedChange={(checked) => selectItem(item, checked)}
                    disabled={saving || loading} aria-label={`Select ${item.title}`} />
                </TableCell>
              )}
              <TableCell>
                <div>{item.studentName}</div>
                {advisor && <div className="text-xs text-muted-foreground">{item.className}</div>}
              </TableCell>
              <TableCell className="max-w-72 whitespace-normal font-medium">{item.title}</TableCell>
              <TableCell>{item.categoryName}</TableCell>
              <TableCell>{formatPoints(item.claimedPoints)}</TableCell>
              {advisor && (
                <TableCell>
                  <Input className="w-24" type="number" min="0" step="0.01"
                    aria-label={`Final points for ${item.title}`} placeholder={formatPoints(item.claimedPoints)}
                    value={selection?.finalPoints ?? ''} disabled={!selection || saving || loading}
                    onChange={(event) => {
                      const finalPoints = event.target.value
                      setSelected((previous) => ({ ...previous, [item.id]: { ...selection, finalPoints } }))
                    }} />
                </TableCell>
              )}
              <TableCell className="text-right">
                <Button variant="outline" size="sm" disabled={saving || loading} onClick={() => setReviewing(item)}>
                  Review
                </Button>
              </TableCell>
            </TableRow>
          )
        }} />
      {reviewing && <ReviewDialog key={reviewing.id} item={reviewing} advisor={advisor}
        onClose={() => setReviewing(null)} onRefresh={refresh} />}
      <ConfirmDialog target={batch} onClose={() => setBatch(null)} title="Confirm selected applications?"
        description={`Approve ${batch?.length ?? 0} applications together. Blank final points use the claim up to the category maximum.`}
        confirmLabel="Confirm batch" destructive={false} onConfirm={confirmBatch} />
    </div>
  )
}
