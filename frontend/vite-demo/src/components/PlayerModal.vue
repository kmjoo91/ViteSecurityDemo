<template>
  <div v-if="show" class="modal-overlay" @click="handleClose">
    <div class="modal-content" @click.stop>
      <div class="modal-header">
        <h2>{{ isEditMode ? '선수 수정' : '선수 추가' }}</h2>
        <button @click="handleClose" class="close-btn">×</button>
      </div>
      
      <div class="modal-body">
        <div class="form-group">
          <label>이름</label>
          <input 
            v-model="localFormData.name" 
            type="text" 
            placeholder="이름 입력"
          />
        </div>

        <div class="form-group">
          <label>주포지션</label>
          <select v-model="localFormData.mainPosition">
            <option value="">선택하세요</option>
            <option value="TOP">TOP</option>
            <option value="JG">JG</option>
            <option value="MID">MID</option>
            <option value="ADC">ADC</option>
            <option value="SUP">SUP</option>
          </select>
        </div>

        <div class="form-group">
          <label>서브포지션 (최대 4개)</label>
          <div class="checkbox-group">
            <label v-for="pos in positions" :key="pos">
              <input 
                type="checkbox" 
                :value="pos"
                v-model="localFormData.subPositions"
                :disabled="localFormData.mainPosition === pos"
              />
              {{ pos }}
            </label>
          </div>
        </div>

        <div class="form-group">
          <label>포지션별 MMR</label>
          <div class="mmr-inputs">
            <div v-for="pos in positions" :key="pos" class="mmr-input">
              <label>{{ pos }} MMR</label>
              <input 
                v-model.number="localFormData.mmrByPosition[pos as keyof typeof localFormData.mmrByPosition]" 
                type="number" 
                :placeholder="`${pos} MMR 입력`"
                :disabled="!isAvailablePosition(pos)"
              />
            </div>
          </div>
        </div>
      </div>

      <div class="modal-footer">
        <button @click="handleClose" class="btn btn-secondary">취소</button>
        <button @click="handleSave" class="btn btn-primary">
          {{ isEditMode ? '수정' : '추가' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

interface Player {
  id: string
  name: string
  mainPosition: string
  subPositions: string[]
  mmrByPosition: {
    TOP: number
    JG: number
    MID: number
    ADC: number
    SUP: number
  }
}

interface Props {
  show: boolean
  isEditMode: boolean
  player?: Player | null
}

interface Emits {
  (e: 'close'): void
  (e: 'save', data: {
    id?: string  // 수정 모드에서만 필요
    name: string
    mainPosition: string
    subPositions: string[]
    mmrByPosition: {
      TOP: number
      JG: number
      MID: number
      ADC: number
      SUP: number
    }
  }): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const positions = ['TOP', 'JG', 'MID', 'ADC', 'SUP']

const localFormData = ref({
  name: '',
  mainPosition: '',
  subPositions: [] as string[],
  mmrByPosition: {
    TOP: 0,
    JG: 0,
    MID: 0,
    ADC: 0,
    SUP: 0
  }
})

// 주포지션 또는 서브포지션인지 확인
function isAvailablePosition(pos: string): boolean {
  return localFormData.value.mainPosition === pos || 
         localFormData.value.subPositions.includes(pos)
}

// 주포지션이나 서브포지션이 아닌 MMR을 0으로 설정
function updateMmrForUnavailablePositions() {
  for (const pos of positions) {
    if (!isAvailablePosition(pos)) {
      localFormData.value.mmrByPosition[pos as keyof typeof localFormData.value.mmrByPosition] = 0
    }
  }
}

// 주포지션 변경 감지
watch(() => localFormData.value.mainPosition, (newMainPosition) => {
  // 주포지션으로 선택된 포지션이 서브포지션에 있으면 제거
  if (newMainPosition && localFormData.value.subPositions.includes(newMainPosition)) {
    localFormData.value.subPositions = localFormData.value.subPositions.filter(
      pos => pos !== newMainPosition
    )
  }
  updateMmrForUnavailablePositions()
})

// 서브포지션 변경 감지
watch(() => localFormData.value.subPositions, () => {
  updateMmrForUnavailablePositions()
}, { deep: true })

// props 변경 감지하여 폼 데이터 업데이트
watch(() => props.show, (newVal) => {
  if (newVal) {
    if (props.isEditMode && props.player) {
      // 수정 모드: 선수 정보로 채우기 (ID는 저장 시에만 사용)
      const availablePositions = [props.player.mainPosition, ...props.player.subPositions]
      localFormData.value = {
        name: props.player.name,
        mainPosition: props.player.mainPosition,
        subPositions: [...props.player.subPositions],
        mmrByPosition: {
          TOP: availablePositions.includes('TOP') ? props.player.mmrByPosition.TOP : 0,
          JG: availablePositions.includes('JG') ? props.player.mmrByPosition.JG : 0,
          MID: availablePositions.includes('MID') ? props.player.mmrByPosition.MID : 0,
          ADC: availablePositions.includes('ADC') ? props.player.mmrByPosition.ADC : 0,
          SUP: availablePositions.includes('SUP') ? props.player.mmrByPosition.SUP : 0
        }
      }
    } else {
      // 추가 모드: 빈 폼
      resetForm()
    }
  }
})

function resetForm() {
  localFormData.value = {
    name: '',
    mainPosition: '',
    subPositions: [],
    mmrByPosition: {
      TOP: 0,
      JG: 0,
      MID: 0,
      ADC: 0,
      SUP: 0
    }
  }
}

function handleClose() {
  resetForm()
  emit('close')
}

function handleSave() {
  // 유효성 검사
  if (!localFormData.value.name || !localFormData.value.mainPosition) {
    alert('이름, 주포지션을 모두 입력해주세요.')
    return
  }

  if (localFormData.value.subPositions.length > 4) {
    alert('서브포지션은 최대 4개까지 선택할 수 있습니다.')
    return
  }

  if (localFormData.value.subPositions.includes(localFormData.value.mainPosition)) {
    alert('주포지션과 서브포지션에 같은 포지션을 선택할 수 없습니다.')
    return
  }

  // MMR 검사 (주포지션이나 서브포지션인 경우만)
  for (const pos of positions) {
    if (isAvailablePosition(pos)) {
      const mmr = localFormData.value.mmrByPosition[pos as keyof typeof localFormData.value.mmrByPosition]
      if (mmr === undefined || mmr === null || mmr === 0) {
        alert(`${pos} 포지션의 MMR을 입력해주세요.`)
        return
      }
    }
  }
  
  // 주포지션이나 서브포지션이 아닌 MMR을 0으로 설정
  updateMmrForUnavailablePositions()

  // 수정 모드일 때만 ID 포함
  const saveData: any = {
    name: localFormData.value.name,
    mainPosition: localFormData.value.mainPosition,
    subPositions: localFormData.value.subPositions,
    mmrByPosition: localFormData.value.mmrByPosition
  }
  
  if (props.isEditMode && props.player) {
    saveData.id = props.player.id
  }

  emit('save', saveData)
}
</script>

<style scoped>
/* 모달 스타일 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.modal-content {
  background-color: white;
  border-radius: 8px;
  width: 90%;
  max-width: 600px;
  max-height: 90vh;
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
  padding: 0;
  width: 30px;
  height: 30px;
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
  margin-bottom: 8px;
  font-weight: 600;
  color: #495057;
}

.form-group input[type="text"],
.form-group input[type="number"],
.form-group select {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid #ced4da;
  border-radius: 4px;
  font-size: 14px;
  box-sizing: border-box;
}

.form-group input:disabled {
  background-color: #e9ecef;
  cursor: not-allowed;
}

.checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
}

.checkbox-group label {
  display: flex;
  align-items: center;
  gap: 5px;
  font-weight: normal;
  cursor: pointer;
}

.mmr-inputs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
}

.mmr-input {
  display: flex;
  flex-direction: column;
}

.mmr-input label {
  margin-bottom: 5px;
  font-size: 13px;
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

.btn-secondary {
  background-color: #6c757d;
  color: white;
}

.btn-secondary:hover {
  background-color: #545b62;
}

.btn-primary {
  background-color: #007bff;
  color: white;
}

.btn-primary:hover {
  background-color: #0056b3;
}
</style>

