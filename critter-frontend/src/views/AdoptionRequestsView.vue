<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as requestsApi from '@/api/adoptionRequests'
import { BizError } from '@/api/http'
import PageHero from '@/components/PageHero.vue'
import SectionTabs from '@/components/SectionTabs.vue'
import { ADOPT_TABS } from '@/constants/navigation'
import { useAuthStore } from '@/stores/auth'
import type { AdoptionRequestView, AdoptionRequestStatus } from '@/api/types'
import {
  adoptionRequestStatusLabel,
  adoptionRequestStatusType,
  dateTime,
  toOffsetIso,
} from '@/utils/format'

/** C-07 离校领养申请：学生查看我的申请，管理员审核、确认离校并登记回访。 */

const auth = useAuthStore()
const isAdmin = computed(() => auth.isAnimalAdmin)

const rows = ref<AdoptionRequestView[]>([])
const loading = ref(false)
const statusFilter = ref<AdoptionRequestStatus | ''>('')
const page = reactive({ page: 1, size: 10, total: 0 })

const statusOptions: { value: AdoptionRequestStatus | ''; label: string }[] = [
  { value: '', label: '全部状态' },
  { value: 'PENDING_AUDIT', label: '待审核' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'ADOPTED', label: '已离校领养' },
]

const auditVisible = ref(false)
const auditTarget = ref<AdoptionRequestView | null>(null)
const auditForm = reactive({ decision: 'APPROVE' as 'APPROVE' | 'REJECT', reason: '' })
const auditing = ref(false)

const revisitVisible = ref(false)
const revisitTarget = ref<AdoptionRequestView | null>(null)
const revisitForm = reactive({ visitedAt: null as Date | null, note: '' })
const revisiting = ref(false)

async function load(): Promise<void> {
  loading.value = true
  try {
    const fetcher = isAdmin.value ? requestsApi.fetchAdminRequests : requestsApi.fetchMyRequests
    const data = await fetcher({
      status: statusFilter.value || undefined,
      page: page.page,
      size: page.size,
    })
    rows.value = data.list
    page.total = data.page.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '领养申请加载失败')
  } finally {
    loading.value = false
  }
}

function onPage(next: number): void {
  page.page = next
  load()
}

function onFilter(): void {
  page.page = 1
  load()
}

function openAudit(row: AdoptionRequestView): void {
  auditTarget.value = row
  auditForm.decision = 'APPROVE'
  auditForm.reason = ''
  auditVisible.value = true
}

async function submitAudit(): Promise<void> {
  if (!auditTarget.value) return
  const reason = auditForm.reason.trim()
  if (auditForm.decision === 'REJECT' && !reason) {
    ElMessage.warning('驳回理由必填')
    return
  }
  auditing.value = true
  try {
    await requestsApi.auditRequest(auditTarget.value.requestNo, {
      approve: auditForm.decision === 'APPROVE',
      reason: reason || undefined,
    })
    auditVisible.value = false
    ElMessage.success(auditForm.decision === 'APPROVE' ? '审核已通过' : '已驳回该申请')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '审核失败')
  } finally {
    auditing.value = false
  }
}

async function confirmAdopted(row: AdoptionRequestView): Promise<void> {
  await ElMessageBox.confirm(
    `确认 ${row.animalName || row.animalCode} 已由申请人领养离校？确认后动物状态将置为已领养。`,
    '确认领养离校',
    { confirmButtonText: '确认离校', cancelButtonText: '取消', type: 'warning' },
  ).catch(() => null)
  try {
    await requestsApi.confirmAdopted(row.requestNo)
    ElMessage.success('已确认领养离校')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '操作失败')
  }
}

function openRevisit(row: AdoptionRequestView): void {
  revisitTarget.value = row
  revisitForm.visitedAt = new Date()
  revisitForm.note = ''
  revisitVisible.value = true
}

async function submitRevisit(): Promise<void> {
  if (!revisitTarget.value) return
  if (!revisitForm.visitedAt) {
    ElMessage.warning('请选择回访时间')
    return
  }
  if (!revisitForm.note.trim()) {
    ElMessage.warning('请填写回访记录')
    return
  }
  revisiting.value = true
  try {
    await requestsApi.addRevisit(revisitTarget.value.requestNo, {
      visitedAt: toOffsetIso(revisitForm.visitedAt),
      note: revisitForm.note.trim(),
    })
    revisitVisible.value = false
    ElMessage.success('回访记录已登记')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '回访登记失败')
  } finally {
    revisiting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <PageHero title="领养申请与回访" />

    <SectionTabs :items="ADOPT_TABS" />

    <div class="card">
      <div class="toolbar">
        <select v-model="statusFilter" class="select" @change="onFilter">
          <option v-for="item in statusOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <span class="muted">共 {{ page.total }} 条</span>
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="requestNo" label="申请编号" min-width="140" />
        <el-table-column label="动物" min-width="150">
          <template #default="{ row }">{{ row.animalName || '未命名' }} · {{ row.animalCode }}</template>
        </el-table-column>
        <el-table-column v-if="isAdmin" label="申请人" min-width="120">
          <template #default="{ row }">{{ row.applicantName || '—' }}</template>
        </el-table-column>
        <el-table-column label="居住说明" min-width="180">
          <template #default="{ row }">
            <div>{{ row.housingNote }}</div>
            <div class="muted" style="font-size: 12px">联系方式：{{ row.contact }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="adoptionRequestStatusType(row.status)" effect="light">
              {{ adoptionRequestStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="回访" width="90">
          <template #default="{ row }">{{ row.revisits.length }}/3</template>
        </el-table-column>
        <el-table-column label="提交时间" width="150">
          <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column v-if="isAdmin" label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING_AUDIT'">
              <el-button size="small" type="primary" @click="openAudit(row)">审核</el-button>
            </template>
            <template v-else-if="row.status === 'APPROVED'">
              <el-button size="small" type="warning" @click="confirmAdopted(row)">确认离校</el-button>
            </template>
            <template v-else-if="row.status === 'ADOPTED'">
              <el-button
                size="small"
                type="primary"
                :disabled="row.revisits.length >= 3"
                @click="openRevisit(row)"
              >
                登记回访
              </el-button>
            </template>
            <span v-else class="muted small">已办结</span>
          </template>
        </el-table-column>
        <el-table-column v-if="!isAdmin" label="回访记录" min-width="180">
          <template #default="{ row }">
            <div v-if="row.revisits.length" class="muted" style="font-size: 12px">
              第 {{ row.revisits.length }} 轮 · {{ dateTime(row.revisits[row.revisits.length - 1].visitedAt) }}
            </div>
            <span v-else class="muted small">—</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          layout="prev, pager, next"
          :current-page="page.page"
          :page-size="page.size"
          :total="page.total"
          @current-change="onPage"
        />
      </div>
    </div>

    <el-dialog v-model="auditVisible" title="审核领养申请" width="460px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="审核结论">
          <el-radio-group v-model="auditForm.decision">
            <el-radio value="APPROVE">通过</el-radio>
            <el-radio value="REJECT">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="auditForm.decision === 'REJECT'" label="驳回理由" required>
          <el-input v-model="auditForm.reason" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditing" @click="submitAudit">提交审核</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="revisitVisible" title="登记领养回访" width="460px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="回访时间" required>
          <el-date-picker v-model="revisitForm.visitedAt" type="datetime" format="YYYY-MM-DD HH:mm" class="full" />
        </el-form-item>
        <el-form-item label="回访记录（生活状况、适应情况等）" required>
          <el-input v-model="revisitForm.note" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="revisitVisible = false">取消</el-button>
        <el-button type="primary" :loading="revisiting" @click="submitRevisit">保存回访</el-button>
      </template>
    </el-dialog>
  </div>
</template>
