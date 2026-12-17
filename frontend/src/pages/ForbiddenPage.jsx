import { Link } from 'react-router-dom'

import { Button } from '@/components/ui/button'

/** Shown when a logged-in user opens a page their role may not use. */
export default function ForbiddenPage() {
  return (
    <div className="flex min-h-[60svh] flex-col items-center justify-center gap-3 text-center">
      <p className="text-5xl font-semibold text-muted-foreground">403</p>
      <h1 className="text-xl font-semibold">You do not have permission to view this page.</h1>
      <Button asChild variant="outline">
        <Link to="/">Back to the home page</Link>
      </Button>
    </div>
  )
}
