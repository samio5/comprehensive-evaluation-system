import { Download } from 'lucide-react'
import { useState } from 'react'

import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { runAction } from '@/lib/notify'

export default function ReportDownload({ path, params, filename, disabled, children = 'Export Excel' }) {
  const [downloading, setDownloading] = useState(false)

  async function download() {
    setDownloading(true)
    try {
      await runAction(async () => {
        const blob = await api.get(path, { params, responseType: 'blob' })
        const url = URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = filename
        link.click()
        setTimeout(() => URL.revokeObjectURL(url), 1000)
      })
    } finally {
      setDownloading(false)
    }
  }

  return (
    <Button variant="outline" disabled={disabled || downloading} onClick={download}>
      <Download data-icon="inline-start" />
      {downloading ? 'Downloading…' : children}
    </Button>
  )
}
