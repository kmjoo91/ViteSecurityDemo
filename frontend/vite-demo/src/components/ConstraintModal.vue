<template>
  <div v-if="show" class="modal-overlay" @click="handleClose">
    <div class="modal-content" @click.stop>
      <div class="modal-header">
        <h2>{{ isAllyGroup ? '같은팀 설정' : '다른팀 설정' }}</h2>
        <button @click="handleClose" class="close-btn">×</button>
      </div>

      <div class="modal-body">
        <div v-if="isAllyGroup" class="form-group">
          <label>같은팀에 배치할 선수 선택 (최소 2명)</label>
          <div class="player-checkbox-list">
            <label v-for="player in players" :key="player.id" class="checkbox-label">
              <input
                type="checkbox"
                :value="player.id"
                v-model="selectedPlayerIds"
              />
              {{ player.name }} ({{ player.mainPosition }})
            </label>
          </div>
        </div>

        <div v-else class="form-group">
          <label>다른팀에 배치할 선수 1</label>
          <select v-model="player1Id">
            <option value="">선택하세요</option>
            <option v-for="player in players" :key="player.id" :value="player.id">
              {{ player.name }} ({{ player.mainPosition }})
            </option>
          </select>

          <label style="margin-top: 15px;">다른팀에 배치할 선수 2</label>
          <select v-model="player2Id">
            <option value="">선택하세요</option>
            <option v-for="player in players" :key="player.id" :value="player.id">
              {{ player.name }} ({{ player.mainPosition }})
            </option>
          </select>
        </div>
      </div>

      <div class="modal-footer">
        <button @click="handleClose" class="btn btn-secondary">취소</button>
        <button @click="handleSave" class="btn btn-primary" :disabled="!canSave">
          저장
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'

interface Player {
  id: string
  name: string
  mainPosition: string
}

interface Props {
  show: boolean
  isAllyGroup: boolean
  players: Player[]
}

interface Emits {
  (event: 'close'): void
  (event: 'save', data: { playerIds?: string[], player1Id?: string, player2Id?: string }): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const selectedPlayerIds = ref<string[]>([])
const player1Id = ref('')
const player2Id = ref('')

const canSave = computed(() => {
  if (props.isAllyGroup) {
    return selectedPlayerIds.value.length >= 2
  } else {
    return player1Id.value !== '' && player2Id.value !== '' && player1Id.value !== player2Id.value
  }
})

function handleClose() {
  selectedPlayerIds.value = []
  player1Id.value = ''
  player2Id.value = ''
  emit('close')
}

function handleSave() {
  if (props.isAllyGroup) {
    if (selectedPlayerIds.value.length < 2) {
      alert('최소 2명의 선수를 선택해주세요.')
      return
    }
    emit('save', { playerIds: [...selectedPlayerIds.value] })
  } else {
    if (!player1Id.value || !player2Id.value || player1Id.value === player2Id.value) {
      alert('서로 다른 두 명의 선수를 선택해주세요.')
      return
    }
    emit('save', { player1Id: player1Id.value, player2Id: player2Id.value })
  }
  handleClose()
}
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 8px;
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #dee2e6;
}

.modal-header h2 {
  margin: 0;
  color: #333;
}

.close-btn {
  background: none;
  border: none;
  font-size: 28px;
  cursor: pointer;
  color: #6c757d;
  line-height: 1;
}

.close-btn:hover {
  color: #212529;
}

.modal-body {
  padding: 20px;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 10px;
  font-weight: 600;
  color: #495057;
}

.player-checkbox-list {
  max-height: 300px;
  overflow-y: auto;
  border: 1px solid #dee2e6;
  border-radius: 4px;
  padding: 10px;
}

.checkbox-label {
  display: block;
  padding: 8px;
  margin-bottom: 5px;
  cursor: pointer;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.checkbox-label:hover {
  background-color: #f8f9fa;
}

.checkbox-label input {
  margin-right: 8px;
}

select {
  width: 100%;
  padding: 8px;
  border: 1px solid #dee2e6;
  border-radius: 4px;
  font-size: 14px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 20px;
  border-top: 1px solid #dee2e6;
}

.btn {
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: background-color 0.3s;
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-primary {
  background-color: #007bff;
  color: white;
}

.btn-primary:hover:not(:disabled) {
  background-color: #0056b3;
}

.btn-secondary {
  background-color: #6c757d;
  color: white;
}

.btn-secondary:hover {
  background-color: #545b62;
}
</style>

