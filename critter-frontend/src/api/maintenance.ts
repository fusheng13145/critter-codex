import { getBlob, post } from './http'

/**
 * 平台维护（FR-SYS-04，仅系统管理员）：
 *  - 备份：整库 SQL 导出，Blob 由浏览器另存；
 *  - 重置：回到演示基线，前端二次确认后再带 confirm=true 提交，后端再校验一次。
 */

/** 下载整库备份 SQL。 */
export async function downloadBackup(): Promise<Blob> {
  return getBlob('/sys/backup')
}

/** 重置演示数据：confirm 必须为 true，否则后端拒绝。 */
export function resetDemoData(): Promise<null> {
  return post<null>('/sys/reset', { confirm: true })
}
