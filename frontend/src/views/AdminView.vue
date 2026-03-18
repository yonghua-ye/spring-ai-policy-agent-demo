<template>
  <div class="admin-view">
    <div class="admin-card">
      <div class="card-header">
        <div class="header-content">
          <div class="title-wrapper">
            <div class="title-icon">
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M14 2H6C5.46957 2 4.96086 2.21071 4.58579 2.58579C4.21071 2.96086 4 3.46957 4 4V20C4 20.5304 4.21071 21.0391 4.58579 21.4142C4.96086 21.7893 5.46957 22 6 22H18C18.5304 22 19.0391 21.7893 19.4142 21.4142C19.7893 21.0391 20 20.5304 20 20V8L14 2Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                <path d="M14 2V8H20" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
            </div>
            <div>
              <h1>政策文档管理</h1>
              <p class="card-desc">上传政策文件，自动解析并向量化入库</p>
            </div>
          </div>
          <div class="supported-formats">
            <span class="format-badge">PDF</span>
            <span class="format-badge">DOCX</span>
            <span class="format-badge">TXT</span>
            <span class="format-badge">MD</span>
            <span class="format-badge">CSV</span>
            <span class="format-badge">XLSX</span>
          </div>
        </div>
      </div>
      <div class="card-body">
        <div class="form-grid">
          <div class="form-group full-width">
            <label for="file" class="file-upload-label">
              <div
                class="file-upload-area"
                :class="{ 'is-dragover': mainDragOver }"
                @dragover.prevent="onMainDragOver"
                @dragleave.prevent="onMainDragLeave"
                @drop.prevent="onMainDrop"
              >
                <svg width="32" height="32" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M21 15V19C21 19.5304 20.7893 20.0391 20.4142 20.4142C20.0391 20.7893 19.5304 21 19 21H5C4.46957 21 3.96086 20.7893 3.58579 20.4142C3.21071 20.0391 3 19.5304 3 19V15" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                  <path d="M17 8L12 3L7 8" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                  <path d="M12 3V15" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                </svg>
                <span class="upload-text">
                  <span v-if="selectedFile" class="selected-file">📄 {{ selectedFile.name }}</span>
                  <span v-else>点击或拖拽上传文件</span>
                </span>
                <span class="upload-hint">支持 PDF、DOCX、TXT、MD、CSV、XLSX 格式</span>
              </div>
              <input id="file" type="file" accept=".pdf,.docx,.txt,.md,.csv,.xlsx" @change="onFileChange" class="file-input" />
            </label>
          </div>
          <div class="form-group">
            <label for="policyName">
              <span class="label-icon">📋</span>
              政策名称 <span class="required">*</span>
            </label>
            <input id="policyName" v-model="policyName" placeholder="例如：供水条例" class="input" />
          </div>
          <div class="form-group">
            <label for="policyId">
              <span class="label-icon">🏷️</span>
              政策编号
            </label>
            <input id="policyId" v-model="policyId" placeholder="CN-2026-001" class="input" />
          </div>
          <div class="form-group">
            <label for="policyDate">
              <span class="label-icon">📅</span>
              发布日期
            </label>
            <input id="policyDate" v-model="policyDate" type="date" class="input" />
          </div>
          <div class="form-group">
            <label for="sourceUrl">
              <span class="label-icon">🔗</span>
              来源链接
            </label>
            <input id="sourceUrl" v-model="sourceUrl" placeholder="https://example.gov/policy/..." class="input" />
          </div>
          <div class="form-group full-width">
            <label class="checkbox-label">
              <div class="checkbox-wrapper">
                <input type="checkbox" v-model="hasAttachment" class="checkbox-input" />
                <span class="checkbox-custom"></span>
              </div>
              <span class="checkbox-text">包含附件</span>
            </label>
          </div>
          <div v-show="hasAttachment" class="form-group full-width attachment-panel">
            <label class="attachment-label">
              <span class="label-icon">📎</span>
              附件列表
            </label>
            <div
              class="attachment-drop-zone"
              :class="{ 'is-dragover': attachmentDragOver }"
              @dragover.prevent="onAttachmentDragOver"
              @dragleave.prevent="onAttachmentDragLeave"
              @drop.prevent="onAttachmentDrop"
            >
              <div class="attachment-list">
                <div v-for="(f, i) in attachmentFiles" :key="i" class="attachment-item">
                  <div class="attachment-info">
                    <span class="attachment-icon">📄</span>
                    <span>{{ f.name }}</span>
                  </div>
                  <button type="button" class="remove-btn" @click="removeAttachment(i)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                      <path d="M18 6L6 18M6 6L18 18" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                    </svg>
                  </button>
                </div>
                <div v-if="attachmentFiles.length === 0" class="no-attachments">
                  暂无附件，点击下方按钮添加或拖拽文件到此处
                </div>
              </div>
            </div>
            <button type="button" class="add-attachment" @click="triggerAttachmentSelect">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M12 5V19M5 12H19" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
              添加附件
            </button>
            <input ref="attachmentInput" type="file" accept=".pdf,.docx,.txt,.md,.csv,.xlsx" multiple class="hidden" @change="onAttachmentSelect" />
          </div>
        </div>
        <div class="actions">
          <button class="btn-primary" :disabled="uploading" @click="upload">
            <svg v-if="!uploading" width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M21 15V19C21 19.5304 20.7893 20.0391 20.4142 20.4142C20.0391 20.7893 19.5304 21 19 21H5C4.46957 21 3.96086 20.7893 3.58579 20.4142C3.21071 20.0391 3 19.5304 3 19V15" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M17 8L12 3L7 8" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M12 3V15" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
            <span v-if="uploading" class="btn-spinner"></span>
            <span v-else>上传并入库</span>
          </button>
          <button class="btn-outline" @click="fillExample1">
            <span class="btn-icon">1</span>
            示例 1
          </button>
          <button class="btn-outline" @click="fillExample2">
            <span class="btn-icon">2</span>
            示例 2
          </button>
        </div>
        <div v-if="progress > 0 || uploading" class="progress-section">
          <div class="progress-header">
            <span class="progress-text">{{ uploading ? '正在上传...' : '上传完成' }}</span>
            <span class="progress-percent">{{ Math.round(progress) }}%</span>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: progress + '%' }">
              <div class="progress-shine"></div>
            </div>
          </div>
        </div>
        <div v-if="message" :class="['alert', message.type]">
          <span class="alert-icon">{{ message.type === 'success' ? '✅' : '❌' }}</span>
          <span class="alert-text">{{ message.text }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { importPolicyFile } from '../api/policy'

const policyName = ref('')
const policyId = ref('')
const policyDate = ref('')
const sourceUrl = ref('')
const hasAttachment = ref(false)
const selectedFile = ref<File | null>(null)
const attachmentFiles = ref<File[]>([])
const attachmentInput = ref<HTMLInputElement>()
const uploading = ref(false)
const progress = ref(0)
const message = ref<{ text: string; type: 'success' | 'error' } | null>(null)
const mainDragOver = ref(false)
const attachmentDragOver = ref(false)

const ACCEPT_EXT = ['.pdf', '.docx', '.txt', '.md', '.csv', '.xlsx']

function isValidFile(file: File): boolean {
  const ext = '.' + (file.name.split('.').pop() ?? '').toLowerCase()
  return ACCEPT_EXT.includes(ext)
}

function onFileChange(e: Event) {
  const target = e.target as HTMLInputElement
  selectedFile.value = target.files?.[0] ?? null
}

function onMainDragOver(e: DragEvent) {
  e.preventDefault()
  if (e.dataTransfer?.types.includes('Files')) mainDragOver.value = true
}

function onMainDragLeave(e: DragEvent) {
  e.preventDefault()
  if (!(e.currentTarget as HTMLElement)?.contains(e.relatedTarget as Node)) {
    mainDragOver.value = false
  }
}

function onMainDrop(e: DragEvent) {
  e.preventDefault()
  mainDragOver.value = false
  const file = e.dataTransfer?.files?.[0]
  if (file && isValidFile(file)) {
    selectedFile.value = file
  } else if (file) {
    message.value = { text: '不支持该文件格式，请上传 PDF、DOCX、TXT、MD、CSV、XLSX', type: 'error' }
  }
}

function onAttachmentDragOver(e: DragEvent) {
  e.preventDefault()
  if (e.dataTransfer?.types.includes('Files')) attachmentDragOver.value = true
}

function onAttachmentDragLeave(e: DragEvent) {
  e.preventDefault()
  if (!(e.currentTarget as HTMLElement)?.contains(e.relatedTarget as Node)) {
    attachmentDragOver.value = false
  }
}

function onAttachmentDrop(e: DragEvent) {
  e.preventDefault()
  attachmentDragOver.value = false
  const files = e.dataTransfer?.files
  if (!files?.length) return
  for (let i = 0; i < files.length; i++) {
    const file = files[i]
    if (isValidFile(file)) {
      attachmentFiles.value.push(file)
    }
  }
  if (attachmentFiles.value.length === 0 && files.length > 0) {
    message.value = { text: '不支持拖入的文件格式，请上传 PDF、DOCX、TXT、MD、CSV、XLSX', type: 'error' }
  }
}

function triggerAttachmentSelect() {
  attachmentInput.value?.click()
}

function onAttachmentSelect(e: Event) {
  const target = e.target as HTMLInputElement
  const files = target.files
  if (files?.length) {
    for (let i = 0; i < files.length; i++) {
      const file = files[i]
      if (isValidFile(file)) attachmentFiles.value.push(file)
    }
    target.value = ''
  }
}

function removeAttachment(i: number) {
  attachmentFiles.value.splice(i, 1)
}

function fillExample1() {
  policyName.value = '供水条例'
  policyId.value = 'CN-2026-001'
  policyDate.value = '2026-02-11'
  sourceUrl.value = 'https://example.gov/policy/2026-001'
  message.value = { text: '已填充示例 1（请选择文件）', type: 'success' }
}

function fillExample2() {
  policyName.value = '税收优惠申报指南'
  policyId.value = 'CN-2026-002'
  policyDate.value = '2026-03-15'
  sourceUrl.value = ''
  message.value = { text: '已填充示例 2（请选择文件）', type: 'success' }
}

async function upload() {
  const file = selectedFile.value
  const name = policyName.value.trim()
  if (!file) {
    message.value = { text: '请先选择文件', type: 'error' }
    return
  }
  if (!name) {
    message.value = { text: '政策名称为必填项', type: 'error' }
    return
  }

  uploading.value = true
  progress.value = 0
  message.value = null

  try {
    const result = await importPolicyFile(
      {
        file,
        policyName: name,
        policyId: policyId.value.trim() || undefined,
        policyDate: policyDate.value.trim() || undefined,
        sourceUrl: sourceUrl.value.trim() || undefined,
        attachmentFiles: hasAttachment.value && attachmentFiles.value.length > 0 ? attachmentFiles.value : undefined,
      },
      (p) => { progress.value = p }
    )
    progress.value = 100
    message.value = {
      text: `上传成功\n写入向量分片数：${result.ingestedClauseCount}\n向量检索可用：${result.vectorEnabled}`,
      type: 'success',
    }
    attachmentFiles.value = []
  } catch (e) {
    message.value = { text: e instanceof Error ? e.message : '上传失败', type: 'error' }
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.admin-view {
  padding: 2rem 1.5rem;
  background: var(--bg-chat);
  min-height: 100%;
}

.admin-card {
  max-width: 720px;
  margin: 0 auto;
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  overflow: hidden;
}

.card-header {
  padding: 1.5rem 2rem;
  border-bottom: 1px solid var(--border);
  background: linear-gradient(135deg, var(--primary-subtle) 0%, var(--bg-card) 100%);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
}

.title-wrapper {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.title-icon {
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}

.card-header h1 {
  font-size: 1.4rem;
  font-weight: 700;
  color: var(--text);
  margin: 0 0 0.25rem 0;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.card-desc {
  font-size: 0.875rem;
  color: var(--text-muted);
  margin: 0;
}

.supported-formats {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}

.format-badge {
  padding: 0.25rem 0.625rem;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-full);
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--text-secondary);
  letter-spacing: 0.025em;
}

.card-body {
  padding: 2rem;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.25rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.form-group.full-width {
  grid-column: 1 / -1;
}

.form-group label {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--text);
}

.label-icon {
  font-size: 1rem;
}

.required {
  color: #ef4444;
}

.file-upload-label {
  cursor: pointer;
}

.file-upload-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
  padding: 2rem 1.5rem;
  background: linear-gradient(135deg, var(--primary-subtle) 0%, var(--bg-card) 100%);
  border: 2px dashed var(--border);
  border-radius: var(--radius-lg);
  transition: all var(--transition);
}

.file-upload-area:hover {
  border-color: var(--primary);
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.1) 0%, var(--bg-card) 100%);
}

.file-upload-area.is-dragover {
  border-color: var(--primary);
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.2) 0%, var(--bg-card) 100%);
  border-style: solid;
}

.file-upload-area:has(.selected-file) {
  border-style: solid;
  border-color: var(--primary);
  background: var(--primary-subtle);
}

.file-upload-area svg {
  color: var(--primary);
  opacity: 0.8;
}

.upload-text {
  font-size: 0.95rem;
  font-weight: 500;
  color: var(--text-secondary);
}

.selected-file {
  color: var(--primary);
  font-weight: 600;
}

.upload-hint {
  font-size: 0.8rem;
  color: var(--text-muted);
}

.file-input {
  display: none;
}

.input {
  padding: 0.625rem 1rem;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  font-size: 0.925rem;
  font-family: inherit;
  transition: all var(--transition);
  background: var(--bg-input);
  color: var(--text);
}

.input:focus {
  outline: none;
  border-color: var(--primary);
  box-shadow: 0 0 0 3px var(--border-focus);
}

.input::placeholder {
  color: var(--text-muted);
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 0.625rem;
  cursor: pointer;
  font-weight: 500;
  color: var(--text-secondary);
}

.checkbox-wrapper {
  position: relative;
  width: 20px;
  height: 20px;
}

.checkbox-input {
  position: absolute;
  opacity: 0;
  width: 100%;
  height: 100%;
  cursor: pointer;
  z-index: 1;
}

.checkbox-custom {
  position: absolute;
  top: 0;
  left: 0;
  width: 20px;
  height: 20px;
  background: var(--bg-card);
  border: 2px solid var(--border);
  border-radius: var(--radius-sm);
  transition: all var(--transition);
}

.checkbox-input:checked + .checkbox-custom {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  border-color: var(--primary);
}

.checkbox-input:checked + .checkbox-custom::after {
  content: '';
  position: absolute;
  left: 6px;
  top: 2px;
  width: 5px;
  height: 10px;
  border: solid white;
  border-width: 0 2px 2px 0;
  transform: rotate(45deg);
}

.checkbox-input:focus + .checkbox-custom {
  box-shadow: 0 0 0 3px var(--border-focus);
}

.checkbox-text {
  font-size: 0.9rem;
}

.attachment-panel {
  padding: 1.25rem;
  background: var(--bg-chat);
  border-radius: var(--radius);
  border: 1px solid var(--border);
}

.attachment-label {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--text);
  margin-bottom: 0.75rem;
}

.attachment-drop-zone {
  min-height: 80px;
  padding: 0.5rem;
  margin-bottom: 1rem;
  border-radius: var(--radius);
  border: 2px dashed transparent;
  transition: all var(--transition);
}

.attachment-drop-zone.is-dragover {
  border-color: var(--primary);
  background: rgba(99, 102, 241, 0.08);
}

.attachment-list {
  margin-bottom: 0;
}

.attachment-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.625rem 0.875rem;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  margin-bottom: 0.5rem;
  font-size: 0.875rem;
  transition: all var(--transition);
}

.attachment-item:hover {
  border-color: var(--primary);
  box-shadow: var(--shadow-sm);
}

.attachment-info {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.attachment-icon {
  font-size: 1.125rem;
}

.no-attachments {
  text-align: center;
  padding: 1.5rem;
  color: var(--text-muted);
  font-size: 0.875rem;
  font-style: italic;
}

.remove-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  background: transparent;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  border-radius: var(--radius-sm);
  transition: all var(--transition);
}

.remove-btn:hover {
  background: #fef2f2;
  color: #ef4444;
}

.add-attachment {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.625rem 1.25rem;
  background: var(--primary-subtle);
  color: var(--primary);
  border: 1px dashed var(--primary);
  border-radius: var(--radius);
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
  transition: all var(--transition);
}

.add-attachment:hover {
  background: rgba(99, 102, 241, 0.15);
  border-color: var(--primary-dark);
}

.add-attachment svg {
  color: var(--primary);
}

.hidden {
  display: none;
}

.actions {
  display: flex;
  gap: 0.75rem;
  margin-top: 1.5rem;
  flex-wrap: wrap;
}

.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.75rem 1.5rem;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: white;
  border: none;
  border-radius: var(--radius);
  font-size: 0.925rem;
  font-weight: 600;
  cursor: pointer;
  transition: all var(--transition);
  box-shadow: var(--shadow);
}

.btn-primary:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md), var(--glow);
}

.btn-primary:active:not(:disabled) {
  transform: translateY(0);
}

.btn-primary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-outline {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.75rem 1.25rem;
  background: transparent;
  color: var(--text-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  font-size: 0.875rem;
  font-weight: 500;
  cursor: pointer;
  transition: all var(--transition);
}

.btn-outline:hover {
  border-color: var(--primary);
  color: var(--primary);
  background: var(--primary-subtle);
}

.btn-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: 0.75rem;
  font-weight: 700;
}

.btn-spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.progress-section {
  margin-top: 1.5rem;
  padding: 1.25rem;
  background: var(--bg-chat);
  border-radius: var(--radius);
  border: 1px solid var(--border);
}

.progress-header {
  display: flex;
  justify-content: space-between;
  font-size: 0.875rem;
  color: var(--text-secondary);
  margin-bottom: 0.625rem;
  font-weight: 500;
}

.progress-percent {
  color: var(--primary);
  font-weight: 600;
}

.progress-bar {
  height: 8px;
  background: var(--border);
  border-radius: var(--radius-full);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--primary) 0%, var(--accent) 100%);
  border-radius: var(--radius-full);
  transition: width 0.3s ease;
  position: relative;
  overflow: hidden;
}

.progress-shine {
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(
    90deg,
    transparent,
    rgba(255, 255, 255, 0.3),
    transparent
  );
  animation: shine 1.5s infinite;
}

@keyframes shine {
  100% {
    left: 100%;
  }
}

.alert {
  display: flex;
  align-items: flex-start;
  gap: 0.75rem;
  margin-top: 1.25rem;
  padding: 1rem 1.25rem;
  border-radius: var(--radius);
  font-size: 0.9rem;
  line-height: 1.6;
  white-space: pre-wrap;
}

.alert.success {
  background: linear-gradient(135deg, #ecfdf5 0%, #d1fae5 100%);
  color: #047857;
  border: 1px solid #a7f3d0;
}

.alert.error {
  background: linear-gradient(135deg, #fef2f2 0%, #fee2e2 100%);
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.alert-icon {
  font-size: 1.125rem;
  flex-shrink: 0;
}

.alert-text {
  flex: 1;
}

@media (max-width: 640px) {
  .admin-view {
    padding: 1.5rem 1rem;
  }

  .card-header {
    padding: 1.25rem 1rem;
  }

  .header-content {
    flex-direction: column;
    align-items: flex-start;
  }

  .card-body {
    padding: 1.5rem 1rem;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .supported-formats {
    margin-top: 0.75rem;
  }

  .actions {
    flex-direction: column;
  }

  .btn-primary,
  .btn-outline {
    width: 100%;
    justify-content: center;
  }
}
</style>
