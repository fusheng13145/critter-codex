<script setup lang="ts">
import { computed } from 'vue'
import { useAuthStore } from '@/stores/auth'
import PageHero from '@/components/PageHero.vue'
import SectionTabs from '@/components/SectionTabs.vue'
import { FUND_TABS } from '@/constants/navigation'
import DonationPanel from '@/views/fund/DonationPanel.vue'

/**
 * 全站捐赠核对队列：把散落在各项目详情页的待核对单收成一处，
 * 管理员不必先猜是哪个项目再翻页面。核对动作仍按登记金额入账。
 */
const auth = useAuthStore()
const animalAdmin = computed(() => auth.hasRole('ANIMAL_ADMIN'))
</script>

<template>
  <div>
    <PageHero title="捐赠核对" />

    <SectionTabs :items="FUND_TABS" />

    <div v-if="!animalAdmin" class="notice">仅动物管理员可核对捐赠；当前账号无该权限。</div>

    <DonationPanel v-else />
  </div>
</template>
