import { useState } from 'react'

import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'

export default function useResultFilters(allowAll = false) {
  const [period, setPeriod] = useState('')
  const [scope, setScope] = useState(allowAll ? 'all' : 'class')
  const [selectedClass, setSelectedClass] = useState('')
  const [selectedMajor, setSelectedMajor] = useState('')
  const options = useApi(() => api.get('/score-results/options'))
  const classes = options.data?.classes ?? []
  const periods = options.data?.periods ?? []
  const majors = Array.from(new Map(classes.map(({ majorId, majorName }) =>
    [majorId, { id: majorId, name: majorName }])).values())
  const periodId = period || String(options.data?.activePeriodId ?? periods[0]?.id ?? '')
  const byMajor = scope === 'major'
  const all = scope === 'all'
  const groups = byMajor ? majors : classes
  const selected = byMajor ? selectedMajor : selectedClass
  const selection = all ? '' : groups.find(({ id }) => String(id) === selected)?.id ?? groups[0]?.id
  const ready = Boolean(periodId && (all ? classes.length : selection))
  const params = all ? { periodId } : { periodId, [byMajor ? 'majorId' : 'classId']: selection }

  return {
    allowAll, all, byMajor, groups, options, params, periodId, periods, ready, scope, selection,
    setPeriod, setScope, setGroup: byMajor ? setSelectedMajor : setSelectedClass,
  }
}
