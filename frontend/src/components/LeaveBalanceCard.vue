<script setup>
import { computed } from 'vue'

const props = defineProps({ balance: { type: Object, required: true } })
const usedPct = computed(() => Math.min(100, Math.round(((props.balance.taken + props.balance.pending) / props.balance.allowance) * 100)))
</script>

<template>
  <div class="card h-100">
    <div class="card-body d-flex align-items-center gap-4">
      <div class="balance-ring" :style="{ '--p': usedPct }" role="img"
           :aria-label="`${balance.remaining} jours restants sur ${balance.allowance}`">
        <div>
          <div class="text-center lh-1">
            <div class="fs-4 fw-semibold">{{ balance.remaining }}</div>
            <div class="small text-secondary">restants</div>
          </div>
        </div>
      </div>
      <div class="small">
        <div class="fw-semibold mb-2">Congés payés {{ balance.year }}</div>
        <div class="d-flex justify-content-between gap-4"><span class="text-secondary">Acquis</span><span>{{ balance.allowance }} j</span></div>
        <div class="d-flex justify-content-between gap-4"><span class="text-secondary">Pris / validés</span><span>{{ balance.taken }} j</span></div>
        <div class="d-flex justify-content-between gap-4"><span class="text-secondary">En attente</span><span>{{ balance.pending }} j</span></div>
      </div>
    </div>
  </div>
</template>
