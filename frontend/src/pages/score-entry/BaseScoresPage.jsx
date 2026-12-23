import { Download, FileUp } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'

import DataTableCard from '@/components/DataTableCard'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'

import BaseScoreImportDialog from './BaseScoreImportDialog'
import ScoreEntryScope from './ScoreEntryScope'

function ScoreRoster({ selection }) {
  const { classId, periodId } = selection
  const { data, loading, error, reload } = useApi(() => api.get('/score-entry/base-scores', { params: selection }),
    [classId, periodId])
  const [draft, setDraft] = useState({})
  const [saving, setSaving] = useState(false)
  const [importing, setImporting] = useState(false)
  const [downloading, setDownloading] = useState(false)
  const pending = Object.keys(draft).length > 0

  function edit(row, value) {
    const next = { ...draft }
    if (value === String(row.academicScore ?? '')) delete next[row.studentId]
    else next[row.studentId] = value
    setDraft(next)
  }

  async function save(event) {
    event.preventDefault()
    setSaving(true)
    try {
      const items = Object.entries(draft).map(([studentId, academicScore]) => ({ studentId, academicScore }))
      await api.put('/score-entry/base-scores', { items }, { params: selection })
      setDraft({})
      reload()
      toast.success('Base scores saved')
    } catch (error) {
      toast.error(error.message)
    } finally {
      setSaving(false)
    }
  }

  async function download() {
    setDownloading(true)
    try {
      const blob = await api.get('/score-entry/base-scores/template', { params: selection, responseType: 'blob' })
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `base-scores-class-${classId}-period-${periodId}.xlsx`
      link.click()
      setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      toast.error(error.message)
    } finally {
      setDownloading(false)
    }
  }

  return (
    <>
      <form onSubmit={save} className="flex flex-col gap-4">
        <div className="flex flex-wrap justify-end gap-2">
          <Button type="button" variant="outline" disabled={downloading || loading || Boolean(error)} onClick={download}>
            <Download data-icon="inline-start" /> Template
          </Button>
          <Button type="button" variant="outline" disabled={pending || saving || loading || Boolean(error)}
            onClick={() => setImporting(true)}>
            <FileUp data-icon="inline-start" /> Import Excel
          </Button>
        </div>
        <DataTableCard
          columns={['Student no.', 'Name', 'Academic score', 'Status']}
          items={data}
          loading={loading}
          error={error}
          empty="This class has no students."
          renderRow={(row) => {
            const edited = Object.hasOwn(draft, row.studentId)
            return (
              <TableRow key={row.studentId}>
                <TableCell className="font-medium">{row.studentNumber}</TableCell>
                <TableCell>{row.name}</TableCell>
                <TableCell>
                  <Input type="number" inputMode="decimal" min="0" max="100" step="0.01" className="w-28"
                    aria-label={`Academic score for ${row.studentNumber}`}
                    value={draft[row.studentId] ?? row.academicScore ?? ''} required={edited}
                    disabled={saving || loading}
                    onChange={(event) => edit(row, event.target.value)} />
                </TableCell>
                <TableCell>
                  {edited ? <Badge variant="secondary">Unsaved</Badge>
                    : row.academicScore == null ? <Badge variant="outline">Missing</Badge>
                      : <Badge variant="success">Saved</Badge>}
                </TableCell>
              </TableRow>
            )
          }}
        />
        <div className="flex justify-end gap-2">
          {pending && <Button type="button" variant="outline" disabled={saving} onClick={() => setDraft({})}>Discard edits</Button>}
          <Button type="submit" disabled={!pending || saving || loading || Boolean(error)}>Save changes</Button>
        </div>
      </form>
      {importing && <BaseScoreImportDialog selection={selection} close={() => setImporting(false)} onImported={reload} />}
    </>
  )
}

export default function BaseScoresPage() {
  return (
    <ScoreEntryScope title="Base Scores" description="Enter academic scores from 0 to 100 for the selected class and period.">
      {(selection) => <ScoreRoster key={`${selection.classId}/${selection.periodId}`} selection={selection} />}
    </ScoreEntryScope>
  )
}
