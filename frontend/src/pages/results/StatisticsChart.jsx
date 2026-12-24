import { useEffect, useRef } from 'react'
import { init, use as register } from 'echarts/core'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { SVGRenderer } from 'echarts/renderers'

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

register([BarChart, GridComponent, TooltipComponent, SVGRenderer])

export default function StatisticsChart({ title, description, rows, empty, total, color, horizontal = false,
  rowHeight = 34 }) {
  const container = useRef(null)

  useEffect(() => {
    if (!container.current) return
    const element = container.current
    const chart = init(element, null, { renderer: 'svg' })
    const category = {
      type: 'category',
      data: rows.map(({ label }) => label),
      inverse: horizontal,
      axisLabel: horizontal ? { interval: 0, overflow: 'break', lineHeight: 13 } : { interval: 0 },
      axisTick: { show: false },
    }
    const value = { type: 'value', minInterval: 1 }
    chart.setOption({
      animation: false,
      grid: { right: horizontal ? 38 : 16, top: 18 },
      tooltip: { trigger: 'axis', renderMode: 'richText', confine: true, axisPointer: { type: 'shadow' } },
      xAxis: horizontal ? value : category,
      yAxis: horizontal ? category : value,
      series: [{
        type: 'bar',
        data: rows.map(({ count }) => count),
        itemStyle: { color },
        barMaxWidth: 38,
        label: { show: true, position: horizontal ? 'right' : 'top' },
      }],
    })
    function fitLabels() {
      const narrow = element.clientWidth < 390
      const labelWidth = Math.min(180, Math.round(element.clientWidth * 0.47))
      chart.setOption({
        grid: { left: horizontal ? labelWidth + 13 : 40, bottom: !horizontal && narrow ? 52 : 32 },
        [horizontal ? 'yAxis' : 'xAxis']: {
          axisLabel: horizontal ? { width: labelWidth } : { rotate: narrow ? 36 : 0 },
        },
      })
    }
    fitLabels()
    const observer = new ResizeObserver(() => {
      chart.resize()
      fitLabels()
    })
    observer.observe(element)
    return () => {
      observer.disconnect()
      chart.dispose()
    }
  }, [rows, total, color, horizontal])

  return (
    <Card className="min-w-0">
      <CardHeader>
        <CardTitle>{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent>
        {total ? (
          <div ref={container} role="img" aria-label={`${title}. ${rows.map(({ label, count }) =>
            `${label}: ${count}`).join(', ')}`}
            className="w-full" style={{ height: horizontal ? Math.max(210, rows.length * rowHeight + 50) : 230 }} />
        ) : <p className="text-sm text-muted-foreground">{empty}</p>}
      </CardContent>
    </Card>
  )
}
