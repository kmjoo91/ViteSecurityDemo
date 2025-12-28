<template>
  <div>
    <input
        type="text"
        v-model="text"
        placeholder="문자열 입력">
    <button @click="send" :disabled="loading">
      {{ loading ? '전송중...' : '전송' }}
    </button>
    <p>{{ response }}</p>
  </div>
  <router-link to="/login">Login</router-link>
</template>

<script setup lang="ts">
import { ref } from 'vue';

const text = ref('')
const response = ref('')
const loading = ref(false)
const error = ref<string | null>(null)

async function send() {
  if (!text.value.trim()) {
    alert('문자열을 입력하세요')
    return
  }

  try {
    loading.value = true
    error.value = null

    const res = await fetch('/api/test', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        text: text.value,
      }),
    })

    if (!res.ok) {
      throw new Error(`서버 오류 (${res.status})`)
    }

    response.value = await res.text()
    text.value = '' // 전송 후 입력창 비우기 (선택)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

</script>

<style scoped>

</style>
