import { useCallback, useEffect, useState } from 'react'

/**
 * Loads data with an API call when the component mounts and whenever a value in `deps` changes.
 * Returns the data, a loading flag, the error (an ApiError) and a reload function.
 */
export function useApi(load, deps = []) {
  const [version, setVersion] = useState(0)
  const [result, setResult] = useState({ key: null, data: null, error: null })
  const key = `${JSON.stringify(deps)}#${version}`

  useEffect(() => {
    let cancelled = false
    load().then(
      (data) => !cancelled && setResult({ key, data, error: null }),
      (error) => !cancelled && setResult((previous) => ({ key, data: previous.data, error })),
    )
    return () => {
      cancelled = true
    }
    // `load` is a new function on every render; the request depends only on `key`.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key])

  const reload = useCallback(() => setVersion((v) => v + 1), [])

  return { data: result.data, error: result.error, loading: result.key !== key, reload }
}
