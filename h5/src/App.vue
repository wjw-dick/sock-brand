<script setup lang="ts">
import { onMounted } from 'vue'
import { RouterView } from 'vue-router'

onMounted(() => {
  const query = new URLSearchParams(window.location.search)
  const invite = query.get('inviteCode') || query.get('invite')
  if (invite) {
    localStorage.setItem('sock_h5_invite', invite)
  }
  const hash = window.location.hash
  const match = hash.match(/[?&]inviteCode=([^&]+)/)
  if (match) {
    localStorage.setItem('sock_h5_invite', decodeURIComponent(match[1]))
  }
})
</script>

<template>
  <RouterView />
</template>
