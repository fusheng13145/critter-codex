<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import * as archiveApi from '@/api/archive'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PageHero from '@/components/PageHero.vue'
import SectionTabs from '@/components/SectionTabs.vue'
import { RESCUE_TABS } from '@/constants/navigation'
import ReportForm from '@/views/rescue/ReportForm.vue'
import ReportQueue from '@/views/rescue/ReportQueue.vue'
import type { PointView } from '@/api/types'

/**
 * P06 上报入口。
 * 学生只看到“提交上报”；管理员多一个“上报处理”页签，避免另开第三个路由。
 */

const route = useRoute()
const auth = useAuthStore()

const points = ref<PointView[]>([])
const pointsError = ref('')

const activeTab = computed(() => (auth.isAnimalAdmin && route.query.tab === 'queue' ? 'queue' : 'form'))

async function loadPoints(): Promise<void> {
  try {
    points.value = await archiveApi.fetchPoints()
  } catch (error) {
    pointsError.value = error instanceof BizError ? error.message : '点位加载失败，无法选点'
    points.value = []
  }
}

onMounted(loadPoints)
</script>

<template>
  <div>
    <PageHero title="救助上报" />

    <SectionTabs :items="RESCUE_TABS" />

    <div v-if="pointsError" class="notice">{{ pointsError }}</div>

    <ReportQueue v-if="activeTab === 'queue'" />
    <ReportForm v-else :points="points" />


  </div>
</template>
