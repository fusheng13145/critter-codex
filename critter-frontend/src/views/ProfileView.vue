<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as userApi from '@/api/user'
import * as fundApi from '@/api/fund'
import * as interactionApi from '@/api/interactions'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PageHero from '@/components/PageHero.vue'
import PanelCard from '@/components/PanelCard.vue'
import { actionLabel, dateTime, money, roleLabel, statusLabel } from '@/utils/format'
import { donationStatusLabel } from '@/utils/domain'
import type {
  ApplicationItem,
  DonationSummary,
  FollowSummaryView,
  LoginLogItem,
  Profile,
} from '@/api/types'

/**
 * P11 个人中心：资料卡、改密、身份申请与关注/捐赠记录。
 * 退出登录只留在顶栏头像菜单，本页不重复提供入口；登录日志只给系统管理员看，
 * 学生与动物管理员的个人中心不加载这块。
 * 改密成功后旧令牌立即失效（服务端 min-iat 机制），所以这里主动退出并回登录页，
 * 而不是让用户在下一次请求时莫名收到 401。
 */

const auth = useAuthStore()
const router = useRouter()

const profile = ref<Profile | null>(null)
const applications = ref<ApplicationItem[]>([])
const loginLogs = ref<LoginLogItem[]>([])
const savingProfile = ref(false)
const savingPassword = ref(false)
const submittingApply = ref(false)
const errorText = ref('')
const donations = ref<DonationSummary[]>([])
const donationsLoading = ref(false)
const donationsError = ref('')
const follows = ref<FollowSummaryView[]>([])
const followBusy = ref(0)
const certificateBusy = ref('')

const profileForm = reactive({ nickname: '', school: '', dept: '', phone: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const applyForm = reactive({ roleCode: 'VOLUNTEER', reason: '', availableSlots: '' })

/** 三个表单均以弹窗形式触发，顶层页面只保留只读资料与记录列表。 */
const profileVisible = ref(false)
const passwordVisible = ref(false)
const applyVisible = ref(false)

function openProfile(): void {
  profileForm.nickname = profile.value?.nickname ?? ''
  profileForm.school = profile.value?.school ?? ''
  profileForm.dept = profile.value?.dept ?? ''
  profileForm.phone = profile.value?.phone ?? ''
  profileVisible.value = true
}

function openPassword(): void {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirm = ''
  passwordVisible.value = true
}

function openApply(): void {
  applyForm.reason = ''
  applyForm.availableSlots = ''
  applyVisible.value = true
}

/** 账号申诉：与登录页共用同一公开接口，这里方便登录用户对处理结果提出异议。 */
const appealForm = reactive({ reason: '', contact: '', message: '', submitted: false })
const submittingAppeal = ref(false)
const appealVisible = ref(false)

function openAppeal(): void {
  appealVisible.value = true
}

/** 已提交结果视图下再次发起：清空内容回到填表态。 */
function resetAppeal(): void {
  appealForm.submitted = false
  appealForm.reason = ''
  appealForm.contact = ''
  appealForm.message = ''
}

const roleTags = computed(() => profile.value?.roles ?? [])

async function load(): Promise<void> {
  try {
    const data = await userApi.fetchProfile()
    profile.value = data
    profileForm.nickname = data.nickname
    profileForm.school = data.school ?? ''
    profileForm.dept = data.dept ?? ''
    profileForm.phone = data.phone ?? ''
    applications.value = await userApi.fetchMyApplications()
    // 登录日志只在系统管理员的个人中心出现；学生与动物管理员不看这一块。
    if (auth.isSystemAdmin) {
      loginLogs.value = await userApi.fetchLoginLogs(10)
    }
  } catch (error) {
    errorText.value = error instanceof BizError ? error.message : '个人资料加载失败'
  }
}

async function saveProfile(): Promise<void> {
  if (profileForm.nickname.trim().length < 2) {
    ElMessage.warning('昵称至少 2 个字')
    return
  }
  savingProfile.value = true
  try {
    const updated = await userApi.updateProfile({
      nickname: profileForm.nickname.trim(),
      school: profileForm.school.trim() || null,
      dept: profileForm.dept.trim() || null,
      phone: profileForm.phone.trim() || null,
    })
    profile.value = updated
    profileVisible.value = false
    ElMessage.success('资料已更新')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    savingProfile.value = false
  }
}

async function savePassword(): Promise<void> {
  if (passwordForm.newPassword !== passwordForm.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (passwordForm.newPassword.length < 8) {
    ElMessage.warning('新密码至少 8 位，且需含字母与数字')
    return
  }
  savingPassword.value = true
  try {
    await userApi.changePassword(passwordForm.oldPassword, passwordForm.newPassword)
    ElMessage.success('密码已更新，请用新密码重新登录')
    await auth.logout()
    router.replace({ name: 'login' })
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '修改失败')
  } finally {
    savingPassword.value = false
  }
}

async function submitApply(): Promise<void> {
  if (applyForm.reason.trim().length < 10) {
    ElMessage.warning('申请理由不少于 10 个字')
    return
  }
  submittingApply.value = true
  try {
    await userApi.applyRole({
      roleCode: applyForm.roleCode,
      reason: applyForm.reason.trim(),
      availableSlots: applyForm.roleCode === 'VOLUNTEER' ? applyForm.availableSlots.trim() : undefined,
    })
    ElMessage.success('申请已提交，等待管理员审核')
    applyVisible.value = false
    applyForm.reason = ''
    applyForm.availableSlots = ''
    applications.value = await userApi.fetchMyApplications()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '提交失败')
  } finally {
    submittingApply.value = false
  }
}

async function loadFollows(): Promise<void> {
  try {
    const result = await interactionApi.fetchMyFollows({ page: 1, size: 50 })
    follows.value = result.list
  } catch {
    follows.value = []
  }
}

function goFollow(row: FollowSummaryView): void {
  if (row.bizType === 'ANIMAL') {
    router.push({ name: 'animal-detail', params: { id: row.bizId } })
  } else {
    router.push({ name: 'project-detail', params: { id: row.bizId } })
  }
}

async function unfollowFollow(row: FollowSummaryView): Promise<void> {
  if (followBusy.value) return
  followBusy.value = row.followId
  try {
    await interactionApi.unfollowTarget(row.followId)
    follows.value = follows.value.filter((item) => item.followId !== row.followId)
    ElMessage.success('已取消关注')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '取消关注失败')
  } finally {
    followBusy.value = 0
  }
}

async function loadDonations(): Promise<void> {
  donationsLoading.value = true
  donationsError.value = ''
  try {
    const result = await fundApi.fetchMyDonations({ page: 1, size: 10 })
    donations.value = result.list
  } catch (error) {
    donationsError.value = error instanceof BizError ? error.message : '我的捐赠加载失败'
  } finally {
    donationsLoading.value = false
  }
}

async function downloadCertificate(row: DonationSummary): Promise<void> {
  if (certificateBusy.value) return
  certificateBusy.value = row.donationNo
  try {
    const blob = await fundApi.fetchDonationCertificate(row.donationNo)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `捐赠证书-${row.donationNo}.pdf`
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '证书下载失败')
  } finally {
    certificateBusy.value = ''
  }
}

async function submitAppeal(): Promise<void> {
  if (!profile.value) return
  if (appealForm.reason.trim().length < 5) {
    ElMessage.warning('请填写至少 5 个字的申诉理由')
    return
  }
  submittingAppeal.value = true
  try {
    const result = await userApi.submitAppeal({
      userNo: profile.value.userNo,
      reason: appealForm.reason.trim(),
      contact: appealForm.contact.trim() || undefined,
    })
    appealForm.submitted = true
    appealForm.message = result.message
    ElMessage.success('申诉已提交')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '提交失败，请稍后重试')
  } finally {
    submittingAppeal.value = false
  }
}

async function confirmLogout(): Promise<void> {
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '退出', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  await auth.logout()
  router.replace({ name: 'login' })
}

onMounted(async () => {
  await load()
  await Promise.all([loadDonations(), loadFollows()])
})
</script>

<template>
  <div>
    <PageHero title="个人中心">
      <template #actions>
        <button class="btn ghost" type="button" @click="confirmLogout">退出登录</button>
      </template>
    </PageHero>

    <div v-if="errorText" class="notice" style="margin-bottom: 16px">{{ errorText }}</div>

    <div class="card panel-gap">
      <div class="profile-head profile-card">
        <div class="avatar-lg">{{ auth.avatarText }}</div>
        <div class="ident">
          <h1>
            {{ profile?.nickname ?? '—' }}
            <span class="mono uid">{{ profile?.userNo }}</span>
            <span
              class="tag"
              :class="profile?.status === 'DISABLED' ? 'danger' : profile?.status === 'ACTIVE' ? '' : 'gray'"
            >{{ statusLabel(profile?.status) }}</span>
          </h1>
          <div class="role-line">
            <span v-for="role in roleTags" :key="role" class="tag gray">{{ roleLabel(role) }}</span>
          </div>
          <div class="ident-actions">
            <button class="btn sm" type="button" @click="openProfile">编辑资料</button>
            <button class="btn sm ghost" type="button" @click="openPassword">修改密码</button>
            <button class="btn sm ghost" type="button" @click="openAppeal">账号申诉</button>
          </div>
        </div>
        <div class="since">
          <span class="muted">注册于</span>
          <span>{{ dateTime(profile?.createdAt) }}</span>
        </div>
      </div>

      <dl class="profile-facts">
        <div><dt>学校</dt><dd>{{ profile?.school || '未填写' }}</dd></div>
        <div><dt>学院</dt><dd>{{ profile?.dept || '未填写' }}</dd></div>
        <div><dt>邮箱</dt><dd>{{ profile?.email || '—' }}</dd></div>
        <div><dt>手机号（本人可见）</dt><dd>{{ profile?.phone || '未填写' }}</dd></div>
      </dl>
    </div>

    <div class="grid2 align-start panel-gap">
      <PanelCard title="我的身份申请">
        <template #extra>
          <button v-if="!auth.isSystemAdmin" class="btn sm ghost" type="button" @click="openApply">申请身份</button>
          <span v-else class="muted small">系统管理员只负责审批</span>
        </template>
        <ul class="list">
          <li v-for="item in applications" :key="item.id">
            <span class="dot" :class="{ gray: item.status !== 'GRANTED' }" />
            <div class="grow">
              <div class="row-line">
                <b>{{ item.roleLabel }}</b>
                <span
                  class="tag"
                  :class="{ gray: item.status === 'PENDING', danger: item.status === 'REJECTED' }"
                >{{ statusLabel(item.status) }}</span>
                <span class="time">{{ dateTime(item.appliedAt) }}</span>
              </div>
              <div class="sub">{{ item.reason ?? '—' }}</div>
              <div v-if="item.status === 'GRANTED' && item.expireAt" class="sub">
                临时授权至 {{ dateTime(item.expireAt) }}
              </div>
            </div>
          </li>
          <li v-if="!applications.length">
            <span class="dot gray" />
            <span class="grow muted">还没有申请记录</span>
          </li>
        </ul>
      </PanelCard>

      <PanelCard title="我的关注">
        <ul class="list">
          <li v-for="row in follows" :key="row.followId" class="follow-row">
            <span class="dot" />
            <span class="tag gray">{{ row.bizType === 'ANIMAL' ? '动物' : '项目' }}</span>
            <button class="btn sm link target" type="button" :title="row.targetName || row.bizId" @click="goFollow(row)">
              {{ row.targetName || row.bizId }}
            </button>
            <span class="time">{{ dateTime(row.createdAt) }}</span>
            <button
              class="btn sm ghost unfollow"
              type="button"
              :disabled="followBusy === row.followId"
              @click="unfollowFollow(row)"
            >取消关注</button>
          </li>
          <li v-if="!follows.length">
            <span class="dot gray" />
            <span class="grow muted">还没有关注的动物或项目</span>
          </li>
        </ul>
      </PanelCard>
    </div>

    <PanelCard title="我的捐赠" class="panel-gap">
      <div v-if="donationsError" class="notice">{{ donationsError }}</div>
      <div v-else-if="donationsLoading" class="muted" style="padding: 8px 0">捐赠记录加载中…</div>
      <table v-else class="native">
        <thead>
          <tr>
            <th>捐赠单号</th>
            <th>项目</th>
            <th>金额</th>
            <th>状态</th>
            <th>登记时间</th>
            <th style="width: 104px">凭证</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in donations" :key="row.donationNo">
            <td class="mono">{{ row.donationNo }}</td>
            <td>{{ row.projectName }}</td>
            <td><b>{{ money(row.amount) }}</b></td>
            <td>
              <div class="donation-status">
                <span
                  class="tag"
                  :class="{ danger: row.status === 'ABNORMAL', gray: row.status === 'PENDING_VERIFY' }"
                >
                  {{ donationStatusLabel(row.status) }}
                </span>
                <span v-if="row.abnormalReason" class="abnormal-reason">{{ row.abnormalReason }}</span>
              </div>
            </td>
            <td class="muted small">{{ dateTime(row.createdAt) }}</td>
            <td>
              <button
                v-if="row.status === 'VERIFIED'"
                class="btn sm link"
                type="button"
                :disabled="certificateBusy === row.donationNo"
                @click="downloadCertificate(row)"
              >
                {{ certificateBusy === row.donationNo ? '生成中…' : '电子凭证' }}
              </button>
              <span v-else class="muted small cert-note">入账后可下载</span>
            </td>
          </tr>
          <tr v-if="!donations.length">
            <td colspan="6" class="muted">还没有捐赠记录</td>
          </tr>
        </tbody>
      </table>

    </PanelCard>

    <PanelCard v-if="auth.isSystemAdmin" title="登录日志">
      <table class="native">
        <thead>
          <tr>
            <th>时间</th>
            <th>动作</th>
            <th>结果</th>
            <th>来源 IP</th>
            <th>追踪号</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="log in loginLogs" :key="log.id">
            <td>{{ dateTime(log.createdAt) }}</td>
            <td>{{ actionLabel(log.action) }}</td>
            <td>
              <span class="tag" :class="{ danger: log.result !== 'SUCCESS', gray: log.result === 'SUCCESS' }">
                {{ log.result === 'SUCCESS' ? '成功' : '失败' }}
              </span>
            </td>
            <td class="mono">{{ log.ip ?? '—' }}</td>
            <td class="mono">{{ log.requestId ?? '—' }}</td>
          </tr>
          <tr v-if="!loginLogs.length">
            <td colspan="5" class="muted">暂无记录</td>
          </tr>
        </tbody>
      </table>
    </PanelCard>

    <el-dialog
      :model-value="profileVisible"
      title="编辑资料"
      width="520px"
      append-to-body
      @update:model-value="profileVisible = $event"
    >
      <div class="field">
        <label>昵称</label>
        <input v-model="profileForm.nickname" class="input" maxlength="16" autocomplete="off" />
      </div>
      <div class="field">
        <label>学校</label>
        <input v-model="profileForm.school" class="input" maxlength="64" placeholder="例如 江苏大学" autocomplete="off" />
      </div>
      <div class="field">
        <label>学院</label>
        <input v-model="profileForm.dept" class="input" maxlength="64" placeholder="例如 计算机学院" autocomplete="off" />
      </div>
      <div class="field">
        <label>手机号（可选，加密存储）</label>
        <input v-model="profileForm.phone" class="input" placeholder="11 位手机号" maxlength="11" autocomplete="off" />
      </div>
      <template #footer>
        <button class="btn ghost" type="button" @click="profileVisible = false">取消</button>
        <button class="btn" type="button" :disabled="savingProfile" @click="saveProfile">
          {{ savingProfile ? '保存中…' : '保存资料' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog
      :model-value="passwordVisible"
      title="修改密码"
      width="520px"
      append-to-body
      @update:model-value="passwordVisible = $event"
    >
      <div class="field">
        <label>原密码</label>
        <input v-model="passwordForm.oldPassword" class="input" type="password" autocomplete="current-password" />
      </div>
      <div class="field">
        <label>新密码（8—32 位，含字母与数字）</label>
        <input v-model="passwordForm.newPassword" class="input" type="password" autocomplete="new-password" />
      </div>
      <div class="field">
        <label>确认新密码</label>
        <input v-model="passwordForm.confirm" class="input" type="password" autocomplete="new-password" />
      </div>
      <template #footer>
        <button class="btn ghost" type="button" @click="passwordVisible = false">取消</button>
        <button class="btn" type="button" :disabled="savingPassword" @click="savePassword">
          {{ savingPassword ? '提交中…' : '更新密码' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog
      :model-value="applyVisible"
      title="申请叠加身份"
      width="520px"
      append-to-body
      @update:model-value="applyVisible = $event"
    >
      <div class="field">
        <label>申请身份</label>
        <select v-model="applyForm.roleCode" class="select">
          <option value="VOLUNTEER">志愿者（可接志愿任务）</option>
          <option value="ADOPTER">认养人（可提交云认养申请）</option>
        </select>
      </div>
      <div v-if="applyForm.roleCode === 'VOLUNTEER'" class="field">
        <label>可参与时段</label>
        <input v-model="applyForm.availableSlots" class="input" placeholder="例如 周三下午 / 周六上午" />
      </div>
      <div class="field">
        <label>申请理由（不少于 10 字）</label>
        <textarea v-model="applyForm.reason" class="textarea" placeholder="例如：希望参与校园流浪猫的绝育与投喂排班。" />
      </div>
      <template #footer>
        <button class="btn ghost" type="button" @click="applyVisible = false">取消</button>
        <button class="btn" type="button" :disabled="submittingApply" @click="submitApply">
          {{ submittingApply ? '提交中…' : '提交申请' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog
      :model-value="appealVisible"
      title="账号申诉"
      width="520px"
      append-to-body
      @update:model-value="appealVisible = $event"
    >
      <template v-if="appealForm.submitted">
        <div class="notice" style="margin-bottom: 12px">{{ appealForm.message }}</div>
      </template>
      <template v-else>
        <div class="field">
          <label>申诉理由（5—500 字）</label>
          <textarea v-model="appealForm.reason" class="textarea" placeholder="账号被误判为违规" />
        </div>
        <div class="field">
          <label>联系方式（可选）</label>
          <input v-model="appealForm.contact" class="input" placeholder="手机号或邮箱，便于回访" />
        </div>
      </template>
      <template #footer>
        <template v-if="appealForm.submitted">
          <button class="btn ghost" type="button" @click="appealVisible = false">关闭</button>
          <button class="btn" type="button" @click="resetAppeal">再提交一条</button>
        </template>
        <template v-else>
          <button class="btn ghost" type="button" @click="appealVisible = false">取消</button>
          <button class="btn" type="button" :disabled="submittingAppeal" @click="submitAppeal">
            {{ submittingAppeal ? '提交中…' : '提交申诉' }}
          </button>
        </template>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.small {
  font-size: 11px;
}

.cert-note {
  white-space: nowrap;
}

.profile-head {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: flex-start;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.ident {
  flex: 1;
  min-width: 0;
}

.ident h1 {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  margin: 0;
  font-size: 22px;
  line-height: 1.4;
}

.uid {
  font-size: 12px;
  font-weight: 400;
}

.role-line,
.ident-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.since {
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-end;
  font-size: 12px;
  white-space: nowrap;
}

.profile-facts {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 14px 24px;
  margin: 16px 0 0;
}

.profile-facts dt {
  margin-bottom: 4px;
  color: var(--muted);
  font-size: 12px;
}

.profile-facts dd {
  margin: 0;
  font-size: 14px;
  word-break: break-all;
}

.row-line {
  display: flex;
  gap: 8px;
  align-items: center;
}

/* 关注行单行五列：圆点 / 类型 / 名称 / 时间 / 按钮，全部垂直居中 */
.follow-row {
  display: grid;
  grid-template-columns: 8px auto minmax(0, 1fr) auto auto;
  align-items: center;
  column-gap: 10px;
}

.follow-row .target {
  text-align: left;
}

.follow-row .time {
  white-space: nowrap;
}

.unfollow {
  white-space: nowrap;
}

.row-line.between {
  justify-content: space-between;
}

.row-line .time {
  margin-left: auto;
}

.row-line.between .time {
  margin-left: 0;
}

.target {
  overflow: hidden;
  max-width: 100%;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sub {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
  word-break: break-word;
}

.panel-gap {
  margin-bottom: 16px;
}

.donation-status {
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-start;
}

.abnormal-reason {
  max-width: 220px;
  color: var(--danger);
  font-size: 11px;
  line-height: 1.5;
  white-space: normal;
}
</style>
