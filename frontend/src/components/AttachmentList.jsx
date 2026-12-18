import { FileText, ImageIcon, X } from 'lucide-react'
import { toast } from 'sonner'

import { Button } from '@/components/ui/button'
import { openProtectedFile } from '@/lib/api'
import { formatSize } from '@/lib/format'

/**
 * List of proof files. Saved files (with an `id`) open in a new tab; files not uploaded yet are
 * marked as such. `onRemove(file)` shows a remove button when given.
 */
export default function AttachmentList({ files, onRemove }) {
  if (files.length === 0) {
    return <p className="text-sm text-muted-foreground">No files.</p>
  }

  async function open(file) {
    try {
      await openProtectedFile(`/attachments/${file.id}`)
    } catch (e) {
      toast.error(e.message)
    }
  }

  return (
    <ul className="flex flex-col gap-2">
      {files.map((file) => {
        const Icon = file.contentType?.startsWith('image/') ? ImageIcon : FileText
        return (
          <li key={file.id ?? file.key} className="flex items-center gap-2 rounded-md border px-3 py-2 text-sm">
            <Icon className="size-4 shrink-0 text-muted-foreground" />
            {file.id ? (
              <button type="button" className="truncate text-left hover:underline" onClick={() => open(file)}>
                {file.originalName}
              </button>
            ) : (
              <span className="truncate">{file.originalName}</span>
            )}
            <span className="shrink-0 text-muted-foreground">
              {formatSize(file.fileSize)}
              {!file.id && ' · not uploaded yet'}
            </span>
            {onRemove && (
              <Button type="button" variant="ghost" size="icon" className="ml-auto size-7"
                aria-label={`Remove ${file.originalName}`} onClick={() => onRemove(file)}>
                <X />
              </Button>
            )}
          </li>
        )
      })}
    </ul>
  )
}
