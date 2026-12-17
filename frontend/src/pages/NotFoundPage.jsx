import { Link } from 'react-router-dom'

import { Button } from '@/components/ui/button'

/** Shown for any address that matches no page. */
export default function NotFoundPage() {
  return (
    <div className="flex min-h-[60svh] flex-col items-center justify-center gap-3 text-center">
      <p className="text-5xl font-semibold text-muted-foreground">404</p>
      <h1 className="text-xl font-semibold">Page not found.</h1>
      <Button asChild variant="outline">
        <Link to="/">Back to the home page</Link>
      </Button>
    </div>
  )
}
