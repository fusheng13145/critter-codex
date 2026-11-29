<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as authApi from '@/api/auth'
import * as userApi from '@/api/user'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import coverPhoto from '@/assets/login-cover.jpg'

/**
 * P00 登录 / 注册（含学籍校验与邮箱验证码激活）。
 * 规则与服务端一致：学号位数不限（1—20 位字符）、邮箱格式合法（不限校内域名）、密码 8—32 位且字母+数字。
 * 注册各字段在失焦时即做单字段校验；服务端返回 30301 时按 field 标红到具体输入框，
 * 无对应字段的整体错误走 ElMessage 提示，不再渲染表单顶部总提示条。
 */

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

type Mode = 'login' | 'register' | 'verify' | 'forgot' | 'appeal'

const mode = ref<Mode>('login')
const submitting = ref(false)
const fieldErrors = reactive<Record<string, string>>({})

const loginForm = reactive({ account: '', password: '' })

const registerForm = reactive({
  account: '',
  email: '',
  nickname: '',
  school: '',
  dept: '',
  password: '',
  confirm: '',
})

const STUDENT_NO_RE = /^[\w-]{1,20}$/
const EMAIL_RE = /^[\w.+-]+@[\w-]+(\.[\w-]+)+$/

function strongPassword(p: string): boolean {
  return p.length >= 8 && p.length <= 32 && /[A-Za-z]/.test(p) && /\d/.test(p)
}

/** 注册单字段校验：返回空串表示通过，否则返回框内红字。 */
function registerFieldError(field: string): string {
  const f = registerForm
  switch (field) {
    case 'account':
      if (!f.account.trim()) return '请输入学号'
      if (!STUDENT_NO_RE.test(f.account.trim())) return '学号格式不正确（1—20 位数字、字母或连字符）'
      return ''
    case 'email':
      if (!f.email.trim()) return '请输入邮箱'
      if (!EMAIL_RE.test(f.email.trim())) return '邮箱格式不正确'
      return ''
    case 'nickname': {
      const nickname = f.nickname.trim()
      if (!nickname) return '请输入昵称'
      if (nickname.length < 2 || nickname.length > 16) return '昵称长度需在 2—16 字之间'
      return ''
    }
    case 'school':
      if (!f.school.trim()) return '请输入学校'
      return ''
    case 'dept':
      if (!f.dept.trim()) return '请输入学院'
      return ''
    case 'password':
      if (!f.password) return '请输入密码'
      if (!strongPassword(f.password)) return '密码至少 8 位，且同时包含字母与数字'
      return ''
    case 'confirm':
      if (!f.confirm) return '请再次输入密码'
      if (f.confirm !== f.password) return '两次输入的密码不一致'
      return ''
    default:
      return ''
  }
}

/** 失焦即校验当前字段；密码改动后顺带复核确认密码。 */
function validateRegisterField(field: string): void {
  const err = registerFieldError(field)
  if (err) fieldErrors[field] = err
  else delete fieldErrors[field]
  if (field === 'password' && registerForm.confirm) validateRegisterField('confirm')
}

/** 提交前整体校验，任一字段有错则标红并拦截。 */
function validateRegisterAll(): boolean {
  ;(['account', 'email', 'nickname', 'school', 'dept', 'password', 'confirm'] as const).forEach(validateRegisterField)
  return Object.keys(fieldErrors).length === 0
}

const verifyState = reactive({ email: '', code: '', devCode: '', countdown: 0 })
let timer: number | undefined

/** 找回密码三步：发码 → 验证码 + 新密码 → 回登录。 */
const forgotState = reactive({
  account: '',
  code: '',
  password: '',
  confirm: '',
  devCode: '',
  emailMasked: '',
  countdown: 0,
  sent: false,
})
let forgotTimer: number | undefined

/** 账号禁用申诉：被禁用的账号登不进来，只能从登录页提交。 */
const appealState = reactive({ userNo: '', reason: '', contact: '', message: '', done: false })

function resetErrors(): void {
  Object.keys(fieldErrors).forEach((key) => delete fieldErrors[key])
}

function applyError(error: unknown): void {
  if (error instanceof BizError) {
    error.fieldErrors.forEach((item) => {
      fieldErrors[item.field] = item.reason
    })
    if (error.fieldErrors.length === 0) {
      ElMessage.error(error.message || '请求失败，请确认后端已启动')
    }
    return
  }
  ElMessage.error('请求失败，请确认后端已启动')
}

async function submitLogin(): Promise<void> {
  resetErrors()
  if (!loginForm.account.trim() || !loginForm.password) {
    ElMessage.warning('请输入学号与密码')
    return
  }
  submitting.value = true
  try {
    await auth.login(loginForm.account.trim(), loginForm.password)
    ElMessage.success(`欢迎回来，${auth.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (error) {
    applyError(error)
  } finally {
    submitting.value = false
  }
}

async function submitRegister(): Promise<void> {
  resetErrors()
  if (!validateRegisterAll()) {
    return
  }
  submitting.value = true
  try {
    const result = await authApi.register({
      account: registerForm.account.trim(),
      email: registerForm.email.trim(),
      nickname: registerForm.nickname.trim(),
      school: registerForm.school.trim(),
      dept: registerForm.dept.trim(),
      password: registerForm.password,
    })
    verifyState.email = result.email
    verifyState.devCode = result.devCode ?? ''
    mode.value = 'verify'
    startCountdown(result.codeTtlSeconds ?? 300)
    ElMessage.success(result.devCode ? '注册已提交，当前为演示模式，验证码未发送邮件' : '注册已提交，验证码已发送至邮箱')
  } catch (error) {
    applyError(error)
  } finally {
    submitting.value = false
  }
}

async function submitVerify(): Promise<void> {
  resetErrors()
  if (!verifyState.code.trim()) {
    ElMessage.warning('请输入验证码')
    return
  }
  submitting.value = true
  try {
    await authApi.verifyRegister(verifyState.email, verifyState.code.trim())
    ElMessage.success('邮箱已验证，请使用新账号登录')
    mode.value = 'login'
    loginForm.account = registerForm.account.trim()
    loginForm.password = ''
    verifyState.code = ''
  } catch (error) {
    applyError(error)
  } finally {
    submitting.value = false
  }
}

function startCountdown(seconds: number): void {
  window.clearInterval(timer)
  verifyState.countdown = Math.min(seconds, 300)
  timer = window.setInterval(() => {
    verifyState.countdown -= 1
    if (verifyState.countdown <= 0) {
      window.clearInterval(timer)
    }
  }, 1000)
}

// ---------------- 找回密码 ----------------

async function sendResetCode(): Promise<void> {
  resetErrors()
  if (!forgotState.account.trim()) {
    fieldErrors.account = '请输入学号或邮箱'
    return
  }
  submitting.value = true
  try {
    const result = await authApi.requestPasswordCode(forgotState.account.trim())
    forgotState.sent = true
    forgotState.devCode = result.devCode ?? ''
    forgotState.emailMasked = result.emailMasked
    window.clearInterval(forgotTimer)
    forgotState.countdown = Math.min(result.codeTtlSeconds ?? 300, 300)
    forgotTimer = window.setInterval(() => {
      forgotState.countdown -= 1
      if (forgotState.countdown <= 0) window.clearInterval(forgotTimer)
    }, 1000)
    if (result.devCode) {
      ElMessage.info('当前为演示模式，验证码未发送邮件，请使用页面下方验证码')
    } else {
      ElMessage.success(`验证码已发送至 ${result.emailMasked}`)
    }
  } catch (error) {
    applyError(error)
  } finally {
    submitting.value = false
  }
}

async function submitResetPassword(): Promise<void> {
  resetErrors()
  if (forgotState.password !== forgotState.confirm) {
    fieldErrors.confirm = '两次输入的新密码不一致'
    return
  }
  submitting.value = true
  try {
    await authApi.resetPassword(forgotState.account.trim(), forgotState.code.trim(), forgotState.password)
    ElMessage.success('密码已重置，请用新密码登录')
    loginForm.account = forgotState.account.trim()
    loginForm.password = ''
    Object.assign(forgotState, {
      code: '',
      password: '',
      confirm: '',
      devCode: '',
      sent: false,
      countdown: 0,
    })
    window.clearInterval(forgotTimer)
    mode.value = 'login'
  } catch (error) {
    applyError(error)
  } finally {
    submitting.value = false
  }
}

// ---------------- 账号申诉 ----------------

async function submitAppeal(): Promise<void> {
  resetErrors()
  if (!appealState.userNo.trim() || appealState.reason.trim().length < 5) {
    ElMessage.warning('请填写学号与至少 5 个字的申诉理由')
    return
  }
  submitting.value = true
  try {
    const result = await userApi.submitAppeal({
      userNo: appealState.userNo.trim(),
      reason: appealState.reason.trim(),
      contact: appealState.contact.trim() || undefined,
    })
    appealState.done = true
    appealState.message = result.message
  } catch (error) {
    applyError(error)
  } finally {
    submitting.value = false
  }
}

function switchMode(next: Mode): void {
  resetErrors()
  mode.value = next
}

function useDemo(account: string, password: string): void {
  resetErrors()
  mode.value = 'login'
  loginForm.account = account
  loginForm.password = password
}
</script>

<template>
  <div class="login-page">
    <div class="login-book">
      <aside class="login-cover">
        <img class="cover-photo" :src="coverPhoto" alt="" />
        <div class="cover-veil" aria-hidden="true"></div>

        <div class="cover-foot">
          <span class="cover-seal" aria-hidden="true"><i>青</i><i>檐</i></span>
        </div>
      </aside>

      <main class="login-main">
        <div class="login-form">
        <h1 class="form-title">青檐万灵册</h1>
        <div class="auth-tabs">
          <button type="button" :class="{ on: mode === 'login' }" @click="switchMode('login')">登录</button>
          <button type="button" :class="{ on: mode === 'register' || mode === 'verify' }" @click="switchMode('register')">注册</button>
        </div>

        <!-- 登录 -->
        <form v-if="mode === 'login'" autocomplete="off" @submit.prevent="submitLogin">
          <!-- 兜底占位字段：移出视口且只读，阻止浏览器把下方输入框识别为账号/密码配对而自动填充 -->
          <input type="text" class="fake-credential" tabindex="-1" aria-hidden="true" readonly />
          <input type="password" class="fake-credential" tabindex="-1" aria-hidden="true" readonly />
          <div class="field">
            <label>学号 / 邮箱</label>
            <input
              v-model="loginForm.account"
              class="input"
              :class="{ invalid: !!fieldErrors.account }"
              placeholder="例如 2023019001"
              autocomplete="off"
            />
            <div v-if="fieldErrors.account" class="field-error">{{ fieldErrors.account }}</div>
          </div>
          <div class="field">
            <label>密码</label>
            <input
              v-model="loginForm.password"
              class="input"
              :class="{ invalid: !!fieldErrors.password }"
              type="password"
              placeholder="请输入密码"
              autocomplete="new-password"
            />
            <div v-if="fieldErrors.password" class="field-error">{{ fieldErrors.password }}</div>
          </div>
          <button class="btn login-submit" type="submit" :disabled="submitting">
            {{ submitting ? '登录中…' : '登录' }}
          </button>
          <div class="login-links">
            <button type="button" @click="switchMode('forgot')">忘记密码</button>
            <i>·</i>
            <button type="button" @click="switchMode('appeal')">账号被禁用申诉</button>
          </div>
        </form>

        <!-- 注册：两列排布，与登录态同一册高 -->
        <form v-else-if="mode === 'register'" autocomplete="off" @submit.prevent="submitRegister">
          <!-- 兜底占位字段：阻止浏览器把注册框识别为账号/密码配对而自动填充 -->
          <input type="text" class="fake-credential" tabindex="-1" aria-hidden="true" readonly />
          <input type="password" class="fake-credential" tabindex="-1" aria-hidden="true" readonly />
          <div class="field-row">
            <div class="field">
              <label>学号</label>
              <input
                v-model="registerForm.account"
                class="input"
                :class="{ invalid: !!fieldErrors.account }"
                placeholder="请输入学号"
                autocomplete="off"
                @blur="validateRegisterField('account')"
              />
              <div v-if="fieldErrors.account" class="field-error">{{ fieldErrors.account }}</div>
            </div>
            <div class="field">
              <label>昵称</label>
              <input
                v-model="registerForm.nickname"
                class="input"
                :class="{ invalid: !!fieldErrors.nickname }"
                placeholder="2—16 字"
                autocomplete="off"
                @blur="validateRegisterField('nickname')"
              />
              <div v-if="fieldErrors.nickname" class="field-error">{{ fieldErrors.nickname }}</div>
            </div>
            <div class="field">
              <label>学校</label>
              <input
                v-model="registerForm.school"
                class="input"
                :class="{ invalid: !!fieldErrors.school }"
                placeholder="例如 江苏大学"
                autocomplete="off"
                @blur="validateRegisterField('school')"
              />
              <div v-if="fieldErrors.school" class="field-error">{{ fieldErrors.school }}</div>
            </div>
            <div class="field">
              <label>学院</label>
              <input
                v-model="registerForm.dept"
                class="input"
                :class="{ invalid: !!fieldErrors.dept }"
                placeholder="例如 计算机学院"
                autocomplete="off"
                @blur="validateRegisterField('dept')"
              />
              <div v-if="fieldErrors.dept" class="field-error">{{ fieldErrors.dept }}</div>
            </div>
            <div class="field span2">
              <label>邮箱</label>
              <input
                v-model="registerForm.email"
                class="input"
                :class="{ invalid: !!fieldErrors.email }"
                placeholder="name@example.com"
                autocomplete="off"
                @blur="validateRegisterField('email')"
              />
              <div v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</div>
            </div>
            <div class="field">
              <label>密码</label>
              <input
                v-model="registerForm.password"
                class="input"
                :class="{ invalid: !!fieldErrors.password }"
                type="password"
                placeholder="8—32 位，字母+数字"
                autocomplete="new-password"
                @blur="validateRegisterField('password')"
              />
              <div v-if="fieldErrors.password" class="field-error">{{ fieldErrors.password }}</div>
            </div>
            <div class="field">
              <label>确认密码</label>
              <input
                v-model="registerForm.confirm"
                class="input"
                :class="{ invalid: !!fieldErrors.confirm }"
                type="password"
                placeholder="再输入一次"
                autocomplete="new-password"
                @blur="validateRegisterField('confirm')"
              />
              <div v-if="fieldErrors.confirm" class="field-error">{{ fieldErrors.confirm }}</div>
            </div>
          </div>
          <button class="btn login-submit" type="submit" :disabled="submitting">
            {{ submitting ? '提交中…' : '注册并发送验证码' }}
          </button>
        </form>

        <!-- 验证码 -->
        <form v-else-if="mode === 'verify'" autocomplete="off" @submit.prevent="submitVerify">
          <div class="state-line">
            <template v-if="verifyState.devCode">演示环境验证码已生成，未发送邮件 · 剩余 {{ verifyState.countdown }}s</template>
            <template v-else>验证码已发送至 <b>{{ verifyState.email }}</b> · 剩余 {{ verifyState.countdown }}s</template>
          </div>
          <div v-if="verifyState.devCode" class="code-line">
            演示环境验证码（未发送邮件） <b>{{ verifyState.devCode }}</b>
          </div>
          <div class="field" style="margin-top: 16px">
            <label>6 位验证码</label>
            <input v-model="verifyState.code" class="input" maxlength="6" placeholder="请输入验证码" autocomplete="one-time-code" />
          </div>
          <div class="login-actions">
            <button class="btn" type="submit" :disabled="submitting">
              {{ submitting ? '校验中…' : '激活账号' }}
            </button>
            <button class="btn ghost" type="button" @click="switchMode('register')">返回修改</button>
          </div>
        </form>

        <!-- 找回密码 -->
        <form v-else-if="mode === 'forgot'" autocomplete="off" @submit.prevent="forgotState.sent ? submitResetPassword() : sendResetCode()">
          <!-- 兜底占位字段：阻止浏览器凭据自动填充 -->
          <input type="text" class="fake-credential" tabindex="-1" aria-hidden="true" readonly />
          <input type="password" class="fake-credential" tabindex="-1" aria-hidden="true" readonly />
          <div class="field">
            <label>学号 / 邮箱</label>
            <input
              v-model="forgotState.account"
              class="input"
              :class="{ invalid: !!fieldErrors.account }"
              :disabled="forgotState.sent"
              placeholder="例如 2023019001"
              autocomplete="off"
            />
            <div v-if="fieldErrors.account" class="field-error">{{ fieldErrors.account }}</div>
          </div>

          <template v-if="forgotState.sent">
            <div class="code-line" style="margin-bottom: 12px">
              <template v-if="forgotState.devCode">
                演示环境验证码已生成，未发送邮件 · 剩余 {{ forgotState.countdown }}s
                <br />演示环境验证码 <b>{{ forgotState.devCode }}</b>
              </template>
              <template v-else>
                验证码已发送至 <b>{{ forgotState.emailMasked }}</b> · 剩余 {{ forgotState.countdown }}s
              </template>
            </div>
            <div class="field-row">
              <div class="field">
                <label>验证码</label>
                <input v-model="forgotState.code" class="input" maxlength="6" placeholder="6 位" autocomplete="one-time-code" />
              </div>
              <div class="field">
                <label>新密码</label>
                <input
                  v-model="forgotState.password"
                  class="input"
                  :class="{ invalid: !!fieldErrors.newPassword }"
                  type="password"
                  placeholder="8—32 位，字母+数字"
                  autocomplete="new-password"
                />
                <div v-if="fieldErrors.newPassword" class="field-error">{{ fieldErrors.newPassword }}</div>
              </div>
              <div class="field span2">
                <label>确认新密码</label>
                <input
                  v-model="forgotState.confirm"
                  class="input"
                  :class="{ invalid: !!fieldErrors.confirm }"
                  type="password"
                  placeholder="再输入一次"
                  autocomplete="new-password"
                />
                <div v-if="fieldErrors.confirm" class="field-error">{{ fieldErrors.confirm }}</div>
              </div>
            </div>
            <div class="login-actions">
              <button class="btn" type="submit" :disabled="submitting">
                {{ submitting ? '重置中…' : '重置密码' }}
              </button>
              <button class="btn ghost" type="button" @click="switchMode('login')">返回登录</button>
            </div>
          </template>
          <div v-else class="login-actions">
            <button class="btn" type="submit" :disabled="submitting">
              {{ submitting ? '发送中…' : '发送验证码' }}
            </button>
            <button class="btn ghost" type="button" @click="switchMode('login')">返回登录</button>
          </div>
        </form>

        <!-- 账号禁用申诉 -->
        <form v-else autocomplete="off" @submit.prevent="submitAppeal">
          <template v-if="appealState.done">
            <div class="notice" style="margin-bottom: 16px">{{ appealState.message }}</div>
            <button class="btn" style="width: 100%" type="button" @click="switchMode('login')">返回登录</button>
          </template>
          <template v-else>
            <div class="field">
              <label>学号 / 工号</label>
              <input v-model="appealState.userNo" class="input" placeholder="例如 2023010105" autocomplete="off" />
            </div>
            <div class="field">
              <label>申诉理由（5—500 字）</label>
              <textarea
                v-model="appealState.reason"
                class="input"
                rows="4"
                style="resize: vertical"
                autocomplete="off"
              />
            </div>
            <div class="field">
              <label>联系方式（可选）</label>
              <input v-model="appealState.contact" class="input" placeholder="手机号或邮箱" autocomplete="off" />
            </div>
            <div class="login-actions">
              <button class="btn" type="submit" :disabled="submitting">
                {{ submitting ? '提交中…' : '提交申诉' }}
              </button>
              <button class="btn ghost" type="button" @click="switchMode('login')">返回登录</button>
            </div>
          </template>
        </form>

        <div v-if="mode === 'login'" class="login-demo">
          <div class="demo-label">演示账号</div>
          <button type="button" @click="useDemo('2023019001', 'Qy@2026')">
            <span>学生</span><b>2023019001</b>
          </button>
          <button type="button" @click="useDemo('2023010101', 'Admin@2026')">
            <span>动物管理员</span><b>2023010101</b>
          </button>
          <button type="button" @click="useDemo('2023010102', 'Admin@2026')">
            <span>系统管理员</span><b>2023010102</b>
          </button>
        </div>
      </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
/* 兜底占位字段：移出视口、不可见、不可交互，仅供干扰浏览器的凭证配对识别 */
.fake-credential {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
  border: 0;
  opacity: 0;
  pointer-events: none;
}
</style>
