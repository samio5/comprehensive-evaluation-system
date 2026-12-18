import { CheckCircle2, Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import ConfirmDialog from '@/components/ConfirmDialog'
import DataTableCard from '@/components/DataTableCard'
import FormDialog from '@/components/FormDialog'
import PageHeader from '@/components/PageHeader'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Field, FieldDescription, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { runAction } from '@/lib/notify'

const MODE_LABELS = { SUM: 'Sum', WEIGHTED: 'Weighted' }

/** Admin: evaluation periods, the active period and the score mode of each period. */
export default function PeriodsPage() {
  const { data: periods, loading, error, reload } = useApi(() => api.get('/admin/periods'))
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState({})
  const [deleting, setDeleting] = useState(null)

  function openForm(period) {
    setEditing(period ?? {})
    setForm(period
      ? { name: period.name, startDate: period.startDate, endDate: period.endDate, scoreMode: period.scoreMode }
      : { name: '', startDate: '', endDate: '', scoreMode: 'SUM' })
  }

  async function save() {
    if (editing.id) await api.put(`/admin/periods/${editing.id}`, form)
    else await api.post('/admin/periods', form)
    reload()
  }

  async function activate(period) {
    if (await runAction(() => api.put(`/admin/periods/${period.id}/activate`), `${period.name} is now active`)) reload()
  }

  async function remove(period) {
    setDeleting(null)
    if (await runAction(() => api.delete(`/admin/periods/${period.id}`), 'Period deleted')) reload()
  }

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="Periods" description="New applications go into the active period. Only one period is active at a time.">
        <Button onClick={() => openForm(null)}>
          <Plus data-icon="inline-start" />
          Add period
        </Button>
      </PageHeader>

      <DataTableCard
        columns={['Name', 'Start', 'End', 'Score mode', 'Status', '']}
        items={periods}
        loading={loading}
        error={error}
        renderRow={(p) => (
          <TableRow key={p.id}>
            <TableCell className="font-medium">{p.name}</TableCell>
            <TableCell>{p.startDate}</TableCell>
            <TableCell>{p.endDate}</TableCell>
            <TableCell>{MODE_LABELS[p.scoreMode]}</TableCell>
            <TableCell>{p.isActive === 1 ? <Badge variant="success">Active</Badge> : <Badge variant="outline">Inactive</Badge>}</TableCell>
            <TableCell className="text-right">
              {p.isActive !== 1 && (
                <Button variant="ghost" size="sm" onClick={() => activate(p)}>
                  <CheckCircle2 data-icon="inline-start" />
                  Activate
                </Button>
              )}
              <Button variant="ghost" size="icon" aria-label={`Edit ${p.name}`} onClick={() => openForm(p)}>
                <Pencil />
              </Button>
              <Button variant="ghost" size="icon" aria-label={`Delete ${p.name}`} onClick={() => setDeleting(p)}>
                <Trash2 />
              </Button>
            </TableCell>
          </TableRow>
        )}
      />

      <FormDialog
        open={editing != null}
        onOpenChange={(open) => !open && setEditing(null)}
        title={editing?.id ? 'Edit period' : 'Add period'}
        onSubmit={save}
      >
        <Field>
          <FieldLabel htmlFor="period-name">Name</FieldLabel>
          <Input id="period-name" placeholder="2026-2027 Academic Year" value={form.name ?? ''}
            onChange={(e) => setForm({ ...form, name: e.target.value })} required maxLength={64} />
        </Field>
        <div className="grid grid-cols-2 gap-4">
          <Field>
            <FieldLabel htmlFor="period-start">Start date</FieldLabel>
            <Input id="period-start" type="date" value={form.startDate ?? ''}
              onChange={(e) => setForm({ ...form, startDate: e.target.value })} required />
          </Field>
          <Field>
            <FieldLabel htmlFor="period-end">End date</FieldLabel>
            <Input id="period-end" type="date" value={form.endDate ?? ''} min={form.startDate}
              onChange={(e) => setForm({ ...form, endDate: e.target.value })} required />
          </Field>
        </div>
        <Field>
          <FieldLabel htmlFor="period-mode">Score mode</FieldLabel>
          <Select value={form.scoreMode} onValueChange={(scoreMode) => setForm({ ...form, scoreMode })}>
            <SelectTrigger id="period-mode" className="w-full"><SelectValue /></SelectTrigger>
            <SelectContent>
              <SelectGroup>
                {Object.entries(MODE_LABELS).map(([value, label]) => (
                  <SelectItem key={value} value={value}>{label}</SelectItem>
                ))}
              </SelectGroup>
            </SelectContent>
          </Select>
          <FieldDescription>Sum: base + capped bonuses − deductions. Weighted: category scores × weights.</FieldDescription>
        </Field>
      </FormDialog>

      <ConfirmDialog
        target={deleting}
        onClose={() => setDeleting(null)}
        title="Delete period?"
        description={`"${deleting?.name}" will be removed. Periods that hold applications or scores cannot be deleted.`}
        onConfirm={remove}
      />
    </div>
  )
}
