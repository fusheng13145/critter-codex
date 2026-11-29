<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as maintenanceApi from '@/api/maintenance'
import { BizError } from '@/api/http'

/**
 * 平台维护（FR-SYS-04，仅系统管理员）：
 *  - 备份：整库 SQL 导出下载；
 *  - 重置：回到演示基线，前端二次确认，后端再校验 confirm 标记。
 */

const backingUp = ref(false)
const resetting = ref(false)

function saveBlob(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

function backupName(): string {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}-${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`
  return `critter-codex-backup-${stamp}.sql`
}

async function downloadBackup(): Promise<void> {
  backingUp.value = true
  try {
    const blob = await maintenanceApi.downloadBackup()
    saveBlob(blob, backupName())
    ElMessage.success('备份 SQL 已开始下载')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '备份失败，请检查数据库连接')
  } finally {
    backingUp.value = false
  }
}

async function resetDemo(): Promise<void> {
  try {
    await ElMessageBox.confirm(
      '重置将清空当前业务数据并恢复到演示基线，此操作不可撤销。建议先下载备份。确认继续吗？',
      '重置演示数据',
      { confirmButtonText: '确认重置', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  resetting.value = true
  try {
    await maintenanceApi.resetDemoData()
    ElMessage.success('演示数据已重置为基线')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '重置失败，请检查数据库连接')
  } finally {
    resetting.value = false
  }
}
</script>

<template>
  <div class="maintenance">
    <div class="card block">
      <h3>数据库备份</h3>
      <p class="muted desc">导出当前整库为 SQL 脚本，供迁移或回滚留存。下载文件不包含在线连接，仅作离线备份。</p>
      <button class="btn" type="button" :disabled="backingUp" @click="downloadBackup">
        {{ backingUp ? '备份中…' : '下载备份 SQL' }}
      </button>
    </div>

    <div class="card block danger-block">
      <h3>演示数据重置</h3>
      <p class="muted desc">清空当前业务数据并重新导入演示基线脚本，回到初始演示状态。该操作不可撤销，操作前请先备份。</p>
      <button class="btn ghost danger" type="button" :disabled="resetting" @click="resetDemo">
        {{ resetting ? '重置中…' : '二次确认后重置' }}
      </button>
    </div>
  </div>
</template>

<style scoped>
.maintenance {
  display: grid;
  gap: 16px;
  max-width: 640px;
}

.block {
  padding: 18px;
}

.block h3 {
  margin-bottom: 6px;
}

.desc {
  margin-bottom: 14px;
  font-size: 13px;
  line-height: 1.7;
}

.danger-block {
  border-color: var(--danger-soft);
}

.btn.danger {
  color: var(--danger);
  border-color: var(--danger-soft);
}
</style>
