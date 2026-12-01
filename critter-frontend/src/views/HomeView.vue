<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as statsApi from '@/api/stats'
import * as logApi from '@/api/log'
import * as userApi from '@/api/user'
import * as fileApi from '@/api/file'
import * as noticesApi from '@/api/notices'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PageHero from '@/components/PageHero.vue'
import MetricCard from '@/components/MetricCard.vue'
import PanelCard from '@/components/PanelCard.vue'
import PageState from '@/components/PageState.vue'
import BarChart from '@/components/BarChart.vue'
import { actionLabel, dateTime, moneyShort, noticeCategoryLabel, noticeCategoryTag, relativeTime, roleLabel, statusLabel } from '@/utils/format'
import type { AppealView, ApplicationItem, BiologyStats, EfficiencyStats, FundStats, LogItem, NoticeItem } from '@/api/types'

/**
 * P01 工作台：数字全部来自后端接口，没有假图。
 * 两类管理员职责不同，工作台口径也分开：
 *  - 系统管理员：用户、身份申请、操作日志等治理视角；
 *  - 动物管理员：档案、绝育、认养、资金与业务待办等业务视角。
 * 学生看到的是自己的生物统计面，这是权限与职责差异，不是缺数据。
 */

const auth = useAuthStore()
const router = useRouter()

const biology = ref<BiologyStats | null>(null)
const fund = ref<FundStats | null>(null)
const efficiency = ref<EfficiencyStats | null>(null)
const logs = ref<LogItem[]>([])
const loading = ref(true)
const denied = ref('')

/** 系统管理员视角：用户规模与待审身份申请。 */
const usersTotal = ref(0)
const usersActive = ref(0)
const usersDisabled = ref(0)
const pendingApplications = ref<ApplicationItem[]>([])
const appealRows = ref<AppealView[]>([])
const failedLogsTotal = ref(0)

/** 动物管理员视角：待审素材数量。 */
const pendingMedia = ref(0)

/** 公告速递：公开接口，置顶优先由后端排序，工作台只取前 5 条。 */
const notices = ref<NoticeItem[]>([])

const monthPoints = computed(() =>
  (biology.value?.months ?? []).map((item) => ({
    label: `${Number(item.month.slice(5))}月`,
    value: item.newAnimals,
  })),
)

const currentMonthNew = computed(() => biology.value?.months.at(-1)?.newAnimals ?? 0)

const pendingAppeals = computed(() =>
  pendingApplications.value.filter((item) => item.status === 'PENDING'),
)

const pendingAppealCount = computed(() =>
  appealRows.value.filter((item) => item.status === 'PENDING').length,
)

const today = new Date()
const monthRaised = computed(() => {
  const prefix = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`
  const row = fund.value?.byMonth.find((item) => item.month === prefix)
  return row?.raisedAmount ?? 0
})

/** 待办只给"哪一类、多少件、去哪处理"，判定依据留在对应列表页。 */
interface Todo {
  label: string
  count: number
  to: string
  urgent: boolean
}

const todos = computed<Todo[]>(() => {
  if (!efficiency.value) return []
  const items: Todo[] = []
  if (efficiency.value.reports.pending > 0) {
    items.push({ label: '上报待受理', count: efficiency.value.reports.pending, to: '/report?tab=queue', urgent: true })
  }
  if (efficiency.value.orders.timeout > 0) {
    items.push({ label: '救助工单超时', count: efficiency.value.orders.timeout, to: '/orders', urgent: true })
  }
  if (efficiency.value.pendingExpenses > 0) {
    items.push({ label: '支出待复核', count: efficiency.value.pendingExpenses, to: '/expenses', urgent: false })
  }
  if (efficiency.value.pendingAdoptions > 0) {
    items.push({ label: '认养待审核', count: efficiency.value.pendingAdoptions, to: '/adopt', urgent: false })
  }
  if (pendingMedia.value > 0) {
    items.push({ label: '素材待审核', count: pendingMedia.value, to: '/media', urgent: false })
  }
  return items
})

async function load(): Promise<void> {
  loading.value = true
  denied.value = ''

  // 系统管理员走用户 / 申请 / 日志治理视角，不拉动物业务统计；其余角色走生物统计面。
  if (auth.isSystemAdmin) {
    try {
      const [all, active, disabled, appeals, appealList] = await Promise.all([
        userApi.fetchUsers({ page: 1, size: 1 }),
        userApi.fetchUsers({ page: 1, size: 1, status: 'ACTIVE' }),
        userApi.fetchUsers({ page: 1, size: 1, status: 'DISABLED' }),
        userApi.fetchPendingApplications(),
        userApi.fetchAppeals(),
      ])
      usersTotal.value = all.page.total
      usersActive.value = active.page.total
      usersDisabled.value = disabled.page.total
      pendingApplications.value = appeals
      appealRows.value = appealList
    } catch (error) {
      denied.value = error instanceof BizError ? error.message : '用户数据加载失败'
    }

    try {
      const [recent, failed] = await Promise.all([
        logApi.fetchLogs({ page: 1, size: 5 }),
        logApi.fetchLogs({ page: 1, size: 1, result: 'FAIL' }),
      ])
      logs.value = recent.list
      failedLogsTotal.value = failed.page.total
    } catch {
      logs.value = []
    }
  } else {
    try {
      biology.value = await statsApi.fetchBiology()
    } catch (error) {
      denied.value = error instanceof BizError ? error.message : '统计数据加载失败'
    }

    // 资金概览与待办队列只服务动物管理员的业务受理，系统管理员不加载。
    if (auth.isAnimalAdmin) {
      try {
        fund.value = await statsApi.fetchFund()
      } catch (error) {
        denied.value = error instanceof BizError ? error.message : '资金统计加载失败'
      }
      try {
        efficiency.value = await statsApi.fetchEfficiency()
      } catch (error) {
        denied.value = error instanceof BizError ? error.message : '待办统计加载失败'
      }
      try {
        const pending = await fileApi.fetchAuditQueue({ auditStatus: 'PENDING' })
        pendingMedia.value = pending.length
      } catch {
        pendingMedia.value = 0
      }
    }
  }
  // 公告为公开内容，所有角色都在工作台看到置顶优先的最新公告；加载失败不阻断工作台。
  try {
    const noticePage = await noticesApi.fetchNotices({ page: 1, size: 5 })
    notices.value = noticePage.list
  } catch {
    notices.value = []
  }
  loading.value = false
}

function openNotice(row: NoticeItem): void {
  void router.push(`/notices/${row.noticeId}`)
}

onMounted(load)
</script>

<template>
  <div>
    <PageHero title="工作台">
      <template #actions>
        <button v-if="auth.isSystemAdmin" class="btn" type="button" @click="router.push('/admin')">后台管理</button>
        <button v-else-if="auth.isAnimalAdmin" class="btn" type="button" @click="router.push('/report?tab=queue')">业务受理</button>
        <button v-else class="btn" type="button" @click="router.push('/report')">上报</button>
      </template>
    </PageHero>

    <div v-if="denied" class="notice" style="margin-bottom: 16px">{{ denied }}</div>

    <div class="metrics">
      <!-- 系统管理员：用户与治理视角 -->
      <template v-if="auth.isSystemAdmin">
        <MetricCard
          label="注册用户"
          :value="loading ? '—' : String(usersTotal)"
          sub="正常账号"
          :sub-strong="String(usersActive)"
        />
        <MetricCard
          label="已禁用"
          :value="loading ? '—' : String(usersDisabled)"
          sub="账号处置"
        />
        <MetricCard
          label="待审申请"
          :value="loading ? '—' : String(pendingAppeals.length)"
          sub="身份叠加"
        />
        <MetricCard
          label="待处理申诉"
          :value="loading ? '—' : String(pendingAppealCount)"
          sub="账号救济"
        />
        <MetricCard
          label="失败日志"
          :value="loading ? '—' : String(failedLogsTotal)"
          sub="需排查"
        />
        <MetricCard
          label="最近日志"
          :value="loading ? '—' : String(logs.length)"
          sub="近 5 条记录"
        />
      </template>

      <!-- 动物管理员：动物与活动业务视角 -->
      <template v-else-if="auth.isAnimalAdmin">
        <MetricCard
          label="在册生物"
          :value="loading ? '—' : String(biology?.total ?? 0)"
          sub="本月新增"
          :sub-strong="loading ? '' : `+${currentMonthNew}`"
        />
        <MetricCard
          label="已绝育"
          :value="loading ? '—' : String(biology?.neuteredCount ?? 0)"
          sub="覆盖率"
          :sub-strong="loading ? '' : `${biology?.neuteredRate ?? 0}%`"
        />
        <MetricCard
          label="生效认养"
          :value="loading ? '—' : String(biology?.activeAdoptions ?? 0)"
          sub="覆盖率"
          :sub-strong="loading ? '' : `${biology?.adoptionCoverage ?? 0}%`"
        />
        <MetricCard
          label="本月入账"
          :value="loading ? '—' : moneyShort(monthRaised)"
          sub="已支出"
          :sub-strong="moneyShort(fund?.summary.spentAmount ?? 0)"
        />
      </template>

      <!-- 普通角色：个人生物统计面 -->
      <template v-else>
        <MetricCard
          label="在册生物"
          :value="loading ? '—' : String(biology?.total ?? 0)"
          sub="本月新增"
          :sub-strong="loading ? '' : `+${currentMonthNew}`"
        />
        <MetricCard
          label="已绝育"
          :value="loading ? '—' : String(biology?.neuteredCount ?? 0)"
          sub="覆盖率"
          :sub-strong="loading ? '' : `${biology?.neuteredRate ?? 0}%`"
        />
        <MetricCard
          label="生效认养"
          :value="loading ? '—' : String(biology?.activeAdoptions ?? 0)"
          sub="覆盖率"
          :sub-strong="loading ? '' : `${biology?.adoptionCoverage ?? 0}%`"
        />
        <MetricCard label="群体 / 出现记录" :value="`${biology?.groupCount ?? 0} / ${biology?.occurrenceCount ?? 0}`" />
      </template>
    </div>

    <!-- 公告速递：置顶优先，点击进入详情；全部公告在内容页查看 -->
    <PanelCard title="公告速递" style="margin-bottom: 16px">
      <template #extra>
        <button class="btn sm ghost" type="button" @click="router.push('/notices')">查看全部 →</button>
      </template>
      <PageState :empty="notices.length === 0">
        <ul class="list">
          <li v-for="row in notices" :key="row.noticeId" class="notice-row" @click="openNotice(row)">
            <span class="dot" :class="{ orange: row.pinned }" />
            <span class="grow">
              <el-tag v-if="row.pinned" type="danger" size="small" effect="plain">置顶</el-tag>
              <el-tag :type="noticeCategoryTag(row.category)" size="small" effect="plain">
                {{ noticeCategoryLabel(row.category) }}
              </el-tag>
              <span class="notice-title">{{ row.title }}</span>
            </span>
            <span class="time">{{ dateTime(row.publishedAt) }}</span>
          </li>
        </ul>
      </PageState>
    </PanelCard>

    <!-- 系统管理员：待审申请 + 操作日志 -->
    <div v-if="auth.isSystemAdmin" class="grid2 align-start">
      <PanelCard title="待审身份申请">
        <PageState :empty="pendingAppeals.length === 0">
          <ul class="list">
            <li v-for="item in pendingAppeals" :key="item.id">
              <span class="dot" />
              <span class="grow">
                <span class="tag gray">{{ item.userNo || '—' }}</span>
                <span class="muted" style="font-size: 12px">· {{ roleLabel(item.roleCode) }} · {{ dateTime(item.appliedAt) }}</span>
                <br />
                <span class="muted" style="font-size: 12px">{{ item.reason ?? '—' }}</span>
              </span>
              <button class="btn sm ghost" type="button" @click="router.push('/admin')">去审核</button>
            </li>
          </ul>
        </PageState>
      </PanelCard>

      <PanelCard title="最近操作日志">
        <ul class="list">
          <li v-for="item in logs" :key="item.id">
            <span class="dot" :class="{ gray: item.result !== 'SUCCESS' }" />
            <span class="grow">
              {{ actionLabel(item.action) }} · {{ item.bizType }}/{{ item.bizId ?? '—' }}
              <span v-if="item.result !== 'SUCCESS'" class="tag danger" style="margin-left: 6px">
                失败 {{ item.failCode }}
              </span>
            </span>
            <span class="time">{{ relativeTime(item.createdAt) }}</span>
          </li>
          <li v-if="!logs.length">
            <span class="dot gray" />
            <span class="grow muted">—</span>
          </li>
        </ul>
      </PanelCard>
    </div>

    <!-- 动物管理员：档案趋势 + 业务待办 -->
    <div v-else-if="auth.isAnimalAdmin" class="grid2 align-start">
      <PanelCard title="近半年新增档案">
        <BarChart v-if="monthPoints.length" :points="monthPoints" :alt-from="3" />
        <PageState v-else :empty="true" />
      </PanelCard>
      <PanelCard title="待办">
        <PageState :empty="todos.length === 0">
          <ul class="list">
            <li v-for="item in todos" :key="item.label">
              <span class="dot" :class="{ gray: !item.urgent }" />
              <span class="grow">{{ item.label }}</span>
              <b class="count">{{ item.count }}</b>
              <button class="btn sm ghost" type="button" @click="router.push(item.to)">处理</button>
            </li>
          </ul>
        </PageState>
      </PanelCard>
    </div>

    <!-- 普通角色：档案趋势 + 状态分布 -->
    <div v-else class="grid2 align-start">
      <PanelCard title="近半年新增档案">
        <BarChart v-if="monthPoints.length" :points="monthPoints" :alt-from="3" />
        <PageState v-else :empty="true" />
      </PanelCard>
      <PanelCard title="状态分布">
        <div class="grid3" style="margin: 0">
          <div v-for="slice in (biology?.byStatus ?? []).filter((item) => item.count > 0)" :key="slice.status">
            <div style="display: flex; justify-content: space-between; font-size: 12px; color: var(--muted)">
              <span>{{ statusLabel(slice.status) }}</span>
              <span>{{ slice.count }}</span>
            </div>
            <div class="progress">
              <i :style="{ width: `${Math.round((slice.count / Math.max(1, biology?.total ?? 1)) * 100)}%` }" />
            </div>
          </div>
        </div>
      </PanelCard>
    </div>
  </div>
</template>

<style scoped>
.notice-row {
  cursor: pointer;
  transition: background-color 0.16s ease;
  border-radius: 8px;
}

.notice-row:hover {
  background: var(--accent-soft);
}

.notice-row .dot.orange {
  background: #c97920;
}

.notice-title {
  margin-left: 6px;
  font-size: 14px;
  color: var(--ink);
}
</style>
