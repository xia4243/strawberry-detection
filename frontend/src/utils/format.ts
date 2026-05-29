/**
 * 日本格式日期 / 数字 工具
 */

function pad(n: number): string {
  return String(n).padStart(2, '0')
}

/**
 * ISO 8601 → 2026/05/27 22:41
 */
export function formatDateJp(iso: string | null | undefined): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (isNaN(d.getTime())) return ''
  return `${d.getFullYear()}/${pad(d.getMonth() + 1)}/${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/**
 * ISO 8601 → 2026/05/27（只日期）
 */
export function formatDateOnlyJp(iso: string | null | undefined): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (isNaN(d.getTime())) return ''
  return `${d.getFullYear()}/${pad(d.getMonth() + 1)}/${pad(d.getDate())}`
}

/**
 * 1234567 → 1,234,567
 */
export function formatNumberJp(n: number | null | undefined): string {
  if (n == null) return ''
  return new Intl.NumberFormat('ja-JP').format(n)
}

/**
 * 0.7813 → 78.1%
 */
export function formatPercent(v: number | null | undefined, digits = 1): string {
  if (v == null) return ''
  return (v * 100).toFixed(digits) + '%'
}

/**
 * 1024 → 1.0 KB / 1048576 → 1.0 MB
 */
export function formatBytes(bytes: number | null | undefined): string {
  if (!bytes) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let i = 0
  let v = bytes
  while (v >= 1024 && i < units.length - 1) {
    v /= 1024
    i++
  }
  return `${v.toFixed(1)} ${units[i]}`
}

/**
 * "MS" → "成熟期"
 */
export const CLASS_NAME_JP: Record<string, string> = {
  MS: '成熟期',
  FDS: '完全成熟期',
  FS: '結実期',
  TS: '転色期',
}

export function classNameJp(name: string): string {
  return CLASS_NAME_JP[name] ?? name
}
