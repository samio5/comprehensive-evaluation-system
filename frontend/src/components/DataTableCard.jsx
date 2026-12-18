import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'

/**
 * A table inside a card with loading, error and empty states.
 * `columns` are header labels; `renderRow(item)` returns a TableRow.
 */
export default function DataTableCard({ columns, items, loading, error, empty = 'No records yet.', renderRow }) {
  // While reloading, keep showing the old rows instead of flashing the skeleton.
  const firstLoad = loading && !items
  return (
    <Card className="py-2">
      <CardContent className="px-2">
        <Table>
          <TableHeader>
            <TableRow>
              {columns.map((column) => (
                <TableHead key={column}>{column}</TableHead>
              ))}
            </TableRow>
          </TableHeader>
          <TableBody>
            {firstLoad &&
              [0, 1, 2].map((i) => (
                <TableRow key={i}>
                  <TableCell colSpan={columns.length}>
                    <Skeleton className="h-5 w-full" />
                  </TableCell>
                </TableRow>
              ))}
            {!firstLoad && error && (
              <TableRow>
                <TableCell colSpan={columns.length} className="py-8 text-center text-destructive">
                  {error.message}
                </TableCell>
              </TableRow>
            )}
            {!firstLoad && !error && items?.length === 0 && (
              <TableRow>
                <TableCell colSpan={columns.length} className="py-8 text-center text-muted-foreground">
                  {empty}
                </TableCell>
              </TableRow>
            )}
            {!firstLoad && !error && items?.map(renderRow)}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  )
}
