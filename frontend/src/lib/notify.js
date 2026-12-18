import { toast } from 'sonner'

/**
 * Runs an API action, shows `success` as a toast when it works and the server's message when it
 * fails. Returns true on success.
 */
export async function runAction(action, success) {
  try {
    await action()
    if (success) toast.success(success)
    return true
  } catch (e) {
    toast.error(e.message)
    return false
  }
}
