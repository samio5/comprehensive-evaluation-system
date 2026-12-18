import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import ConfirmDialog from '@/components/ConfirmDialog'
import DataTableCard from '@/components/DataTableCard'
import FormDialog from '@/components/FormDialog'
import PageHeader from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Field, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatDateTime } from '@/lib/format'
import { runAction } from '@/lib/notify'

/** Admin: list, create, rename and delete majors. */
export default function MajorsPage() {
  const { data: majors, loading, error, reload } = useApi(() => api.get('/admin/majors'))
  const [editing, setEditing] = useState(null)
  const [name, setName] = useState('')
  const [deleting, setDeleting] = useState(null)

  function openForm(major) {
    setEditing(major ?? {})
    setName(major?.name ?? '')
  }

  async function save() {
    if (editing.id) {
      await api.put(`/admin/majors/${editing.id}`, { name })
    } else {
      await api.post('/admin/majors', { name })
    }
    reload()
  }

  async function remove(major) {
    setDeleting(null)
    if (await runAction(() => api.delete(`/admin/majors/${major.id}`), 'Major deleted')) reload()
  }

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="Majors" description="Programmes of study. A major with classes cannot be deleted.">
        <Button onClick={() => openForm(null)}>
          <Plus data-icon="inline-start" />
          Add major
        </Button>
      </PageHeader>

      <DataTableCard
        columns={['Name', 'Created', '']}
        items={majors}
        loading={loading}
        error={error}
        renderRow={(major) => (
          <TableRow key={major.id}>
            <TableCell className="font-medium">{major.name}</TableCell>
            <TableCell className="text-muted-foreground">{formatDateTime(major.createdAt)}</TableCell>
            <TableCell className="text-right">
              <Button variant="ghost" size="icon" aria-label={`Edit ${major.name}`} onClick={() => openForm(major)}>
                <Pencil />
              </Button>
              <Button variant="ghost" size="icon" aria-label={`Delete ${major.name}`} onClick={() => setDeleting(major)}>
                <Trash2 />
              </Button>
            </TableCell>
          </TableRow>
        )}
      />

      <FormDialog
        open={editing != null}
        onOpenChange={(open) => !open && setEditing(null)}
        title={editing?.id ? 'Edit major' : 'Add major'}
        onSubmit={save}
      >
        <Field>
          <FieldLabel htmlFor="major-name">Name</FieldLabel>
          <Input id="major-name" value={name} onChange={(e) => setName(e.target.value)} required maxLength={64} autoFocus />
        </Field>
      </FormDialog>

      <ConfirmDialog
        target={deleting}
        onClose={() => setDeleting(null)}
        title="Delete major?"
        description={`"${deleting?.name}" will be removed. This cannot be undone.`}
        onConfirm={remove}
      />
    </div>
  )
}
