<template>
  <div class="container">
    <h1>리그오브레전드 팀 편성</h1>
    
    <!-- 상단 버튼 영역 -->
    <div class="button-group">
      <div class="button-group-left">
        <button 
          @click="handleTeamFormation" 
          :disabled="selectedPlayers.length !== 10"
          class="btn btn-primary"
        >
          팀짜기 ({{ selectedPlayers.length }}/10)
        </button>
        <button @click="handleAllyGroup" class="btn btn-secondary">
          같은팀설정
        </button>
        <button @click="handleEnemyGroup" class="btn btn-secondary">
          다른팀설정
        </button>
        <button @click="handleSavePlayers" class="btn btn-success">
          선수정보 저장
        </button>
      </div>
      <button @click="handleShutdown" class="btn btn-danger">
        종료
      </button>
    </div>

    <!-- 선택된 선수 포지션별 통계 -->
    <div v-if="selectedPlayers.length > 0" class="position-stats-section">
      <h3>선택된 선수 포지션별 통계 ({{ selectedPlayers.length }}/10)</h3>
      <div class="position-stats">
        <div 
          v-for="pos in ['TOP', 'JG', 'MID', 'ADC', 'SUP']" 
          :key="pos" 
          class="position-stat-item"
        >
          <span class="position-label">{{ pos }}:</span>
          <span 
            class="position-count" 
            :class="{ 'position-count-warning': selectedPlayers.length === 10 && positionCounts[pos as keyof typeof positionCounts] <= 1 }"
          >
            {{ positionCounts[pos as keyof typeof positionCounts] }}
          </span>
          <span v-if="positionLocks[pos as keyof typeof positionLocks].length > 0" class="position-lock-info">
            (고정: {{ positionLocks[pos as keyof typeof positionLocks].map(id => getPlayerName(id)).join(', ') }})
          </span>
        </div>
      </div>
    </div>

    <!-- 포지션 고정 섹션 -->
    <div v-if="selectedPlayers.length > 0" class="position-locks-section">
      <h3>포지션 고정 (각 포지션당 최대 2명)</h3>
      <div class="position-locks">
        <div 
          v-for="pos in ['TOP', 'JG', 'MID', 'ADC', 'SUP']" 
          :key="pos" 
          class="position-lock-item"
        >
          <span class="position-label">{{ pos }}:</span>
          <div class="position-lock-selects">
            <select 
              v-model="positionLocks[pos as keyof typeof positionLocks][0]"
              class="position-lock-select"
              @change="handlePositionLockChange(pos as keyof typeof positionLocks, 0)"
            >
              <option value="">고정 안함</option>
              <option 
                v-for="player in getAvailablePlayersForPositionLock(pos, 0)"
                :key="player.id"
                :value="player.id"
              >
                {{ player.name }}
              </option>
            </select>
            <select 
              v-model="positionLocks[pos as keyof typeof positionLocks][1]"
              class="position-lock-select"
              @change="handlePositionLockChange(pos as keyof typeof positionLocks, 1)"
              :disabled="!positionLocks[pos as keyof typeof positionLocks][0]"
            >
              <option value="">고정 안함</option>
              <option 
                v-for="player in getAvailablePlayersForPositionLock(pos, 1)"
                :key="player.id"
                :value="player.id"
              >
                {{ player.name }}
              </option>
            </select>
          </div>
          <button 
            v-if="positionLocks[pos as keyof typeof positionLocks].length > 0 && positionLocks[pos as keyof typeof positionLocks].some(id => id)"
            @click="clearPositionLock(pos as keyof typeof positionLocks)"
            class="btn-small btn-clear"
          >
            전체 해제
          </button>
        </div>
      </div>
    </div>


    <!-- 제약조건 표시 영역 -->
    <div v-if="constraints.allyGroups.length > 0 || constraints.enemyGroups.length > 0" class="constraints-section">
      <h3>설정된 제약조건</h3>
      
      <div v-if="constraints.allyGroups.length > 0" class="constraint-group">
        <h4>같은팀 설정:</h4>
        <div v-for="(group, index) in constraints.allyGroups" :key="index" class="constraint-item">
          <span class="constraint-players">
            {{ getPlayerNames(group).join(', ') }}
          </span>
          <button @click="removeAllyGroup(group)" class="btn-small btn-delete">삭제</button>
        </div>
      </div>

      <div v-if="constraints.enemyGroups.length > 0" class="constraint-group">
        <h4>다른팀 설정:</h4>
        <div v-for="(pair, index) in constraints.enemyGroups" :key="index" class="constraint-item">
          <span class="constraint-players">
            {{ getPlayerName(pair.first) }} ↔ {{ getPlayerName(pair.second) }}
          </span>
          <button @click="removeEnemyGroup(pair.first, pair.second)" class="btn-small btn-delete">삭제</button>
        </div>
      </div>
    </div>

    <!-- 플레이어 목록 -->
    <div class="player-list">
      <table class="player-table">
        <thead>
          <tr>
            <th width="50">선택</th>
            <th>이름</th>
            <th>주포지션</th>
            <th>서브포지션</th>
            <th>TOP MMR</th>
            <th>JG MMR</th>
            <th>MID MMR</th>
            <th>ADC MMR</th>
            <th>SUP MMR</th>
            <th width="200">
              <span @click="handleAddPlayer" class="add-player-link">+</span>
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="player in players" :key="player.id">
            <td>
              <input 
                type="checkbox" 
                :value="player.id"
                v-model="selectedPlayers"
                :disabled="isCheckboxDisabled(player.id)"
              />
            </td>
            <td>{{ player.name }}</td>
            <td>{{ player.mainPosition }}</td>
            <td>{{ player.subPositions.join(', ') || '-' }}</td>
            <td>{{ player.mmrByPosition.TOP === 0 ? 'X' : player.mmrByPosition.TOP }}</td>
            <td>{{ player.mmrByPosition.JG === 0 ? 'X' : player.mmrByPosition.JG }}</td>
            <td>{{ player.mmrByPosition.MID === 0 ? 'X' : player.mmrByPosition.MID }}</td>
            <td>{{ player.mmrByPosition.ADC === 0 ? 'X' : player.mmrByPosition.ADC }}</td>
            <td>{{ player.mmrByPosition.SUP === 0 ? 'X' : player.mmrByPosition.SUP }}</td>
            <td>
              <button @click="handleEdit(player)" class="btn-small btn-edit">수정</button>
              <button @click="handleDelete(player.id)" class="btn-small btn-delete">삭제</button>
            </td>
          </tr>
          <tr v-if="players.length === 0">
            <td colspan="10" class="empty-message">등록된 선수가 없습니다.</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>

  <!-- 선수 추가/수정 모달 -->
  <PlayerModal
    :show="showModal"
    :is-edit-mode="isEditMode"
    :player="selectedPlayer"
    @close="closeModal"
    @save="handleSave"
  />

  <!-- 제약조건 설정 모달 -->
  <ConstraintModal
    :show="showConstraintModal"
    :is-ally-group="isAllyGroup"
    :players="getFilteredPlayersForConstraint()"
    @close="closeConstraintModal"
    @save="handleConstraintSave"
  />

  <!-- 팀 편성 결과 모달 -->
  <TeamFormationModal
    :show="showTeamFormationModal"
    :results="teamFormationResults"
    @close="closeTeamFormationModal"
  />
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import PlayerModal from '../components/PlayerModal.vue'
import ConstraintModal from '../components/ConstraintModal.vue'
import TeamFormationModal from '../components/TeamFormationModal.vue'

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

const players = ref<Player[]>([])
const selectedPlayers = ref<string[]>([])
const loading = ref(false)

// 포지션별 선택된 선수 수
const positionCounts = ref({
  TOP: 0,
  JG: 0,
  MID: 0,
  ADC: 0,
  SUP: 0
})

// 모달 관련
const showModal = ref(false)
const isEditMode = ref(false)
const selectedPlayer = ref<Player | null>(null)

// 제약조건 관련
const constraints = ref<{
  allyGroups: string[][]
  enemyGroups: Array<{ first: string; second: string }>
}>({
  allyGroups: [],
  enemyGroups: []
})
const showConstraintModal = ref(false)
const isAllyGroup = ref(true)

// 포지션 고정 관련 (각 포지션당 최대 2명)
const positionLocks = ref<{
  TOP: string[]
  JG: string[]
  MID: string[]
  ADC: string[]
  SUP: string[]
}>({
  TOP: ['', ''],
  JG: ['', ''],
  MID: ['', ''],
  ADC: ['', ''],
  SUP: ['', '']
})

// 팀 편성 모달
const showTeamFormationModal = ref(false)

// 팀 편성 결과
const teamFormationResults = ref<Array<{
  teamA: {
    teamName: string
    players: Array<{
      playerId: string
      playerName: string
      position: string
      mmr: number
    }>
    totalMmr: number
  }
  teamB: {
    teamName: string
    players: Array<{
      playerId: string
      playerName: string
      position: string
      mmr: number
    }>
    totalMmr: number
  }
  fairnessScore: number
}>>([])

// 모달 열기 (추가)
function openAddModal() {
  isEditMode.value = false
  selectedPlayer.value = null
  showModal.value = true
}

// 모달 열기 (수정)
function openEditModal(player: Player) {
  isEditMode.value = true
  selectedPlayer.value = player
  showModal.value = true
}

// 모달 닫기
function closeModal() {
  showModal.value = false
  selectedPlayer.value = null
}

// 저장 (추가/수정)
async function handleSave(data: {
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
}) {
  try {
    if (isEditMode.value) {
      // 수정 (ID는 변경 불가)
      if (!data.id) {
        alert('수정할 선수의 ID가 없습니다.')
        return
      }
      const response = await fetch(`/api/players/${data.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          name: data.name,
          mainPosition: data.mainPosition,
          subPositions: data.subPositions,
          mmrByPosition: data.mmrByPosition
        })
      })

      if (!response.ok) {
        throw new Error('선수 수정에 실패했습니다.')
      }

      alert('선수 정보가 수정되었습니다.')
    } else {
      // 추가 (ID는 서버에서 자동 생성)
      const { id, ...createData } = data
      const response = await fetch('/api/players', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(createData)
      })

      if (!response.ok) {
        const errorText = await response.text()
        throw new Error(errorText || '선수 추가에 실패했습니다.')
      }

      alert('선수가 추가되었습니다.')
    }

    closeModal()
    await fetchPlayers()
    await fetchConstraints()
  } catch (error) {
    alert((error as Error).message)
  }
}

// 플레이어 목록 조회
async function fetchPlayers() {
  try {
    loading.value = true
    const response = await fetch('/api/players')
    if (!response.ok) {
      throw new Error('플레이어 목록을 불러오는데 실패했습니다.')
    }
    players.value = await response.json()
    
    // 선수 목록이 변경되면 포지션 카운트 초기화 후 재계산
    positionCounts.value = {
      TOP: 0,
      JG: 0,
      MID: 0,
      ADC: 0,
      SUP: 0
    }
    selectedPlayers.value.forEach(playerId => {
      updatePositionCount(playerId, true)
    })
  } catch (error) {
    alert((error as Error).message)
  } finally {
    loading.value = false
  }
}

// 팀짜기
async function handleTeamFormation() {
  if (selectedPlayers.value.length !== 10) {
    alert('정확히 10명의 선수를 선택해주세요.')
    return
  }

  try {
    // 제약조건 가져오기
    await fetchConstraints()
    
    // 포지션 고정 정보를 백엔드 형식으로 변환 (빈 값 제거)
    const positionLocksForRequest: Record<string, string[]> = {}
    const topLocks = positionLocks.value.TOP.filter(id => id)
    if (topLocks.length > 0) positionLocksForRequest['TOP'] = topLocks
    const jgLocks = positionLocks.value.JG.filter(id => id)
    if (jgLocks.length > 0) positionLocksForRequest['JG'] = jgLocks
    const midLocks = positionLocks.value.MID.filter(id => id)
    if (midLocks.length > 0) positionLocksForRequest['MID'] = midLocks
    const adcLocks = positionLocks.value.ADC.filter(id => id)
    if (adcLocks.length > 0) positionLocksForRequest['ADC'] = adcLocks
    const supLocks = positionLocks.value.SUP.filter(id => id)
    if (supLocks.length > 0) positionLocksForRequest['SUP'] = supLocks

    const response = await fetch('/api/team-formation', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        playerIds: selectedPlayers.value,
        constraints: {
          allyGroups: constraints.value.allyGroups,
          enemyGroups: constraints.value.enemyGroups
        },
        positionLocks: positionLocksForRequest
      })
    })

    if (!response.ok) {
      const errorData = await response.json()
      throw new Error(errorData.failureReason || '팀 편성에 실패했습니다.')
    }

    const data = await response.json()
    
    if (!data.success) {
      alert(data.failureReason || '팀 편성을 할 수 없습니다.')
      teamFormationResults.value = []
      return
    }

    teamFormationResults.value = data.results || []
    
    if (teamFormationResults.value.length === 0) {
      alert('조건을 만족하는 팀 편성을 찾을 수 없습니다.')
    } else {
      // 결과가 있으면 모달 표시
      showTeamFormationModal.value = true
    }
  } catch (error) {
    alert((error as Error).message)
    teamFormationResults.value = []
  }
}

// 제약조건 조회
async function fetchConstraints() {
  try {
    const response = await fetch('/api/constraints')
    if (!response.ok) {
      throw new Error('제약조건을 불러오는데 실패했습니다.')
    }
    const data = await response.json()
    constraints.value = {
      allyGroups: data.allyGroups || [],
      enemyGroups: data.enemyGroups || []
    }
  } catch (error) {
    console.error('Failed to fetch constraints:', error)
  }
}

// Ally Group 설정
function handleAllyGroup() {
  if (selectedPlayers.value.length < 2) {
    alert('같은팀 설정을 하려면 최소 2명의 선수를 선택해주세요.')
    return
  }
  isAllyGroup.value = true
  showConstraintModal.value = true
}

// Enemy Group 설정
function handleEnemyGroup() {
  if (selectedPlayers.value.length < 2) {
    alert('다른팀 설정을 하려면 최소 2명의 선수를 선택해주세요.')
    return
  }
  isAllyGroup.value = false
  showConstraintModal.value = true
}

// 제약조건 설정에 사용할 선수 목록 필터링 (선택된 선수만)
function getFilteredPlayersForConstraint(): Player[] {
  // 선택된 선수들만 반환
  return players.value.filter(player => selectedPlayers.value.includes(player.id))
}

// 제약조건 모달 닫기
function closeConstraintModal() {
  showConstraintModal.value = false
}

// 제약조건 저장
async function handleConstraintSave(data: {
  playerIds?: string[]
  player1Id?: string
  player2Id?: string
}) {
  try {
    if (isAllyGroup.value && data.playerIds) {
      // 같은팀 설정
      const response = await fetch('/api/constraints/ally', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(data.playerIds)
      })

      if (!response.ok) {
        throw new Error('같은팀 설정에 실패했습니다.')
      }

      alert('같은팀 설정이 완료되었습니다.')
    } else if (!isAllyGroup.value && data.player1Id && data.player2Id) {
      // 다른팀 설정
      const response = await fetch('/api/constraints/enemy', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          player1Id: data.player1Id,
          player2Id: data.player2Id
        })
      })

      if (!response.ok) {
        throw new Error('다른팀 설정에 실패했습니다.')
      }

      alert('다른팀 설정이 완료되었습니다.')
    }

    await fetchConstraints()
  } catch (error) {
    alert((error as Error).message)
  }
}

// 같은팀 설정 삭제
async function removeAllyGroup(playerIds: string[]) {
  try {
    const response = await fetch('/api/constraints/ally', {
      method: 'DELETE',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(playerIds)
    })

    if (!response.ok) {
      throw new Error('같은팀 설정 삭제에 실패했습니다.')
    }

    await fetchConstraints()
  } catch (error) {
    alert((error as Error).message)
  }
}

// 다른팀 설정 삭제
async function removeEnemyGroup(player1Id: string, player2Id: string) {
  try {
    const response = await fetch('/api/constraints/enemy', {
      method: 'DELETE',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        player1Id,
        player2Id
      })
    })

    if (!response.ok) {
      throw new Error('다른팀 설정 삭제에 실패했습니다.')
    }

    await fetchConstraints()
  } catch (error) {
    alert((error as Error).message)
  }
}

// 선수 이름 가져오기
function getPlayerName(playerId: string): string {
  const player = players.value.find(p => p.id === playerId)
  return player ? player.name : playerId
}

// 선수 이름들 가져오기
function getPlayerNames(playerIds: string[]): string[] {
  return playerIds.map(id => getPlayerName(id))
}

// 포지션별로 선택 가능한 선수 목록 반환
function getAvailablePlayersForPosition(position: string): Player[] {
  return players.value.filter(player => {
    // 선택된 선수만
    if (!selectedPlayers.value.includes(player.id)) {
      return false
    }
    // 해당 포지션을 할 수 있는 선수만 (주포지션이거나 서브포지션)
    return player.mainPosition === position || player.subPositions.includes(position)
  })
}

// 포지션별로 선택 가능한 선수 목록 반환 (고정용)
function getAvailablePlayersForPositionLock(position: string, index: number): Player[] {
  return players.value.filter(player => {
    // 선택된 선수만
    if (!selectedPlayers.value.includes(player.id)) {
      return false
    }
    // 해당 포지션을 할 수 있는 선수만 (주포지션이나 서브포지션)
    if (player.mainPosition !== position && !player.subPositions.includes(position)) {
      return false
    }
    // 이미 같은 포지션의 다른 인덱스에 고정되어 있으면 제외
    const locks = positionLocks.value[position as keyof typeof positionLocks.value]
    if (locks && locks[index === 0 ? 1 : 0] === player.id) {
      return false
    }
    // 다른 포지션에 고정되어 있으면 제외
    for (const pos in positionLocks.value) {
      if (pos !== position) {
        const otherLocks = positionLocks.value[pos as keyof typeof positionLocks.value]
        if (otherLocks && otherLocks.includes(player.id)) {
          return false
        }
      }
    }
    return true
  })
}

// 포지션 고정 변경 핸들러
function handlePositionLockChange(position: keyof typeof positionLocks.value, index: number) {
  const locks = positionLocks.value[position]
  const selectedPlayerId = locks[index]
  
  // 다른 포지션에 같은 선수가 고정되어 있으면 해제
  if (selectedPlayerId) {
    for (const pos in positionLocks.value) {
      if (pos !== position) {
        const otherLocks = positionLocks.value[pos as keyof typeof positionLocks.value]
        const otherIndex = otherLocks.indexOf(selectedPlayerId)
        if (otherIndex !== -1) {
          otherLocks[otherIndex] = ''
        }
      }
    }
  }
  
  // 첫 번째 선택이 해제되면 두 번째도 자동 해제
  if (index === 0 && !selectedPlayerId && locks[1]) {
    locks[1] = ''
  }
}

// 포지션 고정 해제
function clearPositionLock(position: keyof typeof positionLocks.value) {
  positionLocks.value[position] = ['', '']
}

// 팀 편성 모달 닫기
function closeTeamFormationModal() {
  showTeamFormationModal.value = false
}

// 포지션 카운트 업데이트 (선수 추가/제거 시)
function updatePositionCount(playerId: string, isAdd: boolean) {
  const player = players.value.find(p => p.id === playerId)
  if (!player) return

  const availablePositions = [player.mainPosition, ...player.subPositions]
  const delta = isAdd ? 1 : -1

  availablePositions.forEach(pos => {
    if (pos in positionCounts.value) {
      positionCounts.value[pos as keyof typeof positionCounts.value] += delta
    }
  })
}

// 선택된 선수 변경 감지
watch(selectedPlayers, (newSelected, oldSelected) => {
  // 추가된 선수들
  const added = newSelected.filter(id => !oldSelected.includes(id))
  added.forEach(playerId => updatePositionCount(playerId, true))

  // 제거된 선수들
  const removed = oldSelected.filter(id => !newSelected.includes(id))
  removed.forEach(playerId => updatePositionCount(playerId, false))
}, { deep: true })

// 체크박스 비활성화 여부 확인
function isCheckboxDisabled(playerId: string): boolean {
  // 10명이 선택되었고, 현재 체크박스가 선택되지 않은 경우만 비활성화
  // 이미 선택된 것은 해제 가능하도록 함
  return selectedPlayers.value.length >= 10 && !selectedPlayers.value.includes(playerId)
}

// 선수 정보 저장
async function handleSavePlayers() {
  try {
    const response = await fetch('/api/data/save', {
      method: 'POST'
    })

    if (!response.ok) {
      const errorText = await response.text()
      throw new Error(errorText || '선수 정보 저장에 실패했습니다.')
    }

    alert('선수 정보가 저장되었습니다.')
  } catch (error) {
    alert((error as Error).message)
  }
}

// 서버 종료
async function handleShutdown() {
  if (!confirm('서버를 종료하시겠습니까? 변경사항이 저장됩니다.')) {
    return
  }

  try {
    const response = await fetch('http://localhost:9090/actuator/shutdown', {
      method: 'POST'
    })

    if (!response.ok) {
      throw new Error('서버 종료에 실패했습니다.')
    }

    alert('서버가 종료되었습니다.')
  } catch (error) {
    alert((error as Error).message)
  }
}

// 선수 추가
function handleAddPlayer() {
  openAddModal()
}

// 선수 수정
function handleEdit(player: Player) {
  openEditModal(player)
}

// 선수 삭제
async function handleDelete(playerId: string) {
  if (!confirm('정말 삭제하시겠습니까?')) {
    return
  }

  try {
    const response = await fetch(`/api/players/${playerId}`, {
      method: 'DELETE'
    })

    if (!response.ok) {
      throw new Error('선수 삭제에 실패했습니다.')
    }

    // 목록에서 제거
    players.value = players.value.filter(p => p.id !== playerId)
    // 선택 목록에서도 제거
    selectedPlayers.value = selectedPlayers.value.filter(id => id !== playerId)
    
    // 제약조건에서도 제거된 선수 관련 제약조건 정리
    await fetchConstraints()
    
    alert('선수가 삭제되었습니다.')
  } catch (error) {
    alert((error as Error).message)
  }
}

onMounted(() => {
  fetchPlayers()
  fetchConstraints()
})
</script>

<style scoped>
.container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

h1 {
  margin-bottom: 20px;
  color: #333;
}

.button-group {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.button-group-left {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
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

.btn-danger {
  background-color: #dc3545;
  color: white;
}

.btn-danger:hover {
  background-color: #c82333;
}

.btn-success {
  background-color: #28a745;
  color: white;
}

.btn-success:hover {
  background-color: #218838;
}

.player-list {
  overflow-x: auto;
}

.player-table {
  width: 100%;
  border-collapse: collapse;
  background-color: white;
  box-shadow: 0 2px 4px rgba(0,0,0,0.1);
}

.player-table thead {
  background-color: #f8f9fa;
}

.player-table th,
.player-table td {
  padding: 12px;
  text-align: left;
  border-bottom: 1px solid #dee2e6;
}

.player-table th {
  font-weight: 600;
  color: #495057;
}

.player-table tbody tr:hover {
  background-color: #f8f9fa;
}

.btn-small {
  padding: 5px 10px;
  border: none;
  border-radius: 3px;
  cursor: pointer;
  font-size: 12px;
  margin-right: 5px;
}

.btn-edit {
  background-color: #ffc107;
  color: #000;
}

.btn-edit:hover {
  background-color: #e0a800;
}

.btn-delete {
  background-color: #dc3545;
  color: white;
}

.btn-delete:hover {
  background-color: #c82333;
}

.add-player-link {
  color: #495057;
  cursor: pointer;
  font-weight: bold;
  font-size: 18px;
  user-select: none;
}

.add-player-link:hover {
  color: #212529;
}

.empty-message {
  text-align: center;
  color: #6c757d;
  padding: 40px;
}

input[type="checkbox"] {
  width: 18px;
  height: 18px;
  cursor: pointer;
}

input[type="checkbox"]:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.position-stats-section {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #e7f3ff;
  border-radius: 4px;
  border: 1px solid #b3d9ff;
}

.position-stats-section h3 {
  margin-top: 0;
  margin-bottom: 10px;
  color: #333;
  font-size: 16px;
}

.position-stats {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.position-stat-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.position-label {
  font-weight: 600;
  color: #495057;
  font-size: 14px;
}

.position-count {
  background-color: #007bff;
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
  font-weight: 600;
  font-size: 14px;
  min-width: 30px;
  text-align: center;
}

.position-count-warning {
  background-color: #dc3545 !important;
}

.position-lock-info {
  color: #28a745;
  font-weight: 600;
  font-size: 12px;
  margin-left: 8px;
}

.position-locks-section {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #fff3cd;
  border-radius: 4px;
  border: 1px solid #ffc107;
}

.position-locks-section h3 {
  margin-top: 0;
  margin-bottom: 15px;
  color: #333;
  font-size: 16px;
}

.position-locks {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.position-lock-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.position-lock-selects {
  display: flex;
  gap: 10px;
  flex: 1;
}

.position-lock-select {
  flex: 1;
  padding: 6px 10px;
  border: 1px solid #ced4da;
  border-radius: 4px;
  font-size: 14px;
  max-width: 200px;
}

.position-lock-select:disabled {
  background-color: #e9ecef;
  cursor: not-allowed;
}

.btn-clear {
  padding: 5px 10px;
  background-color: #6c757d;
  color: white;
  border: none;
  border-radius: 3px;
  cursor: pointer;
  font-size: 12px;
}

.btn-clear:hover {
  background-color: #5a6268;
}

.constraints-section {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #f8f9fa;
  border-radius: 4px;
  border: 1px solid #dee2e6;
}

.constraints-section h3 {
  margin-top: 0;
  margin-bottom: 15px;
  color: #333;
  font-size: 18px;
}

.constraint-group {
  margin-bottom: 15px;
}

.constraint-group:last-child {
  margin-bottom: 0;
}

.constraint-group h4 {
  margin: 0 0 10px 0;
  color: #495057;
  font-size: 14px;
  font-weight: 600;
}

.constraint-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  margin-bottom: 5px;
  background-color: white;
  border-radius: 4px;
  border: 1px solid #dee2e6;
}

.constraint-players {
  flex: 1;
  color: #495057;
  font-size: 14px;
}

</style>
