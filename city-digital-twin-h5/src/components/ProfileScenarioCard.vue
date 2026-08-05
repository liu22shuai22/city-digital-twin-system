<template>
  <article class="scenario-card" @click="$emit('open')">
    <div class="scenario-head">
      <span class="scenario-tag">方案 {{ index + 1 }}</span>
      <span class="deadline-tag" :class="{ urgent }">
        {{ deadline }}
      </span>
    </div>
    <h3 class="scenario-title">{{ title }}</h3>
    <p class="scenario-desc">{{ desc }}</p>

    <div class="progress-block">
      <div class="progress-labels">
        <span class="label-agree">支持 {{ agreePercent }}%</span>
        <span class="label-count">{{ voteSummary }}</span>
      </div>
      <div class="progress-track">
        <div
          class="progress-fill agree"
          :style="{ width: agreeWidth + '%' }"
        />
      </div>
    </div>

    <div class="scenario-foot">
      <span class="foot-hint">{{ hasVoted ? '已参与本方案' : '点击查看详情后投票' }}</span>
      <span v-if="hasVoted" class="vote-status-done">已投票</span>
      <span v-else class="vote-cta" @click.stop="$emit('vote')">去投票</span>
    </div>
  </article>
</template>

<script setup lang="ts">
defineProps<{
  index: number
  title: string
  desc: string
  deadline: string
  urgent: boolean
  agreePercent: number
  voteSummary: string
  agreeWidth: number
  hasVoted: boolean
}>()

defineEmits<{
  open: []
  vote: []
}>()
</script>

<style scoped>
.scenario-card {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(25, 137, 250, 0.06);
}

.scenario-card:active {
  transform: scale(0.995);
  background: #fafcff;
}

.scenario-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.scenario-tag {
  font-size: 11px;
  font-weight: 600;
  color: #1989fa;
  background: #ecf5ff;
  padding: 3px 8px;
  border-radius: 6px;
}

.deadline-tag {
  font-size: 11px;
  color: #646566;
  background: #f2f4f7;
  padding: 3px 8px;
  border-radius: 6px;
  white-space: nowrap;
}

.deadline-tag.urgent {
  color: #ed6a0c;
  background: #fff7e8;
  font-weight: 600;
}

.scenario-title {
  font-size: 16px;
  font-weight: 600;
  color: #323233;
  line-height: 1.4;
  margin: 0 0 6px;
}

.scenario-desc {
  font-size: 13px;
  color: #969799;
  line-height: 1.5;
  margin: 0 0 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.progress-block {
  margin-bottom: 12px;
}

.progress-labels {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  font-size: 12px;
}

.label-agree {
  font-size: 13px;
  font-weight: 700;
  color: #07c160;
  flex-shrink: 0;
}

.label-count {
  font-size: 12px;
  color: #969799;
  text-align: right;
}

.progress-track {
  height: 8px;
  background: #f0f0f0;
  border-radius: 4px;
  overflow: hidden;
}

.progress-fill.agree {
  height: 100%;
  background: linear-gradient(90deg, #52c41a, #00b4db);
  border-radius: 4px;
  transition: width 0.6s cubic-bezier(0.12, 0, 0.39, 0);
}

.scenario-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 12px;
  border-top: 1px solid #f2f3f5;
}

.foot-hint {
  font-size: 12px;
  color: #969799;
  min-width: 0;
}

.vote-cta {
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #1989fa, #3aa1ff);
  padding: 8px 16px;
  border-radius: 16px;
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.28);
}

.vote-status-done {
  flex-shrink: 0;
  font-size: 12px;
  color: #07c160;
  font-weight: 600;
  background: #e8f8ef;
  padding: 6px 12px;
  border-radius: 14px;
}
</style>
