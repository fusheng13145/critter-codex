<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as userApi from '@/api/user'
import { BizError } from '@/api/http'
import { dateTime, roleLabel, statusLabel } from '@/utils/format'
import type { ApplicationItem, AppealView, UserListItem } from '@/api/types'

/**
 * 后台 · 用户与身份申请。
 * 禁用必须填不少于 5 字原因（服务端也会再校验一次），禁用后该用户所有已签发令牌立即失效。
 */

const rows = ref<UserListItem[]>([])
const applications = ref<ApplicationItem[]>([])
const appeals = ref<AppealView[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const statusFilter = ref('')
const roleFilter = ref('')
const appealStatus = ref('')
const errorText = ref('')

const statusDialog = reactive({
  visible: false,
  userId: 0,
  target: 'DISABLED',
  nickname: '',
  reason: '',
})

/** 审批弹窗：通过时可选择临时授权（FR-SYS-03），到期由后端定时回收为 EXPIRED */
const reviewDialog = reactive({
  visible: false,
  application: null as ApplicationItem | null,
  expireHours: 0,
  reason: '',
})

async function load(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    const data = await userApi.fetchUsers({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined,
      status: statusFilter.value || undefined,
      role: roleFilter.value || undefined,
    })
    rows.value = data.list
    total.value = data.page.total
  } catch (error) {
    errorText.value = error instanceof BizError ? error.message : '用户列表加载失败'
  } finally {
    loading.value = false
  }
}

async function loadApplications(): Promise<void> {
  try {
    applications.value = await userApi.fetchPendingApplications()
  } catch {
    applications.value = []
  }
}

async function loadAppeals(): Promise<void> {
  try {
    appeals.value = await userApi.fetchAppeals(appealStatus.value || undefined)
  } catch {
    appeals.value = []
  }
}

async function reviewAppeal(item: AppealView, decision: 'APPROVE' | 'REJECTED'): Promise<void> {
  let note = ''
  if (decision === 'REJECTED') {
    try {
      const result = await ElMessageBox.prompt('请填写驳回理由（不少于 5 字）', '驳回账号申诉', {
        confirmButtonText: '驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '例如：账号违规记录核实属实，暂不予恢复',
      })
      note = result.value ?? ''
    } catch {
      return
    }
    if (note.trim().length < 5) {
      ElMessage.warning('驳回理由不少于 5 个字')
      return
    }
  }
  if (decision === 'APPROVE') {
    try {
      await ElMessageBox.confirm('通过后账号将立即恢复正常状态。确认通过该申诉？', '通过账号申诉', {
        confirmButtonText: '确认通过',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return
    }
  }
  try {
    await userApi.handleAppeal(item.id, decision, note.trim() || undefined)
    ElMessage.success(decision === 'APPROVE' ? '已通过，账号已恢复正常' : '已驳回申诉')
    await Promise.all([loadAppeals(), load()])
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '处置失败')
  }
}

function search(): void {
  page.value = 1
  load()
}

function openStatusDialog(row: UserListItem, target: string): void {
  statusDialog.visible = true
  statusDialog.userId = row.id
  statusDialog.nickname = row.nickname
  statusDialog.target = target
  statusDialog.reason = ''
}

async function submitStatus(): Promise<void> {
  if (statusDialog.target === 'DISABLED' && statusDialog.reason.trim().length < 5) {
    ElMessage.warning('禁用原因不少于 5 个字')
    return
  }
  try {
    await userApi.updateUserStatus(statusDialog.userId, statusDialog.target, statusDialog.reason.trim() || undefined)
    ElMessage.success(statusDialog.target === 'DISABLED' ? '账号已禁用，令牌已作废' : '账号已启用')
    statusDialog.visible = false
    load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '操作失败')
  }
}

function openReviewDialog(item: ApplicationItem): void {
  reviewDialog.visible = true
  reviewDialog.application = item
  reviewDialog.expireHours = 0
  reviewDialog.reason = ''
}

async function submitReview(): Promise<void> {
  const item = reviewDialog.application
  if (!item) return
  if (reviewDialog.reason.trim().length > 0 && reviewDialog.reason.trim().length < 5) {
    ElMessage.warning('审批意见不少于 5 个字，或留空')
    return
  }
  try {
    await userApi.reviewApplication(
      item.id,
      'APPROVE',
      reviewDialog.reason.trim() || undefined,
      reviewDialog.expireHours > 0 ? reviewDialog.expireHours : undefined,
    )
    ElMessage.success(reviewDialog.expireHours > 0
      ? `已通过，${reviewDialog.expireHours} 小时后自动回收`
      : '已通过，该身份立即生效')
    reviewDialog.visible = false
    await Promise.all([loadApplications(), load()])
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '审核失败')
  }
}

async function review(item: ApplicationItem, decision: 'APPROVE' | 'REJECT'): Promise<void> {
  if (decision === 'APPROVE') {
    openReviewDialog(item)
    return
  }
  let reason = ''
  try {
    const result = await ElMessageBox.prompt('请填写驳回理由（不少于 5 字）', '驳回身份申请', {
      confirmButtonText: '驳回',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：可参与时段与任务安排不匹配',
    })
    reason = result.value ?? ''
  } catch {
    return
  }
  if (reason.trim().length < 5) {
    ElMessage.warning('驳回理由不少于 5 个字')
    return
  }
  try {
    await userApi.reviewApplication(item.id, decision, reason || undefined)
    ElMessage.success('已驳回')
    await Promise.all([loadApplications(), load()])
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '审核失败')
  }
}

onMounted(() => {
  load()
  loadApplications()
  loadAppeals()
})
</script>

<template>
  <div>
    <div class="toolbar">
      <input v-model="keyword" class="input" style="min-width: 200px" placeholder="学号 / 昵称" @keyup.enter="search" />
      <select v-model="statusFilter" class="select" style="min-width: 130px">
        <option value="">全部状态</option>
        <option value="ACTIVE">正常</option>
        <option value="PENDING">待验证</option>
        <option value="DISABLED">已禁用</option>
      </select>
      <select v-model="roleFilter" class="select" style="min-width: 150px">
        <option value="">全部角色</option>
        <option value="STUDENT">注册学生</option>
        <option value="ADOPTER">认养人</option>
        <option value="VOLUNTEER">志愿者</option>
        <option value="ANIMAL_ADMIN">动物管理员</option>
        <option value="SYS_ADMIN">系统管理员</option>
      </select>
      <button class="btn" type="button" @click="search">检索</button>
    </div>

    <div v-if="errorText" class="notice" style="margin-bottom: 12px">{{ errorText }}</div>

    <el-table :data="rows" v-loading="loading" stripe>
      <el-table-column prop="userNo" label="学号" width="130" />
      <el-table-column prop="nickname" label="昵称" width="120" />
      <el-table-column prop="dept" label="院系" min-width="150" />
      <el-table-column label="角色" min-width="170">
        <template #default="{ row }">
          <span v-for="role in row.roles" :key="role" class="tag gray" style="margin-right: 4px">
            {{ roleLabel(role) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="联系方式" width="130">
        <template #default="{ row }">{{ row.phoneMasked ?? '未填写' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <span class="tag" :class="{ warn: row.status === 'PENDING', danger: row.status === 'DISABLED', gray: row.status === 'ACTIVE' }">
            {{ statusLabel(row.status) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="160">
        <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <button
            v-if="row.status !== 'DISABLED'"
            class="btn sm ghost"
            type="button"
            @click="openStatusDialog(row, 'DISABLED')"
          >
            禁用
          </button>
          <button v-else class="btn sm ghost" type="button" @click="openStatusDialog(row, 'ACTIVE')">启用</button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      @current-change="load"
      @size-change="search"
    />

    <h2 style="margin: 24px 0 10px">待审身份申请</h2>
    <el-table :data="applications" stripe>
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column label="学号" width="130">
        <template #default="{ row }">{{ row.userNo || '—' }}</template>
      </el-table-column>
      <el-table-column label="申请身份" width="130">
        <template #default="{ row }">{{ row.roleLabel }}</template>
      </el-table-column>
      <el-table-column prop="reason" label="申请理由" min-width="240" />
      <el-table-column label="提交时间" width="170">
        <template #default="{ row }">{{ dateTime(row.appliedAt) }}</template>
      </el-table-column>
      <el-table-column label="到期时间" width="170">
        <template #default="{ row }">
          <span v-if="row.expireAt">{{ dateTime(row.expireAt) }}</span>
          <span v-else class="muted">永久</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <button class="btn sm" type="button" @click="review(row, 'APPROVE')">通过</button>
          <button class="btn sm ghost" type="button" style="margin-left: 6px" @click="review(row, 'REJECT')">驳回</button>
        </template>
      </el-table-column>
    </el-table>
    <div v-if="!applications.length" class="notice" style="margin-top: 12px">当前没有待审申请。</div>

    <h2 style="margin: 24px 0 10px">账号申诉</h2>
    <div class="toolbar" style="margin-bottom: 10px">
      <select v-model="appealStatus" class="select" style="min-width: 130px">
        <option value="">全部状态</option>
        <option value="PENDING">待处理</option>
        <option value="ACCEPTED">已通过</option>
        <option value="REJECTED">已驳回</option>
      </select>
      <button class="btn" type="button" @click="loadAppeals">检索</button>
    </div>
    <el-table :data="appeals" stripe>
      <el-table-column prop="userNo" label="学号" width="130" />
      <el-table-column prop="reason" label="申诉理由" min-width="220" />
      <el-table-column label="联系方式" width="140">
        <template #default="{ row }">{{ row.contact ?? '未留' }}</template>
      </el-table-column>
      <el-table-column label="提交时间" width="160">
        <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <span class="tag" :class="{ warn: row.status === 'PENDING', gray: row.status !== 'PENDING' }">
            {{ row.statusLabel }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="处理意见" min-width="160">
        <template #default="{ row }">{{ row.handleNote || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING'">
            <button class="btn sm" type="button" @click="reviewAppeal(row, 'APPROVE')">通过</button>
            <button class="btn sm ghost" type="button" style="margin-left: 6px" @click="reviewAppeal(row, 'REJECTED')">驳回</button>
          </template>
          <span v-else class="muted">已结案</span>
        </template>
      </el-table-column>
    </el-table>
    <div v-if="!appeals.length" class="notice" style="margin-top: 12px">当前没有账号申诉。</div>

    <el-dialog v-model="reviewDialog.visible" title="通过身份申请" width="480px">
      <p class="muted" style="margin-top: 0">
        申请人：{{ reviewDialog.application?.userNo || '—' }}
        · 申请身份 {{ reviewDialog.application?.roleLabel }}（申请单 #{{ reviewDialog.application?.id }}）。
        临时授权到期后由系统自动回收为"已过期"，期间该身份正常生效。
      </p>
      <div class="field">
        <label>授权时长</label>
        <select v-model.number="reviewDialog.expireHours" class="select">
          <option :value="0">永久授予</option>
          <option :value="24">临时授权 · 24 小时</option>
          <option :value="168">临时授权 · 7 天</option>
          <option :value="720">临时授权 · 30 天</option>
        </select>
      </div>
      <div class="field">
        <label>审批意见（可选，不少于 5 字）</label>
        <textarea v-model="reviewDialog.reason" class="textarea" placeholder="例如：材料齐全，同意加入周三投喂排班。" />
      </div>
      <template #footer>
        <button class="btn ghost" type="button" @click="reviewDialog.visible = false">取消</button>
        <button class="btn" type="button" style="margin-left: 8px" @click="submitReview">确认通过</button>
      </template>
    </el-dialog>

    <el-dialog v-model="statusDialog.visible" :title="statusDialog.target === 'DISABLED' ? '禁用账号' : '启用账号'" width="460px">
      <p class="muted" style="margin-top: 0">
        {{ statusDialog.target === 'DISABLED' ? '禁用后该用户所有已签发令牌立即失效，登录返回 30104。' : '启用后用户可重新登录。' }}
      </p>
      <div class="field">
        <label>{{ statusDialog.target === 'DISABLED' ? '禁用原因（不少于 5 字，写入操作日志）' : '备注（可选）' }}</label>
        <textarea v-model="statusDialog.reason" class="textarea" :placeholder="`账号：${statusDialog.nickname}`" />
      </div>
      <template #footer>
        <button class="btn ghost" type="button" @click="statusDialog.visible = false">取消</button>
        <button class="btn" type="button" style="margin-left: 8px" @click="submitStatus">确定</button>
      </template>
    </el-dialog>
  </div>
</template>
