<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as noticesApi from '@/api/notices'
import { BizError } from '@/api/http'
import PageHero from '@/components/PageHero.vue'
import PanelCard from '@/components/PanelCard.vue'
import PageState from '@/components/PageState.vue'
import { useAuthStore } from '@/stores/auth'
import type { NoticeCategory, NoticeItem } from '@/api/types'
import { dateTime, noticeCategoryLabel, noticeCategoryTag } from '@/utils/format'

/**
 * P09 校园公告：面向全校的公开内容页，侧栏独立入口（menu:notice）。
 * 与消息中心分开：公告按分类与置顶排序、发布后长期可查；
 * 消息中心只承载发到具体账号的站内提醒。
 * 管理员可在同一页发布，公示类公告没有删除入口。
 */

const router = useRouter()
const auth = useAuthStore()

const rows = ref<NoticeItem[]>([])
const loading = ref(false)
const publishing = ref(false)
const errorText = ref('')
const category = ref('')
const page = reactive({ page: 1, size: 10, total: 0 })

const createVisible = ref(false)
const form = reactive({
  category: 'PROGRESS' as NoticeCategory,
  title: '',
  content: '',
  pinned: false,
})

async function loadNotices(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    const data = await noticesApi.fetchNotices({
      category: category.value || undefined,
      page: page.page,
      size: page.size,
    })
    rows.value = data.list
    page.total = data.page.total
  } catch (error) {
    rows.value = []
    errorText.value = error instanceof BizError ? error.message : '公告列表加载失败'
  } finally {
    loading.value = false
  }
}

function selectCategory(): void {
  page.page = 1
  void loadNotices()
}

function changeSize(): void {
  page.page = 1
  void loadNotices()
}

function openNotice(row: NoticeItem): void {
  void router.push(`/notices/${row.noticeId}`)
}

function openCreate(): void {
  form.category = 'PROGRESS'
  form.title = ''
  form.content = ''
  form.pinned = false
  createVisible.value = true
}

async function submitCreate(): Promise<void> {
  const title = form.title.trim()
  const content = form.content.trim()
  if (!title) {
    ElMessage.warning('请填写公告标题')
    return
  }
  if (!content) {
    ElMessage.warning('请填写公告正文')
    return
  }
  publishing.value = true
  try {
    const created = await noticesApi.publishNotice({
      category: form.category,
      title,
      content,
      pinned: form.pinned,
    })
    ElMessage.success(`公告 ${created.noticeNo} 已发布`)
    createVisible.value = false
    page.page = 1
    await loadNotices()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '公告发布失败')
  } finally {
    publishing.value = false
  }
}

onMounted(() => {
  void loadNotices()
})
</script>

<template>
  <div>
    <PageHero title="校园公告">
      <template #actions>
        <el-button :loading="loading" @click="loadNotices">刷新</el-button>
        <el-button v-if="auth.isAnimalAdmin" type="primary" @click="openCreate">发布公告</el-button>
      </template>
    </PageHero>

    <PanelCard title="公告列表">
      <template #extra>
        <select v-model="category" class="select" @change="selectCategory">
          <option value="">全部分类</option>
          <option value="PROGRESS">进展</option>
          <option value="PUBLICITY">公示</option>
          <option value="SCIENCE">科普</option>
        </select>
      </template>

      <PageState :loading="loading" :error="errorText" :empty="!rows.length">
        <ul class="list">
          <li
            v-for="row in rows"
            :key="row.noticeId"
            class="notice-row"
            :class="{ pinned: row.pinned }"
            @click="openNotice(row)"
          >
            <span class="dot" :class="{ gray: !row.pinned }" />
            <span class="grow">
              <el-tag v-if="row.pinned" type="danger" size="small" effect="plain">置顶</el-tag>
              <el-tag :type="noticeCategoryTag(row.category)" size="small" effect="plain">
                {{ noticeCategoryLabel(row.category) }}
              </el-tag>
              <span class="notice-title">{{ row.title }}</span>
              <span class="mono notice-no">{{ row.noticeNo }}</span>
            </span>
            <span class="time">{{ dateTime(row.publishedAt) }}</span>
          </li>
        </ul>
      </PageState>

      <div class="pager">
        <el-pagination
          v-model:current-page="page.page"
          v-model:page-size="page.size"
          :total="page.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadNotices"
          @size-change="changeSize"
        />
      </div>
    </PanelCard>

    <el-dialog v-model="createVisible" title="发布公告" width="620px">
      <el-form label-width="72px">
        <el-form-item label="分类" required>
          <el-radio-group v-model="form.category">
            <el-radio-button value="PROGRESS">进展</el-radio-button>
            <el-radio-button value="PUBLICITY">公示</el-radio-button>
            <el-radio-button value="SCIENCE">科普</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="128" show-word-limit placeholder="不超过 128 字" />
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="9"
            maxlength="20000"
            show-word-limit
            placeholder="支持纯文本分段，发布后立即生效"
          />
        </el-form-item>
        <el-form-item label="置顶">
          <el-switch v-model="form.pinned" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="publishing" @click="submitCreate">确认发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.notice-row {
  cursor: pointer;
  border-radius: 6px;
  transition: background-color 0.16s ease;
}

.notice-row:hover {
  background: var(--accent-soft);
}

.notice-row.pinned {
  background: #fffdf7;
}

.notice-title {
  margin-left: 8px;
  font-size: 14px;
  color: var(--ink);
}

.notice-no {
  margin-left: 8px;
  font-size: 11px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

@media (max-width: 620px) {
  .notice-no {
    display: none;
  }
}
</style>
