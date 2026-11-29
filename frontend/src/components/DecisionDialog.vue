<script setup>
import { ref } from 'vue'

const props = defineProps({
  approve: Boolean,
  leave: { type: Object, required: true },
  busy: Boolean
})
const emit = defineEmits(['confirm', 'cancel'])
const comment = ref('')
</script>

<template>
  <div class="modal d-block" tabindex="-1" style="background: rgba(0,0,0,.4)" @click.self="emit('cancel')">
    <div class="modal-dialog modal-dialog-centered">
      <form class="modal-content" @submit.prevent="emit('confirm', comment)">
        <div class="modal-header">
          <h5 class="modal-title">{{ approve ? 'Valider la demande' : 'Refuser la demande' }}</h5>
          <button type="button" class="btn-close" aria-label="Fermer" @click="emit('cancel')"></button>
        </div>
        <div class="modal-body">
          <p class="mb-3">
            <strong>{{ leave.employeeName }}</strong> — {{ leave.workingDays }} jour(s) ouvré(s)
          </p>
          <label class="form-label" for="decisionComment">
            Commentaire <span class="text-secondary">{{ approve ? '(facultatif)' : '(recommandé)' }}</span>
          </label>
          <textarea id="decisionComment" v-model="comment" rows="3" maxlength="500" class="form-control"
                    :placeholder="approve ? 'Bonnes vacances !' : 'Raison du refus…'"></textarea>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-light" @click="emit('cancel')">Annuler</button>
          <button class="btn" :class="approve ? 'btn-success' : 'btn-danger'" :disabled="busy">
            <span v-if="busy" class="spinner-border spinner-border-sm me-1"></span>{{ approve ? 'Valider' : 'Refuser' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
