import { useState } from 'react'
import { Link } from 'react-router-dom'

import { useAuth } from '@/auth/AuthContext'
import DataTableCard from '@/components/DataTableCard'
import PageHeader from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { runAction } from '@/lib/notify'

import ReportDownload from './ReportDownload'
import ResultFilters from './ResultFilters'
import useResultFilters from './useResultFilters'

const COLUMNS = ['Rank', 'Student', 'Class', 'Base', 'Bonus', 'Deduction', 'Total']

export default function RankingsPage({ exportOnly = false }) {
  const { user } = useAuth()
  const staff = user.role === 'ADVISOR' || user.role === 'ADMIN'
  const [calculating, setCalculating] = useState(false)
  const filters = useResultFilters()
  const { byMajor, params, periodId, ready, scope, selection } = filters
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
      <PageHeader title={exportOnly ? 'Export' : staff ? 'Rankings' : 'Class Ranking'}
        description={exportOnly ? 'Download the ranking sheet, or open a student’s breakdown to download their report.'
          : staff ? 'Review calculated results by class or major.' : 'Review results for your class.'}>
        {staff && <div className="flex flex-wrap gap-2">
          {!exportOnly && (
            <Button onClick={recalculate} disabled={!ready || calculating}>
              {calculating ? 'Recalculating…' : 'Recalculate'}
            </Button>
          )}
          <ReportDownload path="/reports/rankings.xlsx" params={params}
            filename={`rankings-${scope}-${selection}-period-${periodId}.xlsx`}
            disabled={!ready || calculating || rankings.loading || Boolean(rankings.error)}>
            {exportOnly ? 'Download ranking sheet' : 'Export Excel'}
          </ReportDownload>
        </div>}
      </PageHeader>
      <ResultFilters id="rank" filters={filters} staff={staff} disabled={calculating} />
      {staff && ready && (!exportOnly || (byMajor && user.role === 'ADVISOR')) && (
        <p className="text-sm text-muted-foreground">
          {!exportOnly && 'Recalculate after changes to base scores, deductions or scoring settings. '}
          {byMajor && user.role === 'ADVISOR' && (
            <>{!exportOnly && 'Recalculation updates your assigned classes. '}Ranks include the full major, so visible ranks can skip numbers.</>
          )}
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
