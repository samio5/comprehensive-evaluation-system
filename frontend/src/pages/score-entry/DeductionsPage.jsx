import { Plus } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'

import DataTableCard from '@/components/DataTableCard'
import FormDialog from '@/components/FormDialog'
import { Button } from '@/components/ui/button'
import { Field, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { Textarea } from '@/components/ui/textarea'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatDateTime } from '@/lib/format'

import ScoreEntryScope from './ScoreEntryScope'

function DeductionForm({ students, categories, save, close }) {
  const [studentId, setStudentId] = useState('')
  const [categoryId, setCategoryId] = useState(categories.length === 1 ? String(categories[0].id) : '')
  const [points, setPoints] = useState('')
  const [reason, setReason] = useState('')

  async function submit() {
    if (!studentId || !categoryId) throw new Error('Choose a student and a deduction category.')
    if (!reason.trim()) throw new Error('Enter a reason for the deduction.')
    await save({ studentId, categoryId, points, reason })
  }

  return (
    <FormDialog open onOpenChange={(open) => !open && close()} title="Add deduction"
      description="The deduction is recorded in the selected period." onSubmit={submit} submitLabel="Record deduction">
      <Field>
        <FieldLabel htmlFor="deduction-student">Student</FieldLabel>
        <Select value={studentId} onValueChange={setStudentId}>
          <SelectTrigger id="deduction-student" className="w-full"><SelectValue placeholder="Select a student" /></SelectTrigger>
          <SelectContent>
            {students.map((student) => (
              <SelectItem key={student.studentId} value={String(student.studentId)}>
                {student.studentNumber} · {student.name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </Field>
      <Field>
        <FieldLabel htmlFor="deduction-category">Category</FieldLabel>
        <Select value={categoryId} onValueChange={setCategoryId}>
          <SelectTrigger id="deduction-category" className="w-full"><SelectValue placeholder="Select a category" /></SelectTrigger>
          <SelectContent>
            {categories.map((category) => (
              <SelectItem key={category.id} value={String(category.id)}>{category.name}</SelectItem>
            ))}
          </SelectContent>
        </Select>
      </Field>
      <Field>
        <FieldLabel htmlFor="deduction-points">Points</FieldLabel>
        <Input id="deduction-points" type="number" inputMode="decimal" min="0.01" max="9999.99" step="0.01" required
          value={points} onChange={(event) => setPoints(event.target.value)} />
      </Field>
      <Field>
        <FieldLabel htmlFor="deduction-reason">Reason</FieldLabel>
        <Textarea id="deduction-reason" maxLength={255} required value={reason}
          onChange={(event) => setReason(event.target.value)} />
      </Field>
    </FormDialog>
  )
}

function DeductionList({ selection, categories }) {
  const { classId, periodId } = selection
  const { data, loading, error, reload } = useApi(async () => {
    const [students, deductions] = await Promise.all([
      api.get('/score-entry/base-scores', { params: selection }),
      api.get('/score-entry/deductions', { params: selection }),
    ])
    return { students, deductions }
  }, [classId, periodId])
  const [adding, setAdding] = useState(false)

  async function save(request) {
    await api.post('/score-entry/deductions', request, { params: selection })
    reload()
    toast.success('Deduction recorded')
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-end gap-2">
        {categories.length === 0 && <p className="text-sm text-muted-foreground">No deduction categories are enabled.</p>}
        <Button disabled={loading || !data?.students.length || categories.length === 0} onClick={() => setAdding(true)}>
          <Plus data-icon="inline-start" /> Add deduction
        </Button>
      </div>
      <DataTableCard
        columns={['Student', 'Category', 'Points', 'Reason', 'Recorded by', 'Recorded at']}
        items={data?.deductions}
        loading={loading}
        error={error}
        empty="No deductions for this class and period."
        renderRow={(record) => (
          <TableRow key={record.id}>
            <TableCell>
              <div className="font-medium">{record.studentName}</div>
              <div className="text-sm text-muted-foreground">{record.studentNumber}</div>
            </TableCell>
            <TableCell>{record.categoryName}</TableCell>
            <TableCell>{record.points}</TableCell>
            <TableCell className="max-w-80 whitespace-normal break-words">{record.reason}</TableCell>
            <TableCell>{record.enteredByName}</TableCell>
            <TableCell>{formatDateTime(record.createdAt)}</TableCell>
          </TableRow>
        )}
      />
      {adding && <DeductionForm students={data.students} categories={categories} save={save} close={() => setAdding(false)} />}
    </div>
  )
}

export default function DeductionsPage() {
  return (
    <ScoreEntryScope title="Deductions" description="Record and review disciplinary deductions by class and period.">
      {(selection, catalog) => (
        <DeductionList key={`${selection.classId}/${selection.periodId}`} selection={selection}
          categories={catalog.categories.filter((category) => category.type === 'DEDUCTION')} />
      )}
    </ScoreEntryScope>
  )
}
