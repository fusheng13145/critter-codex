<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as fileApi from '@/api/file'
import { BizError } from '@/api/http'
import AuthImage from '@/components/AuthImage.vue'
import PageHero from '@/components/PageHero.vue'
import SectionTabs from '@/components/SectionTabs.vue'
import PageState from '@/components/PageState.vue'
import { ARCHIVE_TABS } from '@/constants/navigation'
import { dateTime } from '@/utils/format'
import type { FileMeta } from '@/api/types'

/**
 * 素材审核队列（动物管理员业务后台）。
 * 公开照片 ANIMAL_PUBLIC、项目封面 PROJECT_COVER 需审核通过才在公开页出现；
 * 通过后公开可见，驳回立即下架。接口角色兜底为 ANIMAL_ADMIN。
 */

const BIZ_TYPE_LABELS: Record<string, string> = {
  ANIMAL_PUBLIC: '公开照片',
  PROJECT_COVER: '项目封面',
  PROJECT_SETTLEMENT: '结项附件',
  REPORT_PHOTO: '上报照片',
  TASK_CHECKIN: '志愿打卡',
  PATROL: '巡查照片',
  EXPENSE_VOUCHER: '支出凭证',
  ADOPTION_PAYMENT: '认养缴费凭证',
  SIGHTING: '目击照片',
  GENERAL: '通用附件',
}

const BIZ_TYPE_OPTIONS = Object.entries(BIZ_TYPE_LABELS).map(([value, label]) => ({ value, label }))

const AUDIT_STATUS_LABELS: Record<string, string> = {
  PENDING: '待审核',
  PASSED: '已通过',
  REJECTED: '已驳回',
}

const query = reactive({ auditStatus: 'PENDING', bizType: '' })
const rows = ref<FileMeta[]>([])
const loading = ref(false)
const errorText = ref('')

function bizTypeLabel(code: string): string {
  return BIZ_TYPE_LABELS[code] ?? code
}

function auditStatusLabel(code: string): string {
  return AUDIT_STATUS_LABELS[code] ?? code
}

function formatSize(size: number): string {
  if (!size) return '—'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

async function load(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    rows.value = await fileApi.fetchAuditQueue({
      auditStatus: query.auditStatus || undefined,
      bizType: query.bizType || undefined,
    })
  } catch (error) {
    errorText.value = error instanceof BizError ? error.message : '素材队列加载失败'
  } finally {
    loading.value = false
  }
}

async function audit(row: FileMeta, decision: 'PASS' | 'REJECTED'): Promise<void> {
  if (decision === 'REJECTED') {
    try {
      await ElMessageBox.confirm(`驳回后该附件将立即从公开页下架，确认驳回「${row.name}」？`, '驳回素材', {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return
    }
  }
  try {
    await fileApi.auditFile(row.fileId, decision)
    ElMessage.success(decision === 'PASS' ? '已通过，素材公开可见' : '已驳回，素材已下架')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '审核失败')
  }
}

onMounted(load)
</script>

<template>
  <div>
    <PageHero title="素材审核">
      <template #actions>
        <button class="btn ghost" type="button" :disabled="loading" @click="load">刷新</button>
      </template>
    </PageHero>

    <SectionTabs :items="ARCHIVE_TABS" />

    <div class="toolbar">
      <select v-model="query.auditStatus" class="select" @change="load">
        <option value="">全部状态</option>
        <option value="PENDING">待审核</option>
        <option value="PASSED">已通过</option>
        <option value="REJECTED">已驳回</option>
      </select>
      <select v-model="query.bizType" class="select" @change="load">
        <option value="">全部类型</option>
        <option v-for="item in BIZ_TYPE_OPTIONS" :key="item.value" :value="item.value">{{ item.label }}</option>
      </select>
      <span class="muted result-count">共 {{ rows.length }} 条 · 当前筛选</span>
    </div>

    <PageState :loading="loading" :error="errorText" :empty="!rows.length" empty-text="当前筛选没有待处理素材">
      <el-table :data="rows" stripe>
        <el-table-column label="预览" width="90">
          <template #default="{ row }">
            <div class="thumb">
              <AuthImage v-if="row.mime.startsWith('image/')" :file-id="row.fileId" :alt="row.name" />
              <span v-else class="pdf-badge">{{ row.mime.includes('pdf') ? 'PDF' : '附件' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="文件名" min-width="180" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">{{ bizTypeLabel(row.bizType) }}</template>
        </el-table-column>
        <el-table-column label="关联编号" width="150">
          <template #default="{ row }">
            <span class="mono">{{ row.bizId ?? '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="大小" width="100">
          <template #default="{ row }">{{ formatSize(row.size) }}</template>
        </el-table-column>
        <el-table-column label="上传时间" width="160">
          <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="tag" :class="{
              warn: row.auditStatus === 'PENDING',
              gray: row.auditStatus === 'PASSED',
              danger: row.auditStatus === 'REJECTED',
            }">
              {{ auditStatusLabel(row.auditStatus) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <template v-if="row.auditStatus === 'PENDING'">
              <button class="btn sm" type="button" @click="audit(row, 'PASS')">通过</button>
              <button class="btn sm ghost" type="button" style="margin-left: 6px" @click="audit(row, 'REJECTED')">驳回</button>
            </template>
            <span v-else class="muted">已结案</span>
          </template>
        </el-table-column>
      </el-table>
    </PageState>
  </div>
</template>

<style scoped>
.result-count {
  margin-left: auto;
  font-size: 11px;
}

.thumb {
  width: 64px;
  height: 64px;
  border-radius: var(--radius-sm);
  overflow: hidden;
  border: 1px solid var(--line);
}

.pdf-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 12px;
  letter-spacing: 1px;
  color: var(--muted);
  background: var(--chip);
}
</style>
