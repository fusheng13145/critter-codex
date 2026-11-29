<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as rosterApi from '@/api/rosters'
import { BizError } from '@/api/http'
import { dateTime } from '@/utils/format'
import type { RosterImportResult, RosterItem } from '@/api/types'

/**
 * 后台 · 学籍名单。
 * 注册服务只按 user_no 比对，因此这里既是“放行入口”也是“挡人入口”：
 * 新增/导入后学生才能注册；删除已注册学生的名单不会回收账号。
 */

interface ParsedRow {
  rowNo: number
  userNo: string
  name: string
  dept: string
  grade: string
  reason: string
}

const rows = ref<RosterItem[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const keyword = ref('')
const deptFilter = ref('')
const gradeFilter = ref('')
const loading = ref(false)
const errorText = ref('')

const form = reactive({
  visible: false,
  editingId: 0,
  userNo: '',
  name: '',
  dept: '',
  grade: '',
})
const saving = ref(false)

const importDialog = reactive({
  visible: false,
  batch: '',
  fileName: '',
  rows: [] as ParsedRow[],
})
const importing = ref(false)
const importResult = ref<RosterImportResult | null>(null)

const userNoPattern = /^[0-9A-Za-z-]{1,20}$/
const gradePattern = /^\d{4}$/

async function load(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    const data = await rosterApi.fetchRosters({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined,
      dept: deptFilter.value.trim() || undefined,
      grade: gradeFilter.value.trim() || undefined,
    })
    rows.value = data.list
    total.value = data.page.total
  } catch (error) {
    errorText.value = error instanceof BizError ? error.message : '学籍名单加载失败'
  } finally {
    loading.value = false
  }
}

function search(): void {
  page.value = 1
  load()
}

function openCreate(): void {
  form.visible = true
  form.editingId = 0
  form.userNo = ''
  form.name = ''
  form.dept = ''
  form.grade = ''
}

function openEdit(row: RosterItem): void {
  form.visible = true
  form.editingId = row.id
  form.userNo = row.userNo
  form.name = row.name
  form.dept = row.dept ?? ''
  form.grade = row.grade ?? ''
}

function validateForm(): string {
  const userNo = form.userNo.trim()
  const name = form.name.trim()
  if (!userNoPattern.test(userNo)) return '学号需为 1—20 位数字、字母或连字符'
  if (!name) return '姓名不能为空'
  if (name.length > 32) return '姓名过长'
  if (form.dept.trim().length > 64) return '学院名称过长'
  if (form.grade.trim() && !gradePattern.test(form.grade.trim())) return '年级需为 4 位数字'
  return ''
}

async function submitForm(): Promise<void> {
  const reason = validateForm()
  if (reason) {
    ElMessage.warning(reason)
    return
  }
  saving.value = true
  try {
    if (form.editingId) {
      await rosterApi.updateRoster(form.editingId, {
        name: form.name.trim(),
        dept: form.dept.trim() || undefined,
        grade: form.grade.trim() || undefined,
      })
      ElMessage.success('名单已更新')
    } else {
      await rosterApi.createRoster({
        userNo: form.userNo.trim(),
        name: form.name.trim(),
        dept: form.dept.trim() || undefined,
        grade: form.grade.trim() || undefined,
      })
      ElMessage.success('已加入学籍名单，该学号现在可以注册')
    }
    form.visible = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function remove(row: RosterItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定从名单移除 ${row.userNo}（${row.name}）吗？删除后该学号不能再注册；已注册账号不受影响。`,
      '移除学籍名单',
      { confirmButtonText: '确认移除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await rosterApi.deleteRoster(row.id)
    ElMessage.success(`已移除 ${row.userNo}`)
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '移除失败')
  }
}

function openImport(): void {
  importDialog.visible = true
  importDialog.batch = ''
  importDialog.fileName = ''
  importDialog.rows = []
  importResult.value = null
}

function closeImport(): void {
  importDialog.visible = false
  importDialog.fileName = ''
  importDialog.rows = []
  importResult.value = null
}

function resetImport(): void {
  importDialog.fileName = ''
  importDialog.rows = []
  importResult.value = null
}

function splitCsvLine(line: string, delimiter: string): string[] {
  const cells: string[] = []
  let value = ''
  let quoted = false
  for (let i = 0; i < line.length; i += 1) {
    const char = line[i]
    if (char === '"') {
      if (quoted && line[i + 1] === '"') {
        value += '"'
        i += 1
      } else {
        quoted = !quoted
      }
    } else if (char === delimiter && !quoted) {
      cells.push(value)
      value = ''
    } else {
      value += char
    }
  }
  cells.push(value)
  return cells.map((item) => item.trim().replace(/^"|"$/g, ''))
}

function validateParsedRow(rowNo: number, userNo: string, name: string, dept: string, grade: string): ParsedRow {
  const normalizedNo = userNo.trim()
  const normalizedName = name.trim()
  let reason = ''
  if (!userNoPattern.test(normalizedNo)) reason = '学号需为 1—20 位数字、字母或连字符'
  else if (!normalizedName) reason = '姓名不能为空'
  else if (normalizedName.length > 32) reason = '姓名过长'
  else if (dept.trim().length > 64) reason = '学院名称过长'
  else if (grade.trim() && !gradePattern.test(grade.trim())) reason = '年级需为 4 位数字'
  return {
    rowNo,
    userNo: normalizedNo,
    name: normalizedName,
    dept: dept.trim(),
    grade: grade.trim(),
    reason,
  }
}

async function onFileChange(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/\.(csv|txt)$/i.test(file.name)) {
    ElMessage.warning('只支持 CSV 或 TXT 文件')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('文件不能超过 2MB')
    return
  }
  const text = await file.text()
  const lines = text.replace(/^\uFEFF/, '').split(/\r?\n/).filter((line) => line.trim())
  if (!lines.length) {
    ElMessage.warning('文件里没有可导入的内容')
    return
  }
  const delimiter = lines[0].includes('\t') ? '\t' : lines[0].includes(',') ? ',' : '，'
  const first = splitCsvLine(lines[0], delimiter)
  const dataLines = ['学号', 'userno', 'user_no'].includes(first[0]?.toLowerCase())
    ? lines.slice(1)
    : lines
  if (!dataLines.length) {
    ElMessage.warning('文件只有表头，没有学生数据')
    return
  }
  if (dataLines.length > 1000) {
    ElMessage.warning('单次最多导入 1000 条')
    return
  }
  const parsed = dataLines.map((line, index) => {
    const cells = splitCsvLine(line, delimiter)
    return validateParsedRow(index + 1, cells[0] ?? '', cells[1] ?? '', cells[2] ?? '', cells[3] ?? '')
  })
  importDialog.fileName = file.name
  importDialog.rows = parsed
  importResult.value = null
  const invalid = parsed.filter((item) => item.reason).length
  if (invalid) ElMessage.warning(`已读取 ${parsed.length} 行，其中 ${invalid} 行需要修正`)
}

async function submitImport(): Promise<void> {
  if (!importDialog.rows.length) {
    ElMessage.warning('请先选择名单文件')
    return
  }
  if (importResult.value) {
    closeImport()
    return
  }
  const validRows = importDialog.rows.filter((item) => !item.reason)
  const invalidRows = importDialog.rows.filter((item) => item.reason)
  if (!validRows.length) {
    importResult.value = {
      created: 0,
      skipped: 0,
      invalid: invalidRows.length,
      errors: invalidRows.map((item) => ({ rowNo: item.rowNo, userNo: item.userNo, reason: item.reason })),
    }
    ElMessage.warning(`没有可导入的行，${invalidRows.length} 行需要先修正`)
    return
  }
  importing.value = true
  try {
    const result = await rosterApi.importRosters({
      items: validRows.map((item) => ({
        userNo: item.userNo,
        name: item.name,
        dept: item.dept || undefined,
        grade: item.grade || undefined,
      })),
      importedBatch: importDialog.batch.trim() || undefined,
    })
    importResult.value = {
      ...result,
      invalid: result.invalid + invalidRows.length,
      errors: [
        ...result.errors,
        ...invalidRows.map((item) => ({ rowNo: item.rowNo, userNo: item.userNo, reason: item.reason })),
      ],
    }
    await load()
    ElMessage.success(`导入完成：新增 ${result.created} 条，跳过 ${result.skipped} 条，失败 ${importResult.value.invalid} 条`)
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '导入失败')
  } finally {
    importing.value = false
  }
}

function downloadTemplate(): void {
  const content = '\uFEFF学号,姓名,学院,年级\n2023010112,许砚,生物技术学院,2023\n'
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = '学籍名单导入模板.csv'
  link.click()
  URL.revokeObjectURL(url)
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <input
        v-model="keyword"
        class="input"
        style="min-width: 200px"
        placeholder="学号 / 姓名"
        @keyup.enter="search"
      />
      <input v-model="deptFilter" class="input" style="min-width: 150px" placeholder="学院" @keyup.enter="search" />
      <input v-model="gradeFilter" class="input" style="min-width: 100px" placeholder="年级" @keyup.enter="search" />
      <button class="btn" type="button" @click="search">检索</button>
      <button class="btn ghost" type="button" @click="openCreate">新增学生</button>
      <button class="btn ghost" type="button" @click="openImport">批量导入</button>
    </div>

    <div v-if="errorText" class="notice" style="margin-bottom: 12px">{{ errorText }}</div>

    <el-table :data="rows" stripe>
      <el-table-column prop="userNo" label="学号" width="160" />
      <el-table-column prop="name" label="姓名" width="140" />
      <el-table-column prop="dept" label="学院" min-width="180">
        <template #default="{ row }">{{ row.dept || '—' }}</template>
      </el-table-column>
      <el-table-column prop="grade" label="年级" width="90">
        <template #default="{ row }">{{ row.grade || '—' }}</template>
      </el-table-column>
      <el-table-column prop="importedBatch" label="导入批次" width="160">
        <template #default="{ row }">{{ row.importedBatch || '手工' }}</template>
      </el-table-column>
      <el-table-column label="加入时间" width="170">
        <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <button class="btn sm ghost" type="button" @click="openEdit(row)">编辑</button>
          <button class="btn sm ghost" type="button" style="margin-left: 6px" @click="remove(row)">移除</button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="!loading && !rows.length" class="notice" style="margin-top: 12px">
      当前筛选没有名单记录。
    </div>

    <el-pagination
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      @current-change="load"
      @size-change="search"
    />

    <el-dialog v-model="form.visible" :title="form.editingId ? '编辑学籍名单' : '新增学生'" width="520px">
      <div class="field-row">
        <div class="field">
          <label>学号</label>
          <input v-model="form.userNo" class="input" :disabled="!!form.editingId" placeholder="1—20 位数字/字母/连字符" />
        </div>
        <div class="field">
          <label>姓名</label>
          <input v-model="form.name" class="input" placeholder="学生姓名" />
        </div>
      </div>
      <div class="field-row">
        <div class="field">
          <label>学院</label>
          <input v-model="form.dept" class="input" placeholder="如 计算机学院" />
        </div>
        <div class="field">
          <label>年级</label>
          <input v-model="form.grade" class="input" placeholder="如 2024" />
        </div>
      </div>
      <template #footer>
        <button class="btn ghost" type="button" @click="form.visible = false">取消</button>
        <button class="btn" type="button" style="margin-left: 8px" :disabled="saving" @click="submitForm">
          {{ saving ? '保存中…' : '保存' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="importDialog.visible"
      title="批量导入学籍名单"
      width="760px"
      @closed="resetImport"
    >
      <div class="toolbar" style="margin-bottom: 10px">
        <label class="btn ghost" style="cursor: pointer">
          选择 CSV/TXT 文件
          <input
            class="hidden-file-input"
            type="file"
            accept=".csv,.txt"
            @change="onFileChange"
          />
        </label>
        <span class="muted" style="align-self: center">{{ importDialog.fileName || '未选择文件' }}</span>
        <button class="btn ghost" type="button" @click="downloadTemplate">下载 CSV 模板</button>
      </div>
      <div class="field">
        <label>导入批次（可选）</label>
        <input v-model="importDialog.batch" class="input" placeholder="如 2026级新生；不填自动记为 MANUAL-日期" />
      </div>
      <p class="muted" style="margin: 0 0 10px">
        文件格式：学号、姓名、学院、年级，一行一人；支持 CSV/TXT，单次最多 1000 条。已存在的学号会自动跳过。
      </p>

      <div v-if="importDialog.rows.length" class="notice" style="margin-bottom: 10px">
        已读取 {{ importDialog.rows.length }} 行
        <template v-if="importDialog.fileName">（{{ importDialog.fileName }}）</template>
      </div>

      <el-table v-if="importDialog.rows.length" :data="importDialog.rows.slice(0, 8)" size="small" stripe>
        <el-table-column prop="rowNo" label="行" width="56" />
        <el-table-column prop="userNo" label="学号" width="140" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="dept" label="学院" min-width="150" />
        <el-table-column prop="grade" label="年级" width="80" />
        <el-table-column label="校验" min-width="180">
          <template #default="{ row }">
            <span v-if="row.reason" class="tag danger">{{ row.reason }}</span>
            <span v-else class="tag gray">可导入</span>
          </template>
        </el-table-column>
      </el-table>
      <p v-if="importDialog.rows.length > 8" class="muted" style="margin: 6px 0 0">
        仅预览前 8 行；提交时按全部 {{ importDialog.rows.length }} 行处理。
      </p>

      <div v-if="importResult" class="notice" style="margin-top: 12px">
        新增 {{ importResult.created }} 条，跳过重复 {{ importResult.skipped }} 条，失败 {{ importResult.invalid }} 条。
      </div>
      <el-table v-if="importResult?.errors.length" :data="importResult.errors" size="small" stripe style="margin-top: 10px">
        <el-table-column prop="rowNo" label="行" width="56" />
        <el-table-column prop="userNo" label="学号" width="140" />
        <el-table-column prop="reason" label="失败原因" min-width="220" />
      </el-table>

      <template #footer>
        <button class="btn ghost" type="button" @click="closeImport">取消</button>
        <button class="btn" type="button" style="margin-left: 8px" :disabled="importing" @click="submitImport">
          {{ importing ? '导入中…' : importResult ? '完成' : '确认导入' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.hidden-file-input {
  display: none;
}

.toolbar .muted {
  margin-left: 2px;
}

/* 导入预览里的失败原因可能较长，允许换行，不裁字。 */
:deep(.el-table .tag) {
  white-space: normal;
  line-height: 1.45;
  text-align: left;
}
</style>
