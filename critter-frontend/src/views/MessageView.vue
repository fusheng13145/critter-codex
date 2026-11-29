<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as messagesApi from '@/api/messages'
import * as rescueApi from '@/api/rescue'
import { BizError } from '@/api/http'
import PageHero from '@/components/PageHero.vue'
import StatusTag from '@/components/StatusTag.vue'
import type { MessageCategoryCount, MessageItem, MessageUnreadCount, OrderDetail } from '@/api/types'
import { dateTime, messageTypeLabel, messageTypeTag, relativeTime } from '@/utils/format'
import { orderStatusLabel, reportTypeLabel } from '@/utils/domain'

/**
 * P08 消息中心：只承载发到当前账号的站内消息——按类型看未读、筛选已读、
 * 批量已读、按业务对象跳转。校园公告是面向全校的公开内容，走独立的
 * /notices 页面与侧栏菜单，不在本页混排。
 */

const router = useRouter()

const rows = ref<MessageItem[]>([])
const loading = ref(false)
const marking = ref(false)
const selected = ref<MessageItem[]>([])
const type = ref('')
const readFilter = ref('')
const page = reactive({ page: 1, size: 10, total: 0 })

const counts = ref<MessageUnreadCount>({
  adoptionExpiry: 0,
  donationProgress: 0,
  orderProgress: 0,
  approvalResult: 0,
  healthReminder: 0,
})

const totals = ref<MessageCategoryCount>({
  adoptionExpiry: 0,
  donationProgress: 0,
  orderProgress: 0,
  approvalResult: 0,
  healthReminder: 0,
})

const typeOptions = [
  { value: '', label: '全部类型' },
  { value: 'APPROVAL_RESULT', label: '审批结果' },
  { value: 'ADOPTION_EXPIRY', label: '认养到期' },
  { value: 'DONATION_PROGRESS', label: '募捐进度' },
  { value: 'ORDER_PROGRESS', label: '工单进展' },
  { value: 'HEALTH_REMINDER', label: '健康提醒' },
]

const cards = computed(() => [
  {
    type: 'APPROVAL_RESULT',
    label: '审批结果',
    desc: '认养审核、缴费与终止',
    count: totals.value.approvalResult,
    icon: '✓',
    tone: 'green',
  },
  {
    type: 'ADOPTION_EXPIRY',
    label: '认养到期',
    desc: '到期前提醒与释放',
    count: totals.value.adoptionExpiry,
    icon: '◷',
    tone: 'amber',
  },
  {
    type: 'DONATION_PROGRESS',
    label: '募捐进度',
    desc: '捐赠入账与项目进展',
    count: totals.value.donationProgress,
    icon: '¥',
    tone: 'blue',
  },
  {
    type: 'ORDER_PROGRESS',
    label: '工单进展',
    desc: '上报受理与处置反馈',
    count: totals.value.orderProgress,
    icon: '↗',
    tone: 'slate',
  },
  {
    type: 'HEALTH_REMINDER',
    label: '健康提醒',
    desc: '疫苗到期前三天提醒',
    count: totals.value.healthReminder,
    icon: '✚',
    tone: 'rose',
  },
])

const unreadTotal = computed(
  () =>
    counts.value.approvalResult +
    counts.value.adoptionExpiry +
    counts.value.donationProgress +
    counts.value.orderProgress +
    counts.value.healthReminder,
)

async function loadMessages(): Promise<void> {
  loading.value = true
  try {
    const data = await messagesApi.fetchMessages({
      type: type.value || undefined,
      readFlag: readFilter.value === '' ? undefined : readFilter.value === 'true',
      page: page.page,
      size: page.size,
    })
    rows.value = data.list
    page.total = data.page.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '消息列表加载失败')
  } finally {
    loading.value = false
  }
}

async function loadCounts(): Promise<void> {
  try {
    counts.value = await messagesApi.fetchUnreadCounts()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '未读数加载失败')
  }
}

async function loadTotals(): Promise<void> {
  try {
    totals.value = await messagesApi.fetchTotalCounts()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '消息分类统计加载失败')
  }
}

function selectType(value: string): void {
  type.value = type.value === value ? '' : value
  page.page = 1
  void loadMessages()
}

function changeFilter(): void {
  page.page = 1
  void loadMessages()
}

function changeSize(): void {
  page.page = 1
  void loadMessages()
}

function refresh(): void {
  void loadMessages()
  void loadCounts()
  void loadTotals()
}

function rowClassName({ row }: { row: MessageItem }): string {
  return row.readFlag ? '' : 'unread-row'
}

function handleSelectionChange(selection: MessageItem[]): void {
  selected.value = selection
}

async function markSelected(): Promise<void> {
  if (!selected.value.length) {
    ElMessage.warning('请先选择要标记的消息')
    return
  }
  marking.value = true
  try {
    const result = await messagesApi.markMessagesRead(selected.value.map((item) => item.id))
    if (result.failed.length) {
      ElMessage.warning(`已读 ${result.success} 条，${result.failed.length} 条失败`)
    } else {
      ElMessage.success(`已将 ${result.success} 条消息标记为已读`)
    }
    selected.value = []
    await Promise.all([loadMessages(), loadCounts(), loadTotals()])
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '标记已读失败')
  } finally {
    marking.value = false
  }
}

async function markOne(row: MessageItem): Promise<boolean> {
  if (row.readFlag) return true
  try {
    const result = await messagesApi.markMessagesRead([row.id])
    if (result.failed.length) {
      ElMessage.warning(result.failed[0]?.message ?? '标记已读失败')
      return false
    }
    row.readFlag = true
    await loadCounts()
    return true
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '标记已读失败')
    return false
  }
}

const BIZ_LABELS: Record<string, string> = {
  ADOPTION: '认养单',
  PROJECT: '募捐项目',
  RESCUE_ORDER: '救助工单',
  DONATION: '捐赠单',
  HEALTH_RECORD: '健康记录',
  ANIMAL: '动物档案',
}

const detailVisible = ref(false)
const current = ref<MessageItem | null>(null)
const orderDetail = ref<OrderDetail | null>(null)
const orderLoading = ref(false)
const orderError = ref('')

const bizLabel = computed(() =>
  current.value?.bizType ? (BIZ_LABELS[current.value.bizType] ?? current.value.bizType) : '—',
)

/**
 * 能直达的详情页只有认养：审批结果、认养到期点开就该看到那张认养单。
 * 募捐进度先留在消息详情里（用户在那里看项目编号），再由抽屉里的按钮进项目。
 */
const linkedTarget = computed<{ path: string; label: string } | null>(() => {
  const row = current.value
  if (!row?.bizId) return null
  if (row.bizType === 'ADOPTION') {
    return { path: `/adopt/${row.bizId}`, label: '打开认养详情' }
  }
  return null
})

/** 消息详情抽屉里的关联业务入口：项目按编号进详情，捐赠单落到个人中心的捐赠记录。 */
const detailAction = computed<{ path: string; label: string } | null>(() => {
  const row = current.value
  if (!row?.bizId) return null
  if (row.bizType === 'PROJECT') {
    return { path: `/projects/${row.bizId}`, label: '查看项目详情' }
  }
  if (row.bizType === 'DONATION') {
    return { path: '/me', label: '我的捐赠记录' }
  }
  if (row.bizType === 'ADOPTION') {
    return { path: `/adopt/${row.bizId}`, label: '打开认养详情' }
  }
  return null
})

async function openMessage(row: MessageItem): Promise<void> {
  current.value = row
  detailVisible.value = false
  orderDetail.value = null
  orderError.value = ''
  await markOne(row)
  const target = linkedTarget.value
  if (target) {
    await router.push(target.path)
    return
  }
  // 没有可跳转的业务页（工单、健康记录等）时，就地展开消息详情；
  // 工单再去 /orders/{no} 读当前状态与时间线，学生也能看到处理到哪一步。
  detailVisible.value = true
  if (row.type === 'ORDER_PROGRESS' && row.bizType === 'RESCUE_ORDER' && row.bizId) {
    orderLoading.value = true
    try {
      orderDetail.value = await rescueApi.fetchOrder(row.bizId)
    } catch (error) {
      orderError.value = error instanceof BizError ? error.message : '工单详情加载失败'
    } finally {
      orderLoading.value = false
    }
  }
}

async function goLinked(): Promise<void> {
  const target = detailAction.value
  if (!target) return
  detailVisible.value = false
  await router.push(target.path)
}

onMounted(async () => {
  await Promise.all([loadMessages(), loadCounts(), loadTotals()])
})
</script>

<template>
  <div>
    <PageHero title="消息中心">
      <template #actions>
        <el-tag type="warning" effect="plain">未读 {{ unreadTotal }} 条</el-tag>
        <el-button :loading="loading" @click="refresh">刷新</el-button>
      </template>
    </PageHero>

    <div class="message-grid">
      <button
        v-for="card in cards"
        :key="card.type"
        class="message-card"
        :class="[card.tone, { active: type === card.type }]"
        type="button"
        @click="selectType(card.type)"
      >
        <span class="message-icon">{{ card.icon }}</span>
        <span class="message-copy">
          <b>{{ card.label }}</b>
          <small>{{ card.desc }}</small>
        </span>
        <span class="message-count">
          <strong>{{ card.count }}</strong>
          <small>条</small>
        </span>
      </button>
    </div>

    <section class="card">
      <div class="card-head">
        <div class="toolbar">
          <el-select v-model="type" placeholder="全部类型" style="width: 150px" @change="changeFilter">
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <el-select v-model="readFilter" placeholder="全部消息" style="width: 130px" @change="changeFilter">
            <el-option label="全部消息" value="" />
            <el-option label="仅未读" value="false" />
            <el-option label="仅已读" value="true" />
          </el-select>
          <span class="muted">共 {{ page.total }} 条</span>
        </div>
        <div class="head-actions">
          <el-button :disabled="!selected.length" :loading="marking" @click="markSelected">
            标记已读{{ selected.length ? `（${selected.length}）` : '' }}
          </el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        row-key="id"
        :row-class-name="rowClassName"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="46" />
        <el-table-column label="类型" width="112">
          <template #default="{ row }">
            <el-tag :type="messageTypeTag(row.type)" effect="plain">
              {{ messageTypeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="消息" min-width="260">
          <template #default="{ row }">
            <button class="message-title" :class="{ unread: !row.readFlag }" type="button" @click="openMessage(row)">
              <span v-if="!row.readFlag" class="dot" />
              {{ row.title }}
            </button>
            <div v-if="row.bizId" class="biz-no mono">{{ row.bizType }} / {{ row.bizId }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.readFlag ? 'info' : 'warning'" size="small" effect="plain">
              {{ row.readFlag ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="150">
          <template #default="{ row }">
            <span :title="row.createdAt">{{ relativeTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="86" fixed="right">
          <template #default="{ row }">
            <button class="link-btn" type="button" @click="openMessage(row)">查看</button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="page.page"
          v-model:page-size="page.size"
          :total="page.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadMessages"
          @size-change="changeSize"
        />
      </div>

    </section>

    <el-drawer v-model="detailVisible" title="消息详情" size="520px" append-to-body>
      <div v-if="current" class="msg-detail">
        <div class="msg-meta">
          <el-tag :type="messageTypeTag(current.type)" effect="plain">
            {{ messageTypeLabel(current.type) }}
          </el-tag>
          <el-tag :type="current.readFlag ? 'info' : 'warning'" size="small" effect="plain">
            {{ current.readFlag ? '已读' : '未读' }}
          </el-tag>
          <span class="muted">{{ relativeTime(current.createdAt) }}</span>
        </div>

        <h2 class="msg-title">{{ current.title }}</h2>

        <dl class="msg-facts">
          <div><dt>送达时间</dt><dd>{{ dateTime(current.createdAt) }}</dd></div>
          <div v-if="current.readAt"><dt>阅读时间</dt><dd>{{ dateTime(current.readAt) }}</dd></div>
          <div>
            <dt>关联对象</dt>
            <dd>
              {{ bizLabel }}
              <span v-if="current.bizId"> / <span class="mono">{{ current.bizId }}</span></span>
            </dd>
          </div>
        </dl>

        <section
          v-if="current.type === 'ORDER_PROGRESS' && current.bizType === 'RESCUE_ORDER'"
          class="msg-block"
        >
          <div v-if="orderLoading" class="muted">工单加载中…</div>
          <div v-else-if="orderError" class="notice">{{ orderError }}</div>
          <template v-else-if="orderDetail">
            <div class="msg-block-head">
              <span class="mono">{{ orderDetail.orderNo }}</span>
              <StatusTag :code="orderDetail.status" :label="orderStatusLabel(orderDetail.status)" />
            </div>
            <div class="msg-line">{{ reportTypeLabel(orderDetail.type) }} · {{ orderDetail.pointName }}</div>
            <div class="msg-line muted">
              上报单 {{ orderDetail.reportNo }} · 处置时限 {{ dateTime(orderDetail.deadlineAt) }}
            </div>
            <p class="msg-desc">{{ orderDetail.description }}</p>
            <ol v-if="orderDetail.timeline.length" class="msg-timeline">
              <li v-for="item in orderDetail.timeline" :key="item.at + item.action">
                <span class="mono">{{ dateTime(item.at) }}</span>
                <span>{{ item.actionLabel }}</span>
                <span v-if="item.note" class="muted">· {{ item.note }}</span>
              </li>
            </ol>
          </template>
        </section>

        <div class="msg-actions">
          <button v-if="detailAction" class="btn" type="button" @click="goLinked">
            {{ detailAction.label }}
          </button>
          <button class="btn ghost" type="button" @click="detailVisible = false">关闭</button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.message-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.message-card {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 94px;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--panel);
  box-shadow: var(--shadow);
  text-align: left;
  cursor: pointer;
  transition: transform 0.16s ease, border-color 0.16s ease;
}

.message-card:hover,
.message-card.active {
  transform: translateY(-2px);
  border-color: var(--accent);
}

.message-icon {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: var(--accent-soft);
  color: var(--accent);
  font-size: 18px;
  flex: 0 0 auto;
}

.message-card.amber .message-icon {
  background: #fbf1dc;
  color: #9a6a13;
}

.message-card.blue .message-icon {
  background: #e6effa;
  color: #2c5f96;
}

.message-card.slate .message-icon {
  background: #eef1f3;
  color: #53636b;
}

.message-card.rose .message-icon {
  background: #fbe9ec;
  color: #a34b5c;
}

.message-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 4px;
}

.message-copy b {
  font-size: 14px;
}

.message-copy small {
  color: var(--muted);
  font-size: 11px;
}

.message-card strong {
  font-size: 26px;
  font-weight: 600;
  color: var(--accent);
}

.message-count {
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
  flex: 0 0 auto;
}

.message-count small {
  color: var(--muted);
  font-size: 11px;
}

.toolbar,
.head-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.message-title {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
  text-align: left;
}

.message-title:hover {
  color: var(--accent);
}

.message-title.unread {
  font-weight: 600;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #c97920;
  flex: 0 0 auto;
}

.biz-no {
  margin-top: 4px;
  font-size: 11px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin: 14px 0;
}

.link-btn {
  border: 0;
  background: transparent;
  color: var(--accent);
  cursor: pointer;
  padding: 0;
}

.link-btn:hover {
  text-decoration: underline;
}

:deep(.unread-row) {
  background: #fffdf7;
}

.msg-detail {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.msg-meta {
  display: flex;
  gap: 8px;
  align-items: center;
}

.msg-title {
  margin: 0;
  font-size: 19px;
  line-height: 1.5;
}

.msg-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 20px;
  margin: 0;
  padding: 14px 0;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.msg-facts dt {
  margin-bottom: 3px;
  color: var(--muted);
  font-size: 11px;
}

.msg-facts dd {
  margin: 0;
  font-size: 13px;
  word-break: break-all;
}

.msg-block {
  padding: 14px;
  border-radius: var(--radius-sm);
  background: var(--chip);
}

.msg-block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.msg-line {
  font-size: 13px;
  line-height: 1.6;
}

.msg-desc {
  margin: 10px 0 0;
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.msg-timeline {
  margin: 10px 0 0;
  padding-left: 16px;
  font-size: 12px;
  line-height: 1.8;
}

.msg-actions {
  display: flex;
  gap: 10px;
  margin-top: 4px;
}

@media (max-width: 1180px) {
  .message-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 980px) {
  .message-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 620px) {
  .message-grid {
    grid-template-columns: 1fr;
  }

  .card-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
