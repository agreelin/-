export function parseWikiLinks(content = '') {
  const regex = /\[\[([^\[\]|]+)(?:\|[^\[\]]+)?\]\]/g
  const result = []
  let match = regex.exec(content)
  while (match) {
    result.push(match[1])
    match = regex.exec(content)
  }
  return [...new Set(result)]
}

export function getSuggestKeyword(content = '') {
  const match = content.match(/\[\[([^\]]{0,30})$/)
  return match ? match[1] : ''
}
