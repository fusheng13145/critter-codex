/**
 * 动物封面：优先展示后台上传的附件；没有附件时按类别回退到本地示例图。
 * 这样既保留真实档案图片的可替换性，也让演示数据不会整页都是“无图”。
 */
<template>
  <AuthImage v-if="fileId" :file-id="fileId" :alt="alt" :fit="fit" />
  <img v-else class="animal-cover-fallback" :src="fallback" :alt="alt" :style="{ objectFit: fit }" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import AuthImage from '@/components/AuthImage.vue'
import { fileIdFromUrl } from '@/utils/domain'
import type { AnimalCategory } from '@/api/types'

const props = withDefaults(
  defineProps<{
    coverUrl?: string | null
    category: AnimalCategory
    color?: string | null
    code: string
    alt?: string
    fit?: 'cover' | 'contain'
  }>(),
  { coverUrl: null, color: null, alt: '动物照片', fit: 'cover' },
)

const fileId = computed(() => fileIdFromUrl(props.coverUrl))

const PHOTOS_BY_COLOR: Record<string, string[]> = {
  'CAT:BLACK': ['cat-4.jpg'],
  'CAT:WHITE': ['cat-white.jpg'],
  'CAT:ORANGE_WHITE': ['cat-2.jpg'],
  'CAT:YELLOW': ['cat-1.jpg'],
  'CAT:TABBY': ['cat-3.jpg', 'cat-5.jpg', 'cat-6.jpg'],
  'CAT:CALICO': ['cat-2.jpg', 'cat-1.jpg'],
  'DOG:BLACK': ['dog-4.jpg'],
  'DOG:YELLOW': ['dog-1.jpg'],
  'DOG:WHITE': ['dog-3.jpg'],
  'DOG:TABBY': ['dog-2.jpg'],
  'OTHER:YELLOW': ['other-1.jpg'],
  'OTHER:BLACK': ['other-2.jpg'],
  'OTHER:TABBY': ['other-2.jpg'],
}

const fallback = computed(() => {
  const key = `${props.category}:${String(props.color ?? '').toUpperCase()}`
  const colorPool = PHOTOS_BY_COLOR[key]
  const pool = colorPool
    ?? (props.category === 'CAT' ? ['cat-1.jpg', 'cat-2.jpg', 'cat-3.jpg', 'cat-4.jpg', 'cat-5.jpg', 'cat-6.jpg'] : props.category === 'DOG' ? ['dog-1.jpg', 'dog-2.jpg', 'dog-3.jpg', 'dog-4.jpg'] : ['other-1.jpg', 'other-2.jpg'])
  let hash = 0
  for (const ch of props.code) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0
  return `${import.meta.env.BASE_URL}animal-photos/${pool[hash % pool.length]}`
})
</script>

<style scoped>
.animal-cover-fallback {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
