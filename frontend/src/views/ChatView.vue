<template>
  <div class="chat-view">
    <ChatInterface />
  </div>
</template>

<script setup lang="ts">
import ChatInterface from '../components/ChatInterface.vue'
</script>

<style scoped>
.chat-view {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
</style>
