export type ScoreLevel = 'high' | 'medium' | 'low' | 'critical'

const SCORE_HIGH = 70
const SCORE_MEDIUM = 50
const SCORE_LOW = 30

export function getScoreLevel(score: number): ScoreLevel {
  if (score >= SCORE_HIGH) return 'high'
  if (score >= SCORE_MEDIUM) return 'medium'
  if (score >= SCORE_LOW) return 'low'
  return 'critical'
}

export function getScoreLevelText(score: number): string {
  if (score >= SCORE_HIGH) return '很舒适'
  if (score >= SCORE_MEDIUM) return '较舒适'
  if (score >= SCORE_LOW) return '一般'
  return '需改善'
}
