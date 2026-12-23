import { useCallback, useEffect, useState } from 'react'

/**
 * Loads data with an API call when the component mounts and whenever a value in `deps` changes.
 * An optional refresh interval reuses the current query and waits for each request to finish.
 */
export function useApi(load, deps = [], refreshMs = 0) {
  const [version, setVersion] = useState(0)
  const [result, setResult] = useState(null)
  const query = JSON.stringify(deps)

  useEffect(() => {
    let cancelled = false
    let timer

    async function request(background = false) {
      try {
        const data = await load()
        if (!cancelled) setResult({ query, version, data, error: null })
      } catch (error) {
        const transient = error.status === 0 || error.status >= 500
        if (!cancelled && !(background && transient)) {
          setResult({ query, version, data: null, error })
        }
      } finally {
        if (!cancelled && refreshMs) timer = setTimeout(() => request(true), refreshMs)
      }
    }

    request()
    return () => {
      cancelled = true
      clearTimeout(timer)
    }
    // Callers supply the values that change the request in `deps`.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query, version, refreshMs])

  const reload = useCallback(() => setVersion((v) => v + 1), [])

  const current = result?.query === query ? result : null
  return { data: current?.data ?? null, error: current?.error ?? null, loading: current?.version !== version, reload }
}
