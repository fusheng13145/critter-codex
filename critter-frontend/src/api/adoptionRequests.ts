import { get, post, put } from './http'
import type {
  AdoptionRequestAuditPayload,
  AdoptionRequestStatus,
  AdoptionRequestSubmitPayload,
  AdoptionRequestView,
  AdoptionRevisitPayload,
  PageData,
} from './types'

/** 离校领养申请与回访（FR-C-07，接口 /adoption-requests）。 */

export function submitAdoptionRequest(payload: AdoptionRequestSubmitPayload): Promise<AdoptionRequestView> {
  return post<AdoptionRequestView>('/adoption-requests', payload)
}

export function fetchMyRequests(params: {
  status?: AdoptionRequestStatus | ''
  page?: number
  size?: number
}): Promise<PageData<AdoptionRequestView>> {
  return get<PageData<AdoptionRequestView>>('/adoption-requests/mine', params)
}

export function fetchAdminRequests(params: {
  status?: AdoptionRequestStatus | ''
  page?: number
  size?: number
}): Promise<PageData<AdoptionRequestView>> {
  return get<PageData<AdoptionRequestView>>('/adoption-requests', params)
}

export function fetchRequestDetail(no: string): Promise<AdoptionRequestView> {
  return get<AdoptionRequestView>(`/adoption-requests/${no}`)
}

export function auditRequest(no: string, payload: AdoptionRequestAuditPayload): Promise<AdoptionRequestView> {
  return put<AdoptionRequestView>(`/adoption-requests/${no}/audit`, payload)
}

/** 审核通过后确认领养离校，动物状态置为已领养。 */
export function confirmAdopted(no: string): Promise<AdoptionRequestView> {
  return put<AdoptionRequestView>(`/adoption-requests/${no}/adopt`)
}

/** 登记领养后回访（1~3 轮）。 */
export function addRevisit(no: string, payload: AdoptionRevisitPayload): Promise<AdoptionRequestView> {
  return post<AdoptionRequestView>(`/adoption-requests/${no}/revisit`, payload)
}
