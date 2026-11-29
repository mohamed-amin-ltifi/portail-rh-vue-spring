<script setup>
defineProps({ title: String, message: String, busy: Boolean })
defineEmits(['confirm', 'cancel'])
</script>

<template>
  <div class="modal d-block" tabindex="-1" style="background: rgba(0,0,0,.4)" @click.self="$emit('cancel')">
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header">
          <h5 class="modal-title">{{ title }}</h5>
          <button type="button" class="btn-close" aria-label="Fermer" @click="$emit('cancel')"></button>
        </div>
        <div class="modal-body">{{ message }}</div>
        <div class="modal-footer">
          <button class="btn btn-light" @click="$emit('cancel')">Annuler</button>
          <button class="btn btn-danger" :disabled="busy" @click="$emit('confirm')">
            <span v-if="busy" class="spinner-border spinner-border-sm me-1"></span>Supprimer
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
