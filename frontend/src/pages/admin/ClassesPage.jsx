import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import ConfirmDialog from '@/components/ConfirmDialog'
import DataTableCard from '@/components/DataTableCard'
import FormDialog from '@/components/FormDialog'
import PageHeader from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Field, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { runAction } from '@/lib/notify'

const EMPTY = { name: '', majorId: '', gradeYear: String(new Date().getFullYear()) }

/** Admin: list, create, edit and delete classes. */
export default function ClassesPage() {
  const { data: classes, loading, error, reload } = useApi(() => api.get('/admin/classes'))
  const { data: majors } = useApi(() => api.get('/admin/majors'))
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(EMPTY)
  const [deleting, setDeleting] = useState(null)

  function openForm(clazz) {
    setEditing(clazz ?? {})
    setForm(clazz ? { name: clazz.name, majorId: String(clazz.majorId), gradeYear: String(clazz.gradeYear) } : EMPTY)
  }

  async function save() {
    const body = { name: form.name, majorId: Number(form.majorId) || null, gradeYear: Number(form.gradeYear) }
    if (editing.id) {
      await api.put(`/admin/classes/${editing.id}`, body)
    } else {
      await api.post('/admin/classes', body)
    }
    reload()
  }

  async function remove(clazz) {
    setDeleting(null)
    if (await runAction(() => api.delete(`/admin/classes/${clazz.id}`), 'Class deleted')) reload()
  }

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="Classes" description="A class with students cannot be deleted.">
        <Button onClick={() => openForm(null)}>
          <Plus data-icon="inline-start" />
          Add class
        </Button>
      </PageHeader>

      <DataTableCard
        columns={['Name', 'Major', 'Grade', 'Students', '']}
        items={classes}
        loading={loading}
        error={error}
        renderRow={(clazz) => (
          <TableRow key={clazz.id}>
            <TableCell className="font-medium">{clazz.name}</TableCell>
            <TableCell>{clazz.majorName}</TableCell>
            <TableCell>{clazz.gradeYear}</TableCell>
            <TableCell>{clazz.studentCount}</TableCell>
            <TableCell className="text-right">
              <Button variant="ghost" size="icon" aria-label={`Edit ${clazz.name}`} onClick={() => openForm(clazz)}>
                <Pencil />
              </Button>
              <Button variant="ghost" size="icon" aria-label={`Delete ${clazz.name}`} onClick={() => setDeleting(clazz)}>
                <Trash2 />
              </Button>
            </TableCell>
          </TableRow>
        )}
      />

      <FormDialog
        open={editing != null}
        onOpenChange={(open) => !open && setEditing(null)}
        title={editing?.id ? 'Edit class' : 'Add class'}
        onSubmit={save}
      >
        <Field>
          <FieldLabel htmlFor="class-name">Name</FieldLabel>
          <Input id="class-name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required maxLength={64} />
        </Field>
        <Field>
          <FieldLabel htmlFor="class-major">Major</FieldLabel>
          <Select value={form.majorId} onValueChange={(majorId) => setForm({ ...form, majorId })}>
            <SelectTrigger id="class-major" className="w-full">
              <SelectValue placeholder="Choose a major" />
            </SelectTrigger>
            <SelectContent>
              <SelectGroup>
                {majors?.map((major) => (
                  <SelectItem key={major.id} value={String(major.id)}>{major.name}</SelectItem>
                ))}
              </SelectGroup>
            </SelectContent>
          </Select>
        </Field>
        <Field>
          <FieldLabel htmlFor="class-grade">Enrolment year</FieldLabel>
          <Input id="class-grade" type="number" min={2000} max={2100} value={form.gradeYear}
            onChange={(e) => setForm({ ...form, gradeYear: e.target.value })} required />
        </Field>
      </FormDialog>

      <ConfirmDialog
        target={deleting}
        onClose={() => setDeleting(null)}
        title="Delete class?"
        description={`"${deleting?.name}" will be removed. This cannot be undone.`}
        onConfirm={remove}
      />
    </div>
  )
}
