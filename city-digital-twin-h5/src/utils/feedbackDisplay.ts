/** 反馈分类 → Vant Tag type */
export function feedbackTagType(type: string): 'success' | 'danger' | 'primary' {
  if (type === '点赞') return 'success'
  if (type === '投诉') return 'danger'
  return 'primary'
}

/** 反馈状态 → CSS 修饰类（pending / success / closed） */
export function feedbackStatusClass(status: string): 'success' | 'closed' | 'pending' {
  if (status === 'reviewed' || status === '已处理') return 'success'
  if (status === 'closed' || status === '已关闭') return 'closed'
  return 'pending'
}

/** ISO / 本地时间字符串 → `YYYY-MM-DD HH:mm` */
export function formatDateTimeShort(time?: string): string {
  if (!time) return ''
  return time.replace('T', ' ').slice(0, 16)
}
