import { useState } from 'react'
import { Link } from 'react-router-dom'

import { useAuth } from '@/auth/AuthContext'
import DataTableCard from '@/components/DataTableCard'
import PageHeader from '@/components/PageHeader'
import ScopeSelect from '@/components/ScopeSelect'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { runAction } from '@/lib/notify'

const SCOPES = [{ id: 'class', name: 'Class' }, { id: 'major', name: 'Major' }]
const COLUMNS = ['Rank', 'Student', 'Class', 'Base', 'Bonus', 'Deduction', 'Total']

export default function RankingsPage() {
  const { user } = useAuth()
  const staff = user.role === 'ADVISOR' || user.role === 'ADMIN'
  const [period, setPeriod] = useState('')
  const [scope, setScope] = useState('class')
  const [selectedClass, setSelectedClass] = useState('')
  const [selectedMajor, setSelectedMajor] = useState('')
  const [calculating, setCalculating] = useState(false)
  const options = useApi(() => api.get('/score-results/options'))
  const classes = options.data?.classes ?? []
  const periods = options.data?.periods ?? []
  const majors = Array.from(new Map(classes.map(({ majorId, majorName }) =>
    [majorId, { id: majorId, name: majorName }])).values())
  const periodId = period || String(options.data?.activePeriodId ?? periods[0]?.id ?? '')
  const byMajor = scope === 'major'
  const selection = byMajor ? selectedMajor || majors[0]?.id : selectedClass || classes[0]?.id
  const ready = Boolean(periodId && selection)
  const params = { periodId, [byMajor ? 'majorId' : 'classId']: selection }
  const rankings = useApi(() => ready ? api.get('/score-results/rankings', { params }) : null,
    [periodId, scope, selection])

  async function recalculate() {
    setCalculating(true)
    try {
      if (await runAction(() => api.post('/score-results/recalculate', params), 'Scores recalculated.')) {
        rankings.reload()
      }
    } finally {
      setCalculating(false)
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title={staff ? 'Rankings' : 'Class Ranking'}
        description={staff ? 'Review calculated results by class or major.' : 'Review results for your class.'}>
        {staff && (
          <Button onClick={recalculate} disabled={!ready || calculating}>
            {calculating ? 'Recalculating…' : 'Recalculate'}
          </Button>
        )}
      </PageHeader>
      <div className="grid gap-4 sm:max-w-4xl sm:grid-cols-3">
        <ScopeSelect id="rank-period" label="Period" value={periodId} options={periods} onChange={setPeriod}
          disabled={calculating} />
        {staff && (
          <>
            <ScopeSelect id="rank-scope" label="Scope" value={scope} options={SCOPES} onChange={setScope}
              disabled={calculating} />
            <ScopeSelect id="rank-group" label={byMajor ? 'Major' : 'Class'} value={String(selection ?? '')}
              options={byMajor ? majors : classes} onChange={byMajor ? setSelectedMajor : setSelectedClass}
              disabled={calculating} />
          </>
        )}
      </div>
      {options.loading && <p role="status" className="text-sm text-muted-foreground">Loading ranking filters…</p>}
      {options.error && <Alert variant="destructive"><AlertDescription>{options.error.message}</AlertDescription></Alert>}
      {options.data && !ready && (
        <Alert><AlertDescription>{periodId ? 'No classes are available to your account.' : 'No evaluation periods exist.'}</AlertDescription></Alert>
      )}
      {staff && ready && (
        <p className="text-sm text-muted-foreground">
          Recalculate after changes to base scores, deductions or scoring settings.
          {byMajor && user.role === 'ADVISOR' && ' Recalculation updates your assigned classes. Ranks include the full major, so visible ranks can skip numbers.'}
        </p>
      )}
      {ready && (
        <DataTableCard columns={COLUMNS} items={rankings.data} loading={rankings.loading} error={rankings.error}
          empty="No calculated results for this selection."
          renderRow={(row) => (
            <TableRow key={row.studentId} className={row.studentId === user.id ? 'bg-muted/50' : undefined}>
              <TableCell className="tabular-nums">{row.ranking}</TableCell>
              <TableCell>
                {staff || row.studentId === user.id ? (
                  <Link className="font-medium underline-offset-4 hover:underline focus-visible:underline"
                    to={staff ? `/rankings/${row.studentId}?periodId=${periodId}` : `/my-score?periodId=${periodId}`}>
                    {row.studentName}
                  </Link>
                ) : row.studentName}
              </TableCell>
              <TableCell>{row.className}</TableCell>
              {[row.baseScore, row.bonusScore, row.deductionScore, row.totalScore].map((value, index) => (
                <TableCell key={COLUMNS[index + 3]}
                  className={index === 3 ? 'font-semibold tabular-nums' : 'tabular-nums'}>{Number(value).toFixed(2)}</TableCell>
              ))}
            </TableRow>
          )} />
      )}
    </div>
  )
}
