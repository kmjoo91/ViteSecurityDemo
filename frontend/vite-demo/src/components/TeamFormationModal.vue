<template>
  <div v-if="show" class="modal-overlay" @click="handleClose">
    <div class="modal-content team-modal" @click.stop>
      <div class="modal-header">
        <h2>팀 편성 결과 ({{ results.length }}개)</h2>
        <div class="header-actions">
          <button @click="copyAllToClipboard" class="btn-copy-all">전체 복사</button>
          <button @click="handleClose" class="close-btn">×</button>
        </div>
      </div>

      <div class="modal-body">
        <div 
          v-for="(result, index) in results" 
          :key="index" 
          class="team-result-item"
        >
          <div class="result-header">
            <span class="result-rank">#{{ index + 1 }}</span>
            <span class="result-fairness">공정성 점수: {{ result.fairnessScore }}</span>
            <button @click="copyToClipboard(index)" class="btn-copy">복사</button>
          </div>
          <div class="teams-container">
            <div class="team-box team-a">
              <h4>{{ result.teamA.teamName }} (MMR: {{ result.teamA.totalMmr }})</h4>
              <div class="team-players">
                <div 
                  v-for="player in result.teamA.players" 
                  :key="player.playerId"
                  class="team-player"
                >
                  <span class="player-position">{{ player.position }}</span>
                  <span class="player-name">{{ player.playerName }}</span>
                  <span class="player-mmr">({{ player.mmr }})</span>
                </div>
              </div>
            </div>
            <div class="vs-divider">VS</div>
            <div class="team-box team-b">
              <h4>{{ result.teamB.teamName }} (MMR: {{ result.teamB.totalMmr }})</h4>
              <div class="team-players">
                <div 
                  v-for="player in result.teamB.players" 
                  :key="player.playerId"
                  class="team-player"
                >
                  <span class="player-position">{{ player.position }}</span>
                  <span class="player-name">{{ player.playerName }}</span>
                  <span class="player-mmr">({{ player.mmr }})</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="modal-footer">
        <button @click="handleClose" class="btn btn-primary">닫기</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

interface TeamFormationResult {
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
}

interface Props {
  show: boolean
  results: TeamFormationResult[]
}

interface Emits {
  (event: 'close'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

function handleClose() {
  emit('close')
}

function formatResultText(index: number, result: TeamFormationResult): string {
  // 포지션 순서대로 정렬
  const positions = ['TOP', 'JG', 'MID', 'ADC', 'SUP']
  
  let text = `${index + 1}. --\n`
  
  // 각 포지션별로 Team A와 Team B 선수 나열
  for (const position of positions) {
    const teamAPlayer = result.teamA.players.find(p => p.position === position)
    const teamBPlayer = result.teamB.players.find(p => p.position === position)
    
    if (teamAPlayer && teamBPlayer) {
      text += `${teamAPlayer.playerName} ${teamBPlayer.playerName}\n`
    }
  }
  
  return text
}

function copyToClipboard(index: number) {
  const result = props.results[index]
  if (!result) return

  const text = formatResultText(index, result)

  // 클립보드에 복사
  navigator.clipboard.writeText(text).then(() => {
    alert('클립보드에 복사되었습니다.')
  }).catch(err => {
    console.error('복사 실패:', err)
    // fallback: 텍스트 영역을 사용한 복사
    const textArea = document.createElement('textarea')
    textArea.value = text
    textArea.style.position = 'fixed'
    textArea.style.opacity = '0'
    document.body.appendChild(textArea)
    textArea.select()
    try {
      document.execCommand('copy')
      alert('클립보드에 복사되었습니다.')
    } catch (e) {
      alert('복사에 실패했습니다.')
    }
    document.body.removeChild(textArea)
  })
}

function copyAllToClipboard() {
  if (props.results.length === 0) {
    alert('복사할 결과가 없습니다.')
    return
  }

  // 모든 결과를 포맷팅하여 합치기
  let allText = ''
  for (let i = 0; i < props.results.length; i++) {
    allText += formatResultText(i, props.results[i])
    // 마지막 결과가 아니면 빈 줄 추가
    if (i < props.results.length - 1) {
      allText += '\n'
    }
  }

  // 클립보드에 복사
  navigator.clipboard.writeText(allText).then(() => {
    alert(`전체 ${props.results.length}개의 결과가 클립보드에 복사되었습니다.`)
  }).catch(err => {
    console.error('복사 실패:', err)
    // fallback: 텍스트 영역을 사용한 복사
    const textArea = document.createElement('textarea')
    textArea.value = allText
    textArea.style.position = 'fixed'
    textArea.style.opacity = '0'
    document.body.appendChild(textArea)
    textArea.select()
    try {
      document.execCommand('copy')
      alert(`전체 ${props.results.length}개의 결과가 클립보드에 복사되었습니다.`)
    } catch (e) {
      alert('복사에 실패했습니다.')
    }
    document.body.removeChild(textArea)
  })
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

.team-modal {
  background: white;
  border-radius: 8px;
  width: 90%;
  max-width: 1000px;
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
  position: sticky;
  top: 0;
  background: white;
  z-index: 10;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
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

.team-result-item {
  background-color: #f8f9fa;
  border-radius: 8px;
  padding: 15px;
  margin-bottom: 20px;
  border: 2px solid #dee2e6;
}

.team-result-item:last-child {
  margin-bottom: 0;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 2px solid #dee2e6;
}

.result-rank {
  font-size: 18px;
  font-weight: 700;
  color: #007bff;
}

.result-fairness {
  font-size: 14px;
  color: #6c757d;
  font-weight: 600;
}

.btn-copy {
  padding: 6px 12px;
  background-color: #28a745;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
}

.btn-copy:hover {
  background-color: #218838;
}

.btn-copy-all {
  padding: 8px 16px;
  background-color: #007bff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
}

.btn-copy-all:hover {
  background-color: #0056b3;
}

.teams-container {
  display: flex;
  align-items: center;
  gap: 20px;
}

.team-box {
  flex: 1;
  padding: 15px;
  border-radius: 6px;
  background-color: white;
}

.team-a {
  border-left: 4px solid #007bff;
}

.team-b {
  border-left: 4px solid #28a745;
}

.team-box h4 {
  margin: 0 0 10px 0;
  color: #333;
  font-size: 16px;
}

.team-players {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.team-player {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px;
  background-color: #f8f9fa;
  border-radius: 4px;
}

.player-position {
  font-weight: 600;
  color: #007bff;
  min-width: 40px;
  font-size: 12px;
}

.player-name {
  flex: 1;
  color: #495057;
  font-size: 14px;
}

.player-mmr {
  color: #6c757d;
  font-size: 12px;
}

.vs-divider {
  font-size: 20px;
  font-weight: 700;
  color: #6c757d;
  padding: 0 10px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  padding: 20px;
  border-top: 1px solid #dee2e6;
  position: sticky;
  bottom: 0;
  background: white;
}

.btn {
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: background-color 0.3s;
}

.btn-primary {
  background-color: #007bff;
  color: white;
}

.btn-primary:hover {
  background-color: #0056b3;
}
</style>

