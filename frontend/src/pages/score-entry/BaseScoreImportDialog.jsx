import { useState } from 'react'
import { toast } from 'sonner'

import FormDialog from '@/components/FormDialog'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Checkbox } from '@/components/ui/checkbox'
import { Field, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { api } from '@/lib/api'

export default function BaseScoreImportDialog({ selection, close, onImported }) {
  const [file, setFile] = useState(null)
  const [overwrite, setOverwrite] = useState(false)
  const [errors, setErrors] = useState([])

  async function upload() {
    const form = new FormData()
    form.append('file', file)
    setErrors([])
    try {
      const result = await api.post('/score-entry/base-scores/import', form, { params: { ...selection, overwrite } })
      onImported()
      toast.success(`Scores saved: ${result.saved}. Unchanged: ${result.unchanged}.`)
    } catch (error) {
      setErrors(error.data?.errors ?? [])
      throw error
    }
  }

  return (
    <FormDialog
      open
      onOpenChange={(open) => !open && close()}
      title="Import base scores"
      description="Use the template for this class and period. Enter scores from 0 to 100 with up to two decimal places. Leave scores blank to skip those students."
      submitLabel="Import scores"
      onSubmit={upload}
    >
      <Field>
        <FieldLabel htmlFor="base-score-workbook">Excel workbook</FieldLabel>
        <Input id="base-score-workbook" type="file" accept=".xlsx" required
          onChange={(event) => { setFile(event.target.files[0]); setErrors([]) }} />
      </Field>
      <Field orientation="horizontal">
        <Checkbox id="replace-scores" checked={overwrite} onCheckedChange={(checked) => setOverwrite(checked === true)} />
        <FieldLabel htmlFor="replace-scores">Replace different scores already saved for this period</FieldLabel>
      </Field>
      {errors.length > 0 && (
        <Alert variant="destructive" className="max-h-48 overflow-y-auto">
          <AlertDescription>
            <p>No scores were saved. Correct these rows and retry.</p>
            <ul className="list-disc space-y-1 pl-4">
              {errors.map(({ row, message }) => <li key={row}>Row {row} · {message}</li>)}
            </ul>
          </AlertDescription>
        </Alert>
      )}
    </FormDialog>
  )
}
