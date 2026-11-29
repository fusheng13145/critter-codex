import { del, get, getBlob, post, put } from './http'
import type {
  PageData,
  SignupDetailView,
  SuspendedVolunteerView,
  TaskCheckinResult,
  TaskCreatePayload,
  TaskStatus,
  TaskView,
  TaskType,
  VolunteerSchedulePayload,
  VolunteerScheduleView,
  VolunteerTaskView,
} from './types'

/** 志愿任务接口（D3 P1）。 */

export function fetchTasks(params: {
  status?: TaskStatus | ''
  type?: TaskType | ''
  page?: number
  size?: number
}): Promise<PageData<TaskView>> {
  return get<PageData<TaskView>>('/tasks', params)
}

export function createTask(payload: TaskCreatePayload): Promise<TaskView> {
  return post<TaskView>('/tasks', payload)
}

export function joinTask(taskId: number): Promise<TaskView> {
  return post<TaskView>(`/tasks/${taskId}/join`)
}

/** 取消未打卡的报名，释放名额；已打卡/缺勤记录服务端拒绝撤销。 */
export function cancelTask(taskId: number): Promise<TaskView> {
  return del<TaskView>(`/tasks/${taskId}/join`)
}

export function checkinTask(taskId: number, photo: string): Promise<TaskCheckinResult> {
  return post<TaskCheckinResult>(`/tasks/${taskId}/checkin`, { photo })
}

export function fetchMyTasks(params: {
  page?: number
  size?: number
}): Promise<VolunteerTaskView> {
  return get<VolunteerTaskView>('/tasks/mine', params)
}

/** 按学期/日期区间导出本人志愿时长（xlsx，Blob 另存）。 */
export function exportMyHours(params: { from?: string; to?: string } = {}): Promise<Blob> {
  return getBlob('/tasks/mine/hours/export', params)
}

/** 管理员查看某任务的报名人明细。 */
export function fetchSignups(taskId: number): Promise<SignupDetailView[]> {
  return get<SignupDetailView[]>(`/tasks/${taskId}/signups`)
}

/** 管理员标记某报名人缺勤；连续三次缺勤将暂停接单（FR-V-04）。 */
export function markTaskAbsent(taskId: number, userId: number): Promise<void> {
  return post<void>(`/tasks/${taskId}/absent`, { userId })
}

/** 被暂停接单的志愿者提交申诉。 */
export function appealSuspension(): Promise<void> {
  return post<void>('/volunteer/appeal')
}

/** 管理员恢复被暂停接单的志愿者。 */
export function restoreVolunteer(userId: number): Promise<void> {
  return put<void>(`/volunteer/${userId}/restore`)
}

/** 管理员查看被暂停接单（SUSPENDED）的志愿者名单。 */
export function fetchSuspended(): Promise<SuspendedVolunteerView[]> {
  return get<SuspendedVolunteerView[]>('/volunteer/suspended')
}

/** 查询本人某周排班；weekStart 为周一日期，缺省由后端返回近期排班。 */
export function fetchSchedule(weekStart?: string): Promise<VolunteerScheduleView[]> {
  return get<VolunteerScheduleView[]>('/volunteer/schedule', weekStart ? { weekStart } : undefined)
}

/** 保存本人某周排班（整周覆盖）。 */
export function saveSchedule(payload: VolunteerSchedulePayload): Promise<void> {
  return put<void>('/volunteer/schedule', payload)
}
