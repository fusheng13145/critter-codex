<script setup lang="ts">
/**
 * 页面状态容器：加载、失败、空三种分支收口，页面只关心成功态。
 * 加载时保留页面内容与高度，不再插入闪动的骨架条；数据到了原地替换，
 * 避免每次切换页签都先看到一段骨架动画。
 */
defineProps<{
  loading?: boolean
  error?: string
  empty?: boolean
  /** 空态文案：说明是“没有数据”而不是页面没加载出来。 */
  emptyText?: string
}>()
</script>

<template>
  <div v-if="error" class="notice">{{ error }}</div>
  <div v-else-if="loading" class="state-loading" aria-busy="true">
    <slot />
  </div>
  <div v-else-if="empty" class="state-empty" role="status">
    <span />
    <p>{{ emptyText || '暂无数据' }}</p>
  </div>
  <slot v-else />
</template>

<style scoped>
.state-loading {
  /* 首次进入时只占住内容高度，不做骨架动画；已有数据时原地保留，避免闪烁。 */
  min-height: 120px;
}

.state-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 9px;
  min-height: 108px;
  border: 1px dashed var(--line);
  border-radius: var(--radius);
}

.state-empty span {
  width: 28px;
  height: 2px;
  background: var(--line);
}

.state-empty p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
}
</style>
