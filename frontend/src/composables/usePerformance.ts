/**
 * usePerformance — 軽量フロントエンド性能計測
 *
 * 使い方:
 *   import { usePerformance } from '@/composables/usePerformance'
 *
 *   const perf = usePerformance()
 *   perf.markStart('detect.upload')
 *   await api.detect(file)
 *   perf.markEnd('detect.upload')
 *
 *   // 後で:
 *   perf.getMetrics()       // 直近 100 件の measurement
 *   perf.getSummary()       // ラベル別に P50/P95/max を集計
 *
 * 設計:
 * - `performance.mark` + `performance.measure` (ブラウザ DevTools の Performance に表示される)
 * - inMemory に最新 100 件のみ保持
 * - シングルトン: モジュールスコープ配列で 1 つの履歴を共有
 * - SSR / 古ブラウザでも安全に動くよう performance API がない場合は no-op
 */

import { ref, computed, readonly } from 'vue'

export interface PerformanceEntry {
  label: string
  startMs: number   // performance.now() 起点
  durationMs: number
  ts: number        // wall clock (Date.now)
  meta?: Record<string, unknown>
}

const MAX_ENTRIES = 100

// モジュールスコープで 1 つの履歴を共有
const entries = ref<PerformanceEntry[]>([])
// label → start 時刻 の一時テーブル（複数同時計測対応）
const activeMarks = new Map<string, number>()

function supportsPerformance(): boolean {
  return typeof performance !== 'undefined' && typeof performance.now === 'function'
}

function pushEntry(e: PerformanceEntry) {
  entries.value.push(e)
  if (entries.value.length > MAX_ENTRIES) entries.value.shift()
}

/**
 * markStart — 計測開始
 * 同じ label を再度 markStart するとそれまでの開始時刻を上書き
 */
function markStart(label: string) {
  if (!supportsPerformance()) return
  const now = performance.now()
  activeMarks.set(label, now)
  try {
    performance.mark(`${label}::start`)
  } catch {
    /* noop */
  }
}

/**
 * markEnd — 計測終了 + 履歴に登録
 * meta を渡すとエントリに保存（ファイルサイズ等のコンテキスト用）
 * 戻り値: 計測した duration（ms）、measurement が無ければ null
 */
function markEnd(label: string, meta?: Record<string, unknown>): number | null {
  if (!supportsPerformance()) return null
  const start = activeMarks.get(label)
  if (start === undefined) {
    console.warn(`[usePerformance] markEnd('${label}') called without matching markStart`)
    return null
  }
  const end = performance.now()
  activeMarks.delete(label)
  const duration = end - start

  try {
    performance.mark(`${label}::end`)
    performance.measure(label, `${label}::start`, `${label}::end`)
  } catch {
    /* noop */
  }

  pushEntry({
    label,
    startMs: start,
    durationMs: duration,
    ts: Date.now(),
    meta,
  })

  return duration
}

/**
 * 任意の async 関数を計測ラップ
 *   const result = await measure('label', () => api.detect(file))
 */
async function measure<T>(label: string, fn: () => Promise<T> | T, meta?: Record<string, unknown>): Promise<T> {
  markStart(label)
  try {
    const r = await fn()
    markEnd(label, meta)
    return r
  } catch (e) {
    markEnd(label, { ...meta, error: true })
    throw e
  }
}

function getMetrics(): readonly PerformanceEntry[] {
  return entries.value
}

function clearMetrics() {
  entries.value = []
  activeMarks.clear()
  try {
    performance.clearMarks()
    performance.clearMeasures()
  } catch {
    /* noop */
  }
}

// 集計用ヘルパ
function percentile(sorted: number[], p: number): number {
  if (sorted.length === 0) return 0
  const idx = Math.min(sorted.length - 1, Math.floor((p / 100) * sorted.length))
  return sorted[idx]
}

export interface LabelSummary {
  label: string
  count: number
  p50: number
  p95: number
  max: number
  min: number
  avg: number
}

/**
 * ラベル別に集計
 */
function getSummary(): LabelSummary[] {
  const grouped = new Map<string, number[]>()
  for (const e of entries.value) {
    if (!grouped.has(e.label)) grouped.set(e.label, [])
    grouped.get(e.label)!.push(e.durationMs)
  }

  const result: LabelSummary[] = []
  for (const [label, durations] of grouped) {
    const sorted = [...durations].sort((a, b) => a - b)
    const sum = sorted.reduce((a, b) => a + b, 0)
    result.push({
      label,
      count: sorted.length,
      p50: percentile(sorted, 50),
      p95: percentile(sorted, 95),
      max: sorted[sorted.length - 1],
      min: sorted[0],
      avg: sum / sorted.length,
    })
  }
  // 多い順
  result.sort((a, b) => b.count - a.count)
  return result
}

// ナビゲーション系の組込み計測（ページ最初の読み込み）
function captureNavigationTiming(): Record<string, number> | null {
  if (!supportsPerformance() || !performance.getEntriesByType) return null
  const navs = performance.getEntriesByType('navigation') as PerformanceNavigationTiming[]
  if (navs.length === 0) return null
  const n = navs[0]
  return {
    dnsMs: n.domainLookupEnd - n.domainLookupStart,
    tcpMs: n.connectEnd - n.connectStart,
    ttfbMs: n.responseStart - n.requestStart,
    downloadMs: n.responseEnd - n.responseStart,
    domInteractiveMs: n.domInteractive - n.startTime,
    domCompleteMs: n.domComplete - n.startTime,
    loadEventMs: n.loadEventEnd - n.startTime,
  }
}

/**
 * Composable 公開 API
 * (state は module-level で共有 — どこから呼んでも同じデータ)
 */
export function usePerformance() {
  return {
    markStart,
    markEnd,
    measure,
    getMetrics,
    getSummary,
    clearMetrics,
    captureNavigationTiming,
    // reactive views
    entries: readonly(entries),
    summary: computed(() => getSummary()),
  }
}

// 直接 import で関数を使う場合用 (composable 抜きで)
export { markStart, markEnd, measure, getMetrics, getSummary, clearMetrics, captureNavigationTiming }
