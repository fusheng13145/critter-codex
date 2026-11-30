<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import * as taskApi from '@/api/tasks'
import * as archiveApi from '@/api/archive'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PageHero from '@/components/PageHero.vue'
import PanelCard from '@/components/PanelCard.vue'
import PhotoUploader from '@/components/PhotoUploader.vue'
import type {
  PointView,
  SignupDetailView,
  SuspendedVolunteerView,
  TaskStatus,
  TaskType,
  TaskView,
  VolunteerTaskView,
} from '@/api/types'
import { dateTime, volunteerStatusLabel } from '@/utils/format'

/** D3 P1 志愿任务：列表、发布、报名、打卡、我的任务、排班与考勤。 */

const auth = useAuthStore()
const router = useRouter()

const activeTab = ref<'board' | 'mine' | 'suspended'>('board')
const rows = ref<TaskView[]>([])
const total = ref(0)
const page = reactive({ page: 1, size: 10 })
const loading = ref(false)
const errorText = ref('')
const statusFilter = ref<TaskStatus | ''>('OPEN')
const typeFilter = ref<TaskType | ''>('')

const my = ref<VolunteerTaskView | null>(null)
const myLoading = ref(false)
const exportBusy = ref(false)
const appealing = ref(false)
const joinBusy = ref(0)
const cancelBusy = ref(0)
const confirmBusy = ref(false)

const exportTerm = ref<'all' | 'current' | 'previous' | 'custom'>('all')
const exportFrom = ref('')
const exportTo = ref('')

const signupVisible = ref(false)
const signupLoading = ref(false)
const signupRows = ref<SignupDetailView[]>([])
const signupTask = ref<TaskView | null>(null)
const absentBusy = ref(0)

const SLOT_DAYS = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const SLOT_PERIODS = ['上午', '下午', '晚上']
const SLOT_OPTIONS = SLOT_DAYS.flatMap((day) => SLOT_PERIODS.map((p) => `${day}${p}`))

const scheduleWeek = ref(mondayOf(new Date()))
const scheduleSlots = ref<string[]>([])
const scheduleNote = ref('')
const scheduleLoading = ref(false)
const scheduleSaving = ref(false)

const suspendedRows = ref<SuspendedVolunteerView[]>([])
const suspendedLoading = ref(false)

const createVisible = ref(false)
const saving = ref(false)
const points = ref<PointView[]>([])
const form = reactive({
  title: '',
  type: 'FEED' as TaskType,
  pointId: 0,
  startAt: '',
  quota: 3,
  durationHours: 2,
  description: '',
})

const checkinVisible = ref(false)
const checkinTarget = ref<TaskView | null>(null)
const photos = ref<string[]>([])
const checkinBusy = ref(false)

const isAdmin = computed(() => auth.isAnimalAdmin)
const canVolunteer = computed(() => auth.hasRole('VOLUNTEER') && !auth.isSystemAdmin)
const isSuspended = computed(() => my.value?.volunteerStatus === 'SUSPENDED')

/** 与认养专区一致：菜单常驻，申请叠加身份统一回个人中心。 */
function goApplyVolunteer(): void {
  router.push('/me')
}

function mondayOf(date: Date): string {
  const d = new Date(date)
  const day = d.getDay()
  const diff = day === 0 ? -6 : 1 - day
  d.setDate(d.getDate() + diff)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

const typeOptions: Array<{ value: TaskType; label: string }> = [
  { value: 'FEED', label: '投喂' },
  { value: 'CLEAN', label: '清洁' },
  { value: 'RESCUE', label: '救助协助' },
  { value: 'PUBLICITY', label: '宣传' },
  { value: 'TNR', label: 'TNR 协助' },
  { value: 'TRANSPORT', label: '转运协助' },
  { value: 'OTHER', label: '其他' },
]

const statusOptions: Array<{ value: TaskStatus | ''; label: string }> = [
  { value: '', label: '全部状态' },
  { value: 'OPEN', label: '报名中' },
  { value: 'FULL', label: '已满额' },
  { value: 'CLOSED', label: '已关闭' },
  { value: 'FINISHED', label: '已完成' },
]

function typeLabel(type: TaskType): string {
  return typeOptions.find((item) => item.value === type)?.label ?? type
}

function statusLabel(status: TaskStatus): string {
  return statusOptions.find((item) => item.value === status)?.label ?? status
}

async function load(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    const data = await taskApi.fetchTasks({
      status: statusFilter.value,
      type: typeFilter.value,
      page: page.page,
      size: page.size,
    })
    rows.value = data.list
    total.value = data.page.total
  } catch (error) {
    errorText.value = error instanceof BizError ? error.message : '任务加载失败'
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadMine(): Promise<void> {
  if (!canVolunteer.value) {
    ElMessage.warning('仅志愿者可查看我的任务')
    return
  }
  myLoading.value = true
  try {
    my.value = await taskApi.fetchMyTasks({ page: 1, size: 20 })
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '我的任务加载失败')
    my.value = null
  } finally {
    myLoading.value = false
  }
}

async function loadSchedule(): Promise<void> {
  scheduleLoading.value = true
  try {
    const rows = await taskApi.fetchSchedule(scheduleWeek.value)
    scheduleSlots.value = rows.map((row) => row.slot)
    scheduleNote.value = rows[0]?.note ?? ''
  } catch {
    scheduleSlots.value = []
    scheduleNote.value = ''
  } finally {
    scheduleLoading.value = false
  }
}

async function saveSchedule(): Promise<void> {
  if (scheduleSaving.value) return
  scheduleSaving.value = true
  try {
    await taskApi.saveSchedule({
      weekStart: scheduleWeek.value,
      slots: scheduleSlots.value,
      note: scheduleNote.value.trim() || undefined,
    })
    ElMessage.success('本周排班已保存')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '排班保存失败')
  } finally {
    scheduleSaving.value = false
  }
}

async function appeal(): Promise<void> {
  if (appealing.value) return
  appealing.value = true
  try {
    await taskApi.appealSuspension()
    ElMessage.success('申诉已提交，等待管理员审核')
    await loadMine()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '申诉提交失败')
  } finally {
    appealing.value = false
  }
}

async function loadSuspended(): Promise<void> {
  if (!isAdmin.value) return
  suspendedLoading.value = true
  try {
    suspendedRows.value = await taskApi.fetchSuspended()
  } catch {
    suspendedRows.value = []
  } finally {
    suspendedLoading.value = false
  }
}

async function restore(row: SuspendedVolunteerView): Promise<void> {
  try {
    await taskApi.restoreVolunteer(row.userId)
    ElMessage.success(`已恢复 ${row.nickname} 的接单资格`)
    await loadSuspended()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '恢复失败')
  }
}

function semesterRange(term: 'current' | 'previous'): { from: string; to: string } {
  const now = new Date()
  const year = now.getFullYear()
  const month = now.getMonth() + 1
  const springStart = `${year}-02-01`
  const springEnd = `${year}-08-31`
  const autumnStart = `${year}-09-01`
  const autumnEnd = `${year + 1}-01-31`
  const isSpring = month >= 2 && month <= 8
  if (term === 'current') {
    return isSpring ? { from: springStart, to: springEnd } : { from: autumnStart, to: autumnEnd }
  }
  return isSpring
    ? { from: `${year - 1}-09-01`, to: `${year}-01-31` }
    : { from: springStart, to: springEnd }
}

async function downloadHours(): Promise<void> {
  if (exportBusy.value) return
  exportBusy.value = true
  try {
    const params: { from?: string; to?: string } = {}
    if (exportTerm.value === 'current' || exportTerm.value === 'previous') {
      Object.assign(params, semesterRange(exportTerm.value))
    } else if (exportTerm.value === 'custom') {
      params.from = exportFrom.value || undefined
      params.to = exportTo.value || undefined
    }
    const blob = await taskApi.exportMyHours(params)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '志愿时长.xlsx'
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '时长导出失败')
  } finally {
    exportBusy.value = false
  }
}

async function openSignups(task: TaskView): Promise<void> {
  signupTask.value = task
  signupVisible.value = true
  await loadSignups()
}

async function loadSignups(): Promise<void> {
  if (!signupTask.value) return
  signupLoading.value = true
  try {
    signupRows.value = await taskApi.fetchSignups(signupTask.value.taskId)
  } catch {
    signupRows.value = []
  } finally {
    signupLoading.value = false
  }
}

async function markAbsent(row: SignupDetailView): Promise<void> {
  if (!signupTask.value || absentBusy.value) return
  absentBusy.value = row.userId
  try {
    await taskApi.markTaskAbsent(signupTask.value.taskId, row.userId)
    ElMessage.success('已标记缺勤')
    await loadSignups()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '标记缺勤失败')
  } finally {
    absentBusy.value = 0
  }
}

async function join(task: TaskView): Promise<void> {
  if (joinBusy.value || confirmBusy.value) return
  confirmBusy.value = true
  try {
    await ElMessageBox.confirm(
      `确认报名「${task.title}」？开始时间 ${dateTime(task.startAt)}，地点 ${task.pointName || '待定'}。报名后可在任务卡或“我的任务”中取消。`,
      '确认报名',
      { confirmButtonText: '确认报名', cancelButtonText: '再看看', type: 'info' },
    )
  } catch {
    return
  } finally {
    confirmBusy.value = false
  }
  joinBusy.value = task.taskId
  try {
    await taskApi.joinTask(task.taskId)
    ElMessage.success('报名成功，可在“我的任务”中查看或取消')
    await load()
    if (my.value) await loadMine()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '报名失败')
  } finally {
    joinBusy.value = 0
  }
}

async function cancelSignup(taskId: number, title: string): Promise<void> {
  if (cancelBusy.value || confirmBusy.value) return
  confirmBusy.value = true
  try {
    await ElMessageBox.confirm(
      `确认取消报名「${title}」？取消后会释放名额，之后仍可重新报名。`,
      '取消报名',
      { confirmButtonText: '确认取消', cancelButtonText: '保留报名', type: 'warning' },
    )
  } catch {
    return
  } finally {
    confirmBusy.value = false
  }
  cancelBusy.value = taskId
  try {
    await taskApi.cancelTask(taskId)
    ElMessage.success('已取消报名，名额已释放')
    await load()
    if (my.value) await loadMine()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '取消报名失败')
  } finally {
    cancelBusy.value = 0
  }
}

function openCheckin(task: TaskView): void {
  checkinTarget.value = task
  photos.value = []
  checkinVisible.value = true
}

async function submitCheckin(): Promise<void> {
  const target = checkinTarget.value
  if (!target) return
  const photo = photos.value[0]
  if (!photo) {
    ElMessage.warning('请先上传打卡照片')
    return
  }
  checkinBusy.value = true
  try {
    const result = await taskApi.checkinTask(target.taskId, photo)
    ElMessage.success(`打卡成功，本次 ${result.hours} 小时，累计 ${result.totalHours} 小时`)
    checkinVisible.value = false
    await load()
    if (my.value) await loadMine()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '打卡失败')
  } finally {
    checkinBusy.value = false
  }
}

function openCreate(): void {
  form.title = ''
  form.type = 'FEED'
  form.pointId = 0
  form.startAt = ''
  form.quota = 3
  form.durationHours = 2
  form.description = ''
  createVisible.value = true
}

async function submitCreate(): Promise<void> {
  if (!form.title.trim() || !form.startAt) {
    ElMessage.warning('请填写任务标题与开始时间')
    return
  }
  saving.value = true
  try {
    await taskApi.createTask({
      title: form.title.trim(),
      type: form.type,
      pointId: form.pointId > 0 ? form.pointId : null,
      startAt: form.startAt,
      quota: form.quota,
      durationHours: form.durationHours,
      description: form.description.trim() || null,
    })
    ElMessage.success('任务已发布')
    createVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '任务发布失败')
  } finally {
    saving.value = false
  }
}

function changePage(next: number): void {
  page.page = next
  load()
}

onMounted(() => {
  load()
  archiveApi.fetchPoints().then((list) => { points.value = list }).catch(() => { points.value = [] })
  if (canVolunteer.value) {
    loadMine()
    loadSchedule()
  }
  if (isAdmin.value) loadSuspended()
})
</script>

<template>
  <PageHero title="志愿任务">
    <template #actions>
      <button v-if="isAdmin" class="btn" type="button" @click="openCreate">发布任务</button>
      <button v-if="!canVolunteer && !auth.isSystemAdmin" class="btn ghost" type="button" @click="goApplyVolunteer">
        申请志愿者身份
      </button>
    </template>
  </PageHero>

  <div v-if="!canVolunteer && !auth.isSystemAdmin" class="notice" style="margin-bottom: 12px">
    当前账号尚未获得志愿者身份，可浏览任务广场；报名、打卡、我的任务与排班需要志愿者身份。
  </div>

  <div class="card">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="任务广场" name="board">
        <div class="toolbar">
          <select v-model="statusFilter" class="select" @change="page.page = 1; load()">
            <option v-for="item in statusOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
          <select v-model="typeFilter" class="select" @change="page.page = 1; load()">
            <option label="全部类型" value="" />
            <option v-for="item in typeOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
          <span class="muted">共 {{ total }} 个任务</span>
          <el-button :loading="loading" @click="load">刷新</el-button>
        </div>

        <div v-if="errorText" class="notice">{{ errorText }}</div>
        <div v-else-if="loading && !rows.length" class="muted">任务加载中…</div>
        <div v-else-if="!rows.length" class="muted">当前没有符合条件的任务</div>

        <div v-else class="task-grid">
          <PanelCard v-for="task in rows" :key="task.taskId" :title="task.title">
            <div class="task-meta">
              <span class="tag">{{ typeLabel(task.type) }}</span>
              <span class="tag" :class="task.status === 'OPEN' ? 'success' : task.status === 'FULL' ? 'warning' : 'gray'">
                {{ statusLabel(task.status) }}
              </span>
              <span class="muted small">{{ dateTime(task.startAt) }}</span>
            </div>
            <p class="task-desc">{{ task.description || '暂无补充说明' }}</p>
            <div class="task-facts">
              <span>地点：{{ task.pointName || '待定' }}</span>
              <span>名额：{{ task.joined }} / {{ task.quota }}</span>
              <span>时长：{{ task.durationHours }} 小时</span>
            </div>
            <div class="task-actions">
              <button
                v-if="isAdmin"
                class="btn sm ghost"
                type="button"
                @click="openSignups(task)"
              >
                报名人
              </button>
              <button
                v-if="canVolunteer && !isSuspended && !task.joinedByMe && task.status === 'OPEN' && task.joined < task.quota"
                class="btn"
                type="button"
                :disabled="joinBusy > 0"
                @click="join(task)"
              >
                {{ joinBusy === task.taskId ? '报名中…' : '报名' }}
              </button>
              <span v-else-if="isSuspended && !task.joinedByMe" class="muted small danger-text">已暂停接单，无法报名</span>
              <template v-else-if="task.joinedByMe && !task.checkinAt">
                <button
                  class="btn"
                  type="button"
                  @click="openCheckin(task)"
                >
                  到场打卡
                </button>
                <button
                  class="btn sm ghost"
                  type="button"
                  :disabled="cancelBusy > 0"
                  @click="cancelSignup(task.taskId, task.title)"
                >
                  {{ cancelBusy === task.taskId ? '取消中…' : '取消报名' }}
                </button>
              </template>
              <span v-else-if="task.joinedByMe" class="tag success">已打卡</span>
              <span v-else-if="task.status === 'FULL'" class="muted small">名额已满</span>
              <span v-else-if="!canVolunteer && !isAdmin" class="muted small">报名需先申请志愿者身份</span>
            </div>
          </PanelCard>
        </div>

        <div v-if="total > page.size" class="pager">
          <el-pagination
            layout="prev, pager, next"
            :current-page="page.page"
            :page-size="page.size"
            :total="total"
            background
            @current-change="changePage"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="canVolunteer" label="我的任务" name="mine">
        <div v-if="myLoading" class="muted">加载中…</div>
        <template v-else-if="my">
          <div class="mine-summary">
            <div><b>{{ my.totalHours }}</b><span>累计服务时长（小时）</span></div>
            <div><b>{{ my.total }}</b><span>报名任务</span></div>
            <div>
              <b :class="isSuspended ? 'danger-text' : ''">{{ volunteerStatusLabel(my.volunteerStatus) }}</b>
              <span>志愿者身份</span>
            </div>
            <button
              v-if="isSuspended"
              class="btn sm warning"
              type="button"
              :disabled="appealing"
              @click="appeal"
            >
              {{ appealing ? '提交中…' : '提交申诉' }}
            </button>
            <el-select v-model="exportTerm" style="width: 120px">
              <el-option label="全部" value="all" />
              <el-option label="本学期" value="current" />
              <el-option label="上学期" value="previous" />
              <el-option label="自定义" value="custom" />
            </el-select>
            <template v-if="exportTerm === 'custom'">
              <el-date-picker
                v-model="exportFrom"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="开始日期"
                style="width: 130px"
              />
              <el-date-picker
                v-model="exportTo"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="结束日期"
                style="width: 130px"
              />
            </template>
            <button class="btn sm ghost" type="button" :disabled="exportBusy" @click="downloadHours">
              {{ exportBusy ? '导出中…' : '导出时长表' }}
            </button>
          </div>
          <el-table :data="my.tasks" stripe>
            <el-table-column prop="taskNo" label="任务编号" width="170" />
            <el-table-column prop="title" label="任务" min-width="180" />
            <el-table-column label="开始时间" width="170">
              <template #default="{ row }">{{ dateTime(row.startAt) }}</template>
            </el-table-column>
            <el-table-column label="报名时间" width="170">
              <template #default="{ row }">{{ dateTime(row.signedAt) }}</template>
            </el-table-column>
            <el-table-column label="打卡" width="110">
              <template #default="{ row }">
                <span class="tag" :class="row.checkedIn ? 'success' : 'gray'">
                  {{ row.checkedIn ? '已打卡' : row.absent ? '缺勤' : '未打卡' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="时长" width="90">
              <template #default="{ row }">{{ row.hours }}h</template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <button
                  v-if="!row.checkedIn && !row.absent"
                  class="btn sm ghost"
                  type="button"
                  :disabled="cancelBusy > 0"
                  @click="cancelSignup(row.taskId, row.title)"
                >
                  {{ cancelBusy === row.taskId ? '取消中…' : '取消报名' }}
                </button>
                <span v-else class="muted small">不可取消</span>
              </template>
            </el-table-column>
          </el-table>

          <PanelCard title="周排班" style="margin-top: 16px">
            <div class="toolbar">
              <el-date-picker
                v-model="scheduleWeek"
                type="week"
                format="YYYY 年 M 月 D 日"
                value-format="YYYY-MM-DD"
                @change="loadSchedule"
              />
              <el-button :loading="scheduleSaving" @click="saveSchedule">保存排班</el-button>
            </div>
            <el-checkbox-group v-model="scheduleSlots" :disabled="scheduleLoading">
              <el-checkbox v-for="slot in SLOT_OPTIONS" :key="slot" :value="slot" style="margin-right: 12px">
                {{ slot }}
              </el-checkbox>
            </el-checkbox-group>
            <el-input
              v-model="scheduleNote"
              type="textarea"
              :rows="2"
              maxlength="255"
              placeholder="备注（选填，如可到岗的特殊说明）"
              style="margin-top: 12px"
            />
          </PanelCard>
        </template>
        <div v-else class="muted">还没有报名记录</div>
      </el-tab-pane>

      <el-tab-pane v-if="isAdmin" label="暂停名单" name="suspended">
        <div class="toolbar">
          <span class="muted">被暂停接单的志愿者，审核申诉后可恢复</span>
          <el-button :loading="suspendedLoading" @click="loadSuspended">刷新</el-button>
        </div>
        <el-table v-loading="suspendedLoading" :data="suspendedRows" stripe>
          <el-table-column prop="userNo" label="学号" width="150" />
          <el-table-column prop="nickname" label="昵称" min-width="140" />
          <el-table-column label="累计时长" width="110">
            <template #default="{ row }">{{ row.totalHours }} h</template>
          </el-table-column>
          <el-table-column label="暂停时间" width="170">
            <template #default="{ row }">{{ dateTime(row.updatedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="130" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" @click="restore(row)">恢复接单</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!suspendedLoading && !suspendedRows.length" description="暂无被暂停的志愿者" :image-size="72" />
      </el-tab-pane>
    </el-tabs>

  </div>

  <el-dialog v-model="createVisible" title="发布志愿任务" width="560px">
    <el-form label-width="92px">
      <el-form-item label="任务标题">
        <el-input v-model="form.title" maxlength="64" show-word-limit />
      </el-form-item>
      <el-form-item label="任务类型">
        <el-select v-model="form.type" placeholder="请选择任务类型" style="width: 100%">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="活动点位">
        <el-select v-model="form.pointId" style="width: 280px" placeholder="不指定点位">
          <el-option :value="0" label="不指定点位" />
          <el-option
            v-for="point in points"
            :key="point.id"
            :value="point.id"
            :label="`${point.name}${point.area ? ' · ' + point.area : ''}`"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="开始时间">
        <el-date-picker
          v-model="form.startAt"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="选择开始时间"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="名额">
        <el-input-number v-model="form.quota" :min="1" :max="100" style="width: 160px" />
      </el-form-item>
      <el-form-item label="服务时长">
        <el-input-number v-model="form.durationHours" :min="0.5" :max="12" :step="0.5" :precision="1" style="width: 160px" />
        <span class="muted small" style="margin-left: 8px">小时</span>
      </el-form-item>
      <el-form-item label="补充说明">
        <el-input v-model="form.description" type="textarea" :rows="3" maxlength="255" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <button class="btn ghost" type="button" @click="createVisible = false">取消</button>
      <button class="btn" type="button" :disabled="saving" @click="submitCreate">
        {{ saving ? '发布中…' : '发布' }}
      </button>
    </template>
  </el-dialog>

  <el-dialog v-model="checkinVisible" title="到场打卡" width="480px">
    <PhotoUploader v-model="photos" :max="1" biz-type="TASK_CHECKIN" />
    <template #footer>
      <button class="btn ghost" type="button" @click="checkinVisible = false">取消</button>
      <button class="btn" type="button" :disabled="checkinBusy" @click="submitCheckin">
        {{ checkinBusy ? '提交中…' : '确认打卡' }}
      </button>
    </template>
  </el-dialog>

  <el-dialog v-model="signupVisible" :title="`报名人 ${signupTask?.title ?? ''}`" width="660px">
    <el-table v-loading="signupLoading" :data="signupRows" stripe>
      <el-table-column prop="userNo" label="学号" width="150" />
      <el-table-column prop="nickname" label="昵称" min-width="130" />
      <el-table-column label="报名时间" width="170">
        <template #default="{ row }">{{ dateTime(row.signedAt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <span class="tag" :class="row.checkedIn ? 'success' : row.absent ? 'danger' : 'gray'">
            {{ row.checkedIn ? '已打卡' : row.absent ? '缺勤' : '未打卡' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="时长" width="90">
        <template #default="{ row }">{{ row.hours }}h</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="!row.checkedIn && !row.absent"
            size="small"
            type="danger"
            plain
            :disabled="absentBusy === row.userId"
            @click="markAbsent(row)"
          >
            标记缺勤
          </el-button>
          <span v-else class="muted small">—</span>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!signupLoading && !signupRows.length" description="暂无报名人" :image-size="72" />
  </el-dialog>
</template>

<style scoped>
.task-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 12px;
}

.task-meta,
.task-facts,
.task-actions,
.mine-summary {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.task-meta {
  margin-bottom: 8px;
}

.task-desc {
  margin: 0 0 10px;
  color: var(--muted, #64748b);
  line-height: 1.6;
  min-height: 3em;
}

.task-facts {
  margin-bottom: 12px;
  font-size: 13px;
  color: var(--muted, #64748b);
}

.task-actions {
  padding-top: 10px;
  border-top: 1px dashed var(--line, #e5e7eb);
}

.mine-summary {
  gap: 42px;
  margin: 6px 0 18px;
}

.mine-summary div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.mine-summary b {
  font-size: 22px;
}

.mine-summary span {
  color: var(--muted, #64748b);
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

.danger-text {
  color: var(--danger, #f56c6c);
}
</style>
