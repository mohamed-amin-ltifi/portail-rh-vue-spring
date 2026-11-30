<script setup>
import { computed, ref } from 'vue'
import { ANNOUNCEMENT_CATEGORIES, timeAgo, formatDateTime } from '../format'

const props = defineProps({
  announcement: { type: Object, required: true },
  compact: Boolean,
  editable: Boolean
})
defineEmits(['edit', 'delete'])

const LIMIT = 220
const expanded = ref(false)
const cat = computed(() => ANNOUNCEMENT_CATEGORIES[props.announcement.category])
const long = computed(() => props.announcement.content.length > LIMIT)
const body = computed(() => (expanded.value || !long.value ? props.announcement.content
  : props.announcement.content.slice(0, LIMIT).trimEnd() + '…'))
</script>

<template>
  <article class="card h-100" :class="{ 'border-start border-4 border-primary': announcement.pinned }">
    <div class="card-body d-flex flex-column">
      <div class="d-flex align-items-center gap-2 mb-2 small">
        <span class="badge" :class="`text-bg-${cat.color}`"><i class="bi me-1" :class="cat.icon"></i>{{ cat.label }}</span>
        <span v-if="announcement.pinned" class="text-primary"><i class="bi bi-pin-angle-fill"></i> Épinglée</span>
        <span class="text-secondary ms-auto" :title="formatDateTime(announcement.createdAt)">{{ timeAgo(announcement.createdAt) }}</span>
      </div>
      <h3 class="h6 mb-2">{{ announcement.title }}</h3>
      <p class="announcement-body small text-body-secondary mb-2" :class="{ 'flex-grow-1': compact }">
        {{ compact ? announcement.content.slice(0, 140) + (announcement.content.length > 140 ? '…' : '') : body }}
      </p>
      <button v-if="!compact && long" class="btn btn-link btn-sm p-0 align-self-start mb-2" @click="expanded = !expanded">
        {{ expanded ? 'Réduire' : 'Lire la suite' }}
      </button>
      <div class="d-flex align-items-center small text-secondary mt-auto">
        <span><i class="bi bi-person me-1"></i>{{ announcement.authorName }}<template v-if="announcement.updatedAt"> · modifiée</template></span>
        <span v-if="editable" class="ms-auto">
          <button class="btn btn-sm btn-outline-secondary me-1" title="Modifier" @click="$emit('edit', announcement)">
            <i class="bi bi-pencil"></i><span class="visually-hidden">Modifier</span>
          </button>
          <button class="btn btn-sm btn-outline-danger" title="Supprimer" @click="$emit('delete', announcement)">
            <i class="bi bi-trash"></i><span class="visually-hidden">Supprimer</span>
          </button>
        </span>
      </div>
    </div>
  </article>
</template>
