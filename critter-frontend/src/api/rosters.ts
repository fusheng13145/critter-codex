import { del, get, post, put } from './http'
import type { PageData, RosterImportResult, RosterItem } from './types'

/** 学籍名单维护（仅系统管理员）：注册白名单的查询、单条维护与批量导入。 */

export function fetchRosters(params: {
  page?: number
  size?: number
  keyword?: string
  dept?: string
  grade?: string
}): Promise<PageData<RosterItem>> {
  return get<PageData<RosterItem>>('/rosters', params)
}

export function createRoster(payload: {
  userNo: string
  name: string
  dept?: string
  grade?: string
  importedBatch?: string
}): Promise<RosterItem> {
  return post<RosterItem>('/rosters', payload)
}

export function updateRoster(
  id: number,
  payload: { name: string; dept?: string; grade?: string },
): Promise<RosterItem> {
  return put<RosterItem>(`/rosters/${id}`, payload)
}

export function deleteRoster(id: number): Promise<null> {
  return del<null>(`/rosters/${id}`)
}

export function importRosters(payload: {
  items: Array<{ userNo: string; name: string; dept?: string; grade?: string }>
  importedBatch?: string
}): Promise<RosterImportResult> {
  return post<RosterImportResult>('/rosters/import', payload)
}
