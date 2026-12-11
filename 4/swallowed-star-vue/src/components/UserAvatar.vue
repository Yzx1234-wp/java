<template>
  <span class="user-avatar" :title="name || ''">
    <span class="user-avatar-fallback">{{ fallbackText }}</span>
    <img v-if="avatar && !failed" :src="avatar" :alt="name || '用户头像'" loading="lazy" @error="failed = true">
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  avatar: { type: String, default: '' },
  name: { type: String, default: '' },
  fallback: { type: String, default: '荒' }
})

const failed = ref(false)
watch(() => props.avatar, () => { failed.value = false })
const fallbackText = computed(() => (props.name || props.fallback || '荒').trim().slice(0, 1))
</script>

<style scoped>
.user-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  flex: none;
  vertical-align: middle;
}
.user-avatar-fallback { display: inline-flex; align-items: center; justify-content: center; }
.user-avatar img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  z-index: 1;
}
</style>
