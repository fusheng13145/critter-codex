<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as archiveApi from '@/api/archive'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PageHero from '@/components/PageHero.vue'
import SectionTabs from '@/components/SectionTabs.vue'
import { ARCHIVE_TABS } from '@/constants/navigation'
import PageState from '@/components/PageState.vue'
import StatusTag from '@/components/StatusTag.vue'
import AuthImage from '@/components/AuthImage.vue'
import { defaultCover } from '@/utils/animalCover'
import AnimalCreateDialog from '@/views/archive/AnimalCreateDialog.vue'
import { dateOnly } from '@/utils/format'
import {
  ANIMAL_STATUS_OPTIONS,
  animalStatusLabel,
  categoryLabel,
  fileIdFromUrl,
  genderLabel,
} from '@/utils/domain'
import { colorLabel, ensureAnimalColors } from '@/utils/animalColors'
import type { AnimalSummary, PageData, PointView } from '@/api/types'

/**
 * P02 档案中心 · 个体列表。
 * 列表接口匿名可读，但页面在登录壳内；建档按钮按角色显示，最终仍由后端拦一次。
 */

const router = useRouter()
const auth = useAuthStore()

const query = reactive({
  keyword: '',
  status: '',
  pointId: null as number | null,
  neutered: '',
  adopted: '',
  page: 1,
  size: 15,
})

const pageData = ref<PageData<AnimalSummary>>({
  list: [],
  page: { page: 1, size: 15, total: 0, pages: 0 },
})
const points = ref<PointView[]>([])
const loading = ref(true)
const errorText = ref('')
const createVisible = ref(false)

async function loadPoints(): Promise<void> {
  try {
    points.value = await archiveApi.fetchPoints()
  } catch {
    points.value = []
  }
}

async function load(): Promise<void> {
  loading.value = true
  errorText.value = ''
  try {
    pageData.value = await archiveApi.fetchAnimals({
      keyword: query.keyword.trim() || undefined,
      status: query.status || undefined,
      pointId: query.pointId ?? undefined,
      neutered: query.neutered === '' ? undefined : query.neutered === 'true',
      adopted: query.adopted === '' ? undefined : query.adopted === 'true',
      page: query.page,
      size: query.size,
    })
  } catch (error) {
    errorText.value = error instanceof BizError ? error.message : '档案列表加载失败，请确认后端已启动'
  } finally {
    loading.value = false
  }
}

function search(): void {
  query.page = 1
  load()
}

function reset(): void {
  query.keyword = ''
  query.status = ''
  query.pointId = null
  query.neutered = ''
  query.adopted = ''
  query.page = 1
  load()
}

/** 卡片简介：取识别特征首句，去掉种子数据里拼接的编号/志愿者尾巴。 */
function brief(features: string): string {
  if (!features) return ''
  return features.split(/[；;]/)[0]?.trim() ?? ''
}

function onCreated(code: string): void {
  ElMessage.success(`已创建 ${code}`)
  search()
}

function changePage(page: number): void {
  query.page = page
  load()
}

onMounted(() => {
  loadPoints()
  ensureAnimalColors()
    .catch(() => undefined)
    .then(() => load())
})
</script>

<template>
  <div>
    <PageHero
      title="生物档案"
    >
      <template #actions>
        <button class="btn ghost" type="button" :disabled="loading" @click="load">刷新</button>
        <button v-if="auth.isAnimalAdmin" class="btn" type="button" @click="createVisible = true">新建档案</button>
      </template>
    </PageHero>

    <SectionTabs :items="ARCHIVE_TABS" />

    <div class="toolbar">
      <input
        v-model="query.keyword"
        class="input grow-input"
        placeholder="编号 / 昵称 / 识别特征"
        @keyup.enter="search"
      />
      <select v-model="query.status" class="select">
        <option value="">全部状态</option>
        <option v-for="item in ANIMAL_STATUS_OPTIONS" :key="item.value" :value="item.value">
          {{ item.label }}
        </option>
      </select>
      <select v-model.number="query.pointId" class="select">
        <option :value="null">全部点位</option>
        <option v-for="point in points" :key="point.id" :value="point.id">{{ point.name }}</option>
      </select>
      <select v-model="query.neutered" class="select">
        <option value="">绝育不限</option>
        <option value="true">已绝育</option>
        <option value="false">未绝育</option>
      </select>
      <select v-model="query.adopted" class="select">
        <option value="">认养不限</option>
        <option value="true">已认养</option>
        <option value="false">未认养</option>
      </select>
      <button class="btn sm" type="button" @click="search">查询</button>
      <button class="btn sm ghost" type="button" @click="reset">重置</button>
      <span class="muted result-count">共 {{ pageData.page.total }} 只 · 按更新时间倒序</span>
    </div>

    <PageState
      :loading="loading"
      :error="errorText"
      :empty="!pageData.list.length"
    >
      <div class="masonry">
        <article
          v-for="animal in pageData.list"
          :key="animal.code"
          class="animal-card"
          @click="router.push(`/animals/${animal.code}`)"
        >
          <div class="card-cover">
            <AuthImage
              :file-id="fileIdFromUrl(animal.coverUrl)"
              :alt="animal.name ?? animal.code"
              :fallback-src="defaultCover(animal.category, animal.color, animal.code)"
              fit="cover"
            />
            <span class="card-status">
              <StatusTag :code="animal.status" :label="animalStatusLabel(animal.status)" />
            </span>
          </div>
          <div class="card-body">
            <div class="card-title">
              <div class="card-name">{{ animal.name || '未命名' }}</div>
              <div class="card-code mono">{{ animal.code }}</div>
            </div>
            <div class="card-meta">
              <span>{{ categoryLabel(animal.category) }} · {{ genderLabel(animal.gender) }}</span>
              <span>{{ colorLabel(animal.color) }}</span>
              <span v-if="animal.estimatedAge !== null">{{ animal.estimatedAge }} 岁</span>
              <span>{{ animal.point?.name ?? '待补充点位' }}</span>
            </div>
            <p v-if="brief(animal.features)" class="card-desc">{{ brief(animal.features) }}</p>
            <div class="card-tags">
              <span class="tag" :class="{ gray: !animal.neutered }">{{ animal.neutered ? '已绝育' : '未绝育' }}</span>
              <span class="tag" :class="{ gray: !animal.adopted }">{{ animal.adopted ? '已认养' : '未认养' }}</span>
            </div>
            <div class="card-foot">
              <span class="muted small">更新 {{ dateOnly(animal.updatedAt) }}</span>
              <button class="btn sm link" type="button" @click.stop="router.push(`/animals/${animal.code}`)">
                查看详情
              </button>
            </div>
          </div>
        </article>
      </div>

      <el-pagination
        v-if="pageData.page.total > 0"
        background
        layout="prev, pager, next"
        :current-page="pageData.page.page"
        :page-size="pageData.page.size"
        :total="pageData.page.total"
        @current-change="changePage"
      />
    </PageState>

    <AnimalCreateDialog v-model="createVisible" :points="points" @created="onCreated" />
  </div>
</template>

<style scoped>
.result-count {
  margin-left: auto;
  font-size: 12px;
}

.masonry {
  columns: 4;
  column-gap: 16px;
}

.animal-card {
  break-inside: avoid;
  margin-bottom: 16px;
  background: var(--panel);
  border: 1px solid var(--line);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  overflow: hidden;
  cursor: pointer;
  transition: 0.15s;
}

.animal-card:hover {
  border-color: var(--accent-2);
  box-shadow: 0 10px 26px rgba(42, 80, 65, 0.12);
}

.card-cover {
  position: relative;
  aspect-ratio: 4 / 3;
  background: var(--chip);
}

.card-status {
  position: absolute;
  top: 10px;
  right: 10px;
}

.card-body {
  padding: 14px 16px 14px;
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.card-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
}

.card-name {
  font-weight: 600;
  font-size: 15px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-code {
  font-size: 11px;
  color: var(--muted);
  flex: 0 0 auto;
}

.card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
  color: var(--muted);
  font-size: 12px;
}

.card-desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #33484d;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-tags {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 2px;
}

.small {
  font-size: 11px;
}

@media (max-width: 1100px) {
  .masonry {
    columns: 3;
  }
}

@media (max-width: 760px) {
  .masonry {
    columns: 2;
  }
}

@media (max-width: 520px) {
  .masonry {
    columns: 1;
  }
}
</style>
