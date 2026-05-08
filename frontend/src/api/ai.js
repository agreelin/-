import request from './request'

export function summarizeNote(noteId) {
  return request.post(`/api/ai/summarize/${noteId}`)
}

export function summarizeWithContext(payload, timeout = 60000) {
  return request.post('/api/ai/summarize', payload, { timeout })
}

export async function chatSse(payload, onChunk) {
  return streamPost('/api/ai/chat', payload, onChunk)
}

export async function continueSse(payload, onChunk) {
  return streamPost('/api/ai/continue', payload, onChunk)
}

export async function polishSse(payload, onChunk) {
  return streamPost('/api/ai/polish', payload, onChunk)
}

export async function expandSse(payload, onChunk) {
  return streamPost('/api/ai/expand', payload, onChunk)
}

async function streamPost(url, payload, onChunk) {
  const token = localStorage.getItem('xueji_token')
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(payload),
  })

  if (!response.ok || !response.body) {
    throw new Error('SSE请求失败')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  while (true) {
    const { value, done } = await reader.read()
    if (done) {
      break
    }
    buffer += decoder.decode(value, { stream: true })
    const chunks = buffer.split('\n\n')
    buffer = chunks.pop() || ''

    for (const chunk of chunks) {
      const line = chunk.trim()
      if (!line.startsWith('data:')) {
        continue
      }
      const payloadText = line.replace(/^data:\s*/, '')
      if (!payloadText || payloadText === '[DONE]') {
        continue
      }
      try {
        const parsed = JSON.parse(payloadText)
        const text = parsed?.choices?.[0]?.delta?.content || ''
        if (text) {
          onChunk(text)
        }
      } catch {
        onChunk(payloadText)
      }
    }
  }
}
