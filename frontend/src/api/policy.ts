/**
 * 政策管理 API
 * 支持 PDF/TXT/MD/DOCX/CSV/XLSX 文件格式
 */

import { getApiBaseUrl } from '../stores/config'

const API_BASE = getApiBaseUrl()

export interface ImportParams {
  file: File
  policyName: string
  policyId?: string
  policyDate?: string
  sourceUrl?: string
  attachmentFiles?: File[]
}

export interface ImportResult {
  ingestedClauseCount: number
  vectorEnabled: boolean
}

export interface ImportProgressCallback {
  (percent: number): void
}

/**
 * 上传政策文件，解析并向量化入库
 */
export function importPolicyFile(
  params: ImportParams,
  onProgress?: ImportProgressCallback
): Promise<ImportResult> {
  const form = new FormData()
  form.append('file', params.file)
  form.append('policyName', params.policyName)
  if (params.policyId?.trim()) form.append('policyId', params.policyId.trim())
  if (params.policyDate?.trim()) form.append('policyDate', params.policyDate.trim())
  if (params.sourceUrl?.trim()) form.append('sourceUrl', params.sourceUrl.trim())

  const hasAttachment = params.attachmentFiles && params.attachmentFiles.length > 0
  if (hasAttachment) {
    form.append('hasAttachment', 'true')
    params.attachmentFiles.forEach((f) => form.append('attachmentFiles', f))
  }

  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('POST', `${API_BASE}/api/policy/import`, true)

    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable && onProgress) {
        onProgress((e.loaded / e.total) * 100)
      }
    }

    xhr.onreadystatechange = () => {
      if (xhr.readyState !== 4) return

      let data: ImportResult & { error?: string } | null = null
      try {
        data = xhr.responseText ? JSON.parse(xhr.responseText) : null
      } catch {
        data = null
      }

      if (xhr.status >= 200 && xhr.status < 300) {
        resolve({
          ingestedClauseCount: data?.ingestedClauseCount ?? 0,
          vectorEnabled: data?.vectorEnabled ?? true,
        })
      } else {
        reject(new Error(data?.error || `上传失败：HTTP ${xhr.status}`))
      }
    }

    xhr.onerror = () => reject(new Error('请求失败，请检查后端服务'))

    xhr.send(form)
  })
}
