import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

/**
 * Joins CSS class names and lets later Tailwind classes override earlier ones,
 * e.g. cn('px-2', isWide && 'px-4') gives 'px-4' when isWide is true.
 */
export function cn(...inputs) {
  return twMerge(clsx(inputs))
}
