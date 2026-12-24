import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import ConfirmDialog from '@/components/ConfirmDialog'
import DataTableCard from '@/components/DataTableCard'
import FormDialog from '@/components/FormDialog'
import PageHeader from '@/components/PageHeader'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Field, FieldDescription, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatPoints } from '@/lib/format'
import { runAction } from '@/lib/notify'
import { cn } from '@/lib/utils'

const TYPE_LABELS = { BASE: 'Base', BONUS: 'Bonus', DEDUCTION: 'Deduction' }

/** Admin: evaluation categories (left) and the scoring rules of the selected category (right). */
export default function CategoriesPage() {
  const categories = useApi(() => api.get('/admin/categories'))
  const [selectedId, setSelectedId] = useState(null)
  const selected = categories.data?.find((c) => c.id === selectedId) ?? categories.data?.[0]
  const rules = useApi(() => (selected ? api.get('/admin/rules', { params: { categoryId: selected.id } }) : Promise.resolve([])), [selected?.id])

  const [dialog, setDialog] = useState(null) // { kind: 'category' | 'rule', item }
  const [form, setForm] = useState({})
  const [deleting, setDeleting] = useState(null) // { kind, item }

  function openCategory(item) {
    setDialog({ kind: 'category', item: item ?? {} })
    setForm(item
      ? { name: item.name, type: item.type, weight: String(item.weight), maxPoints: String(item.maxPoints), sortOrder: String(item.sortOrder), enabled: item.enabled }
      : { name: '', type: 'BONUS', weight: '0.1', maxPoints: '10', sortOrder: '10', enabled: 1 })
  }

  function openRule(item) {
    setDialog({ kind: 'rule', item: item ?? {} })
    setForm(item
      ? { name: item.name, defaultPoints: String(item.defaultPoints), enabled: item.enabled }
      : { name: '', defaultPoints: '1', enabled: 1 })
  }

  async function save() {
    const { kind, item } = dialog
    if (kind === 'category') {
      const body = { ...form, weight: Number(form.weight), maxPoints: Number(form.maxPoints), sortOrder: Number(form.sortOrder) }
      if (item.id) await api.put(`/admin/categories/${item.id}`, body)
      else await api.post('/admin/categories', body)
      categories.reload()
    } else {
      const body = { ...form, categoryId: selected.id, defaultPoints: Number(form.defaultPoints) }
      if (item.id) await api.put(`/admin/rules/${item.id}`, body)
      else await api.post('/admin/rules', body)
      rules.reload()
    }
  }

  async function remove({ kind, item }) {
    setDeleting(null)
    const url = kind === 'category' ? `/admin/categories/${item.id}` : `/admin/rules/${item.id}`
    if (await runAction(() => api.delete(url), `${kind === 'category' ? 'Category' : 'Rule'} deleted`)) {
      if (kind === 'category') {
        setSelectedId(null)
        categories.reload()
      } else {
        rules.reload()
      }
    }
  }

  const enabledBadge = (enabled) =>
    enabled === 1 ? null : <Badge variant="outline">Disabled</Badge>

  return (
    <div className="flex flex-col gap-6">
      <PageHeader
        title="Categories & Rules"
        description="Weights are used only in weighted score mode. Used categories and rules can be disabled but not deleted."
      />

      <div className="grid gap-6 xl:grid-cols-2">
        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <h2 className="font-medium">Categories</h2>
            <Button size="sm" onClick={() => openCategory(null)}>
              <Plus data-icon="inline-start" />
              Add category
            </Button>
          </div>
          <DataTableCard
            columns={['Name', 'Type', 'Weight', 'Max', '']}
            items={categories.data}
            loading={categories.loading}
            error={categories.error}
            renderRow={(c) => (
              <TableRow key={c.id} data-state={c.id === selected?.id ? 'selected' : undefined}
                className="cursor-pointer" onClick={() => setSelectedId(c.id)}>
                <TableCell className="font-medium">
                  <div className="flex items-center gap-2">{c.name}{enabledBadge(c.enabled)}</div>
                </TableCell>
                <TableCell><Badge variant="secondary">{TYPE_LABELS[c.type]}</Badge></TableCell>
                <TableCell>{formatPoints(c.weight)}</TableCell>
                <TableCell>{formatPoints(c.maxPoints)}</TableCell>
                <TableCell className="text-right" onClick={(e) => e.stopPropagation()}>
                  <Button variant="ghost" size="icon" aria-label={`Edit ${c.name}`} onClick={() => openCategory(c)}>
                    <Pencil />
                  </Button>
                  <Button variant="ghost" size="icon" aria-label={`Delete ${c.name}`} onClick={() => setDeleting({ kind: 'category', item: c })}>
                    <Trash2 />
                  </Button>
                </TableCell>
              </TableRow>
            )}
          />
        </div>

        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <h2 className={cn('font-medium', !selected && 'text-muted-foreground')}>
              Rules in {selected ? `"${selected.name}"` : '…'}
            </h2>
            <Button size="sm" onClick={() => openRule(null)} disabled={!selected}>
              <Plus data-icon="inline-start" />
              Add rule
            </Button>
          </div>
          <DataTableCard
            columns={['Rule', 'Default points', '']}
            items={rules.data}
            loading={rules.loading}
            error={rules.error}
            empty="This category has no rules."
            renderRow={(r) => (
              <TableRow key={r.id}>
                <TableCell className="font-medium">
                  <div className="flex items-center gap-2">{r.name}{enabledBadge(r.enabled)}</div>
                </TableCell>
                <TableCell>{formatPoints(r.defaultPoints)}</TableCell>
                <TableCell className="text-right">
                  <Button variant="ghost" size="icon" aria-label={`Edit ${r.name}`} onClick={() => openRule(r)}>
                    <Pencil />
                  </Button>
                  <Button variant="ghost" size="icon" aria-label={`Delete ${r.name}`} onClick={() => setDeleting({ kind: 'rule', item: r })}>
                    <Trash2 />
                  </Button>
                </TableCell>
              </TableRow>
            )}
          />
        </div>
      </div>

      <FormDialog
        open={dialog != null}
        onOpenChange={(open) => !open && setDialog(null)}
        title={dialog ? `${dialog.item.id ? 'Edit' : 'Add'} ${dialog.kind}` : ''}
        description={dialog?.kind === 'rule' ? `In category "${selected?.name}". Default points must not exceed the category maximum.` : undefined}
        onSubmit={save}
      >
        <Field>
          <FieldLabel htmlFor="cat-name">Name</FieldLabel>
          <Input id="cat-name" value={form.name ?? ''} onChange={(e) => setForm({ ...form, name: e.target.value })}
            required maxLength={dialog?.kind === 'rule' ? 128 : 64} />
        </Field>
        {dialog?.kind === 'category' && (
          <>
            <Field>
              <FieldLabel htmlFor="cat-type">Type</FieldLabel>
              <Select value={form.type} onValueChange={(type) => setForm({ ...form, type })}>
                <SelectTrigger id="cat-type" className="w-full"><SelectValue /></SelectTrigger>
                <SelectContent>
                  <SelectGroup>
                    {Object.entries(TYPE_LABELS).map(([value, label]) => (
                      <SelectItem key={value} value={value}>{label}</SelectItem>
                    ))}
                  </SelectGroup>
                </SelectContent>
              </Select>
            </Field>
            <div className="grid grid-cols-3 gap-4">
              <Field>
                <FieldLabel htmlFor="cat-weight">Weight</FieldLabel>
                <Input id="cat-weight" type="number" step="0.01" min={0} max={1} value={form.weight}
                  onChange={(e) => setForm({ ...form, weight: e.target.value })} required />
              </Field>
              <Field>
                <FieldLabel htmlFor="cat-max">Max points</FieldLabel>
                <Input id="cat-max" type="number" step="0.01" min={0} max={1000} value={form.maxPoints}
                  onChange={(e) => setForm({ ...form, maxPoints: e.target.value })} required />
              </Field>
              <Field>
                <FieldLabel htmlFor="cat-order">Order</FieldLabel>
                <Input id="cat-order" type="number" min={0} max={999} value={form.sortOrder}
                  onChange={(e) => setForm({ ...form, sortOrder: e.target.value })} required />
              </Field>
            </div>
            <FieldDescription>Weight is between 0 and 1. Max points is the cap per student and period.</FieldDescription>
          </>
        )}
        {dialog?.kind === 'rule' && (
          <Field>
            <FieldLabel htmlFor="rule-points">Default points</FieldLabel>
            <Input id="rule-points" type="number" step="0.5" min={0} value={form.defaultPoints}
              onChange={(e) => setForm({ ...form, defaultPoints: e.target.value })} required />
          </Field>
        )}
        <div className="flex items-center gap-2">
          <Checkbox id="cat-enabled" checked={form.enabled === 1}
            onCheckedChange={(checked) => setForm({ ...form, enabled: checked ? 1 : 0 })} />
          <Label htmlFor="cat-enabled">Enabled</Label>
        </div>
      </FormDialog>

      <ConfirmDialog
        target={deleting}
        onClose={() => setDeleting(null)}
        title={`Delete ${deleting?.kind}?`}
        description={`"${deleting?.item.name}" will be removed. This cannot be undone.`}
        onConfirm={remove}
      />
    </div>
  )
}
