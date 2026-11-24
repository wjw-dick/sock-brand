<script setup lang="ts">
import { reactive, ref } from 'vue'
import { api } from '@/api'
import { t } from '@/i18n'

const props = withDefaults(
  defineProps<{
    type?: 'OEM' | 'WHOLESALE'
    showType?: boolean
    compact?: boolean
  }>(),
  { type: 'WHOLESALE', showType: false, compact: false }
)

const emit = defineEmits<{ submitted: [] }>()

const form = reactive({
  type: props.type,
  contactName: '',
  phone: '',
  company: '',
  email: '',
  requirement: ''
})

const submitting = ref(false)
const success = ref(false)
const error = ref('')

function validate(): string {
  if (!form.contactName.trim() || !form.phone.trim()) return t('common.required')
  if (!/^[0-9+\-\s()]{6,24}$/.test(form.phone.trim())) {
    return t('common.required')
  }
  if (
    form.email.trim() &&
    !/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(form.email.trim())
  ) {
    return t('common.required')
  }
  return ''
}

async function submit() {
  error.value = validate()
  if (error.value) return
  submitting.value = true
  try {
    await api.inquiry({
      type: form.type,
      contactName: form.contactName.trim(),
      phone: form.phone.trim(),
      company: form.company.trim(),
      email: form.email.trim(),
      requirement: form.requirement.trim(),
      source: 'PORTAL'
    })
    success.value = true
    emit('submitted')
  } catch {
    error.value = t('common.failed')
  } finally {
    submitting.value = false
  }
}

function reset() {
  success.value = false
  form.contactName = ''
  form.phone = ''
  form.company = ''
  form.email = ''
  form.requirement = ''
  error.value = ''
}
</script>

<template>
  <div class="inquiry-form" :class="{ compact }">
    <div v-if="success" class="form-success">
      <p class="form-success-title">{{ t('common.success') }}</p>
      <p class="form-message">{{ t('common.privacy') }}</p>
      <button type="button" class="btn" @click="reset">
        {{ t('common.submit') }}
      </button>
    </div>

    <form v-else class="form-grid" @submit.prevent="submit">
      <div v-if="showType" class="field field--full">
        <label for="inquiry-type">{{ t('contact.type') }}</label>
        <select id="inquiry-type" v-model="form.type">
          <option value="WHOLESALE">{{ t('contact.typeWholesale') }}</option>
          <option value="OEM">{{ t('contact.typeOem') }}</option>
        </select>
      </div>

      <div class="field">
        <label for="inquiry-name">{{ t('common.contactName') }} *</label>
        <input id="inquiry-name" v-model="form.contactName" type="text" autocomplete="name" required />
      </div>

      <div class="field">
        <label for="inquiry-phone">{{ t('common.phone') }} *</label>
        <input id="inquiry-phone" v-model="form.phone" type="tel" autocomplete="tel" required />
      </div>

      <div class="field">
        <label for="inquiry-company">{{ t('common.company') }}</label>
        <input id="inquiry-company" v-model="form.company" type="text" autocomplete="organization" />
      </div>

      <div class="field">
        <label for="inquiry-email">{{ t('common.email') }}</label>
        <input id="inquiry-email" v-model="form.email" type="email" autocomplete="email" />
      </div>

      <div class="field field--full">
        <label for="inquiry-requirement">{{ t('common.requirement') }}</label>
        <textarea
          id="inquiry-requirement"
          v-model="form.requirement"
          :placeholder="t('common.requirementPlaceholder')"
        />
      </div>

      <div class="field field--full form-actions">
        <button class="btn btn--solid" type="submit" :disabled="submitting">
          {{ submitting ? t('common.submitting') : t('common.submit') }}
        </button>
        <p class="form-message">{{ t('common.privacy') }}</p>
      </div>

      <p v-if="error" class="form-message error field--full">{{ error }}</p>
    </form>
  </div>
</template>

<style scoped>
.inquiry-form {
  background: var(--paper);
  border: 1px solid var(--line);
  padding: clamp(24px, 3.6vw, 44px);
}
.inquiry-form.compact {
  padding: clamp(20px, 3vw, 32px);
}
.form-actions {
  display: flex;
  align-items: center;
  gap: 18px;
  flex-wrap: wrap;
  margin-top: 4px;
}
.form-actions .form-message {
  color: var(--muted);
  font-size: 11px;
  max-width: 260px;
}
.form-success {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 16px;
  padding: 18px 0;
}
.form-success-title {
  font-family: var(--font-serif);
  font-size: 24px;
  line-height: 1.4;
  color: var(--green);
}
</style>
