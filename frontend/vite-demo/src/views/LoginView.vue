<template>
  <div style="max-width: 300px; margin: 40px auto;">
    <h2>로그인</h2>

    <div>
      <input
          v-model="id"
          placeholder="아이디"
          autocomplete="id"
      />
    </div>

    <div style="margin-top: 8px;">
      <input
          type="password"
          v-model="password"
          placeholder="비밀번호"
          autocomplete="current-password"
          @keyup.enter="login"
      />
    </div>

    <button
        style="margin-top: 12px; width: 100%;"
        @click="login"
        :disabled="loading"
    >
      {{ loading ? '로그인 중...' : '로그인' }}
    </button>

    <p v-if="error" style="color:red; margin-top:8px;">
      {{ error }}
    </p>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter();

const id = ref('');
const password = ref('');
const loading = ref(false);
const error = ref<string | null>(null);

async function login() {
  if (!id.value || !password.value) {
    error.value = '아이디와 비밀번호를 입력하세요';
    return;
  }

  try {
    loading.value = true;
    error.value = null;

    const res = await fetch('/api/auth/login', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        id: id.value,
        password: password.value,
      }),
    });

    if (!res.ok) {
      throw new Error('로그인 실패');
    }

    const data = await res.json()
    // { accessToken: "..." }
    localStorage.setItem('accessToken', data.accessToken);

    console.log(data.accessToken);

    // 로그인 성공 후 이동
    router.push('/');
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}
</script>
