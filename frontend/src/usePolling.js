import { useEffect, useState } from 'react'

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080'

// Fetches `path` now and then every `ms` milliseconds.
// `ok` turns false when the server can't be reached and true again once it recovers.
export default function usePolling(path, ms = 2000) {
  const [data, setData] = useState(null)
  const [ok, setOk] = useState(true)

  useEffect(() => {
    let active = true
    const load = async () => {
      try {
        const res = await fetch(API + path)
        if (!res.ok) throw new Error('HTTP ' + res.status)
        const json = await res.json()
        if (active) {
          setData(json)
          setOk(true)
        }
      } catch {
        if (active) setOk(false)
      }
    }
    load()
    const id = setInterval(load, ms)
    return () => {
      active = false
      clearInterval(id)
    }
  }, [path, ms])

  return { data, ok }
}