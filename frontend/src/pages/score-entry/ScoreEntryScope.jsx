import { useState } from 'react'

import PageHeader from '@/components/PageHeader'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Field, FieldLabel } from '@/components/ui/field'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'

function ScopeSelect({ id, label, value, options, onChange }) {
  return (
    <Field>
      <FieldLabel htmlFor={id}>{label}</FieldLabel>
      <Select value={value} onValueChange={onChange} disabled={options.length === 0}>
        <SelectTrigger id={id} className="w-full"><SelectValue placeholder={`Select a ${label.toLowerCase()}`} /></SelectTrigger>
        <SelectContent>
          {options.map((option) => (
            <SelectItem key={option.id} value={String(option.id)}>{option.name}</SelectItem>
          ))}
        </SelectContent>
      </Select>
    </Field>
  )
}

export default function ScoreEntryScope({ title, description, children }) {
  const [selectedClass, setSelectedClass] = useState(null)
  const [selectedPeriod, setSelectedPeriod] = useState(null)
  const { data, loading, error } = useApi(async () => {
    const [classes, catalog] = await Promise.all([api.get('/score-entry/classes'), api.get('/catalog')])
    return { classes, ...catalog }
  })
  const classes = data?.classes ?? []
  const periods = data?.periods ?? []
  const classId = selectedClass ?? String(classes[0]?.id ?? '')
  const periodId = selectedPeriod ?? String(data?.activePeriod?.id ?? periods[0]?.id ?? '')
  const empty = data && (!classId ? 'No classes are available to your account.' : !periodId ? 'No evaluation periods exist.' : '')

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title={title} description={description} />
      <div className="grid gap-4 sm:max-w-3xl sm:grid-cols-2">
        <ScopeSelect id="score-class" label="Class" value={classId} options={classes} onChange={setSelectedClass} />
        <ScopeSelect id="score-period" label="Period" value={periodId} options={periods} onChange={setSelectedPeriod} />
      </div>
      {loading && <p role="status" className="text-sm text-muted-foreground">Loading classes and periods…</p>}
      {(error || empty) && (
        <Alert variant={error ? 'destructive' : 'default'}><AlertDescription>{error?.message ?? empty}</AlertDescription></Alert>
      )}
      {classId && periodId && children({ classId, periodId }, data)}
    </div>
  )
}
