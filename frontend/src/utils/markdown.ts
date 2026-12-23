import { marked } from 'marked'
import hljs from 'highlight.js'
import DOMPurify from 'dompurify'
import 'highlight.js/styles/github.css'

marked.setOptions({ gfm: true, breaks: true })
marked.use({
  renderer: {
    code(token: any) {
      const text: string = token.text || ''
      const lang: string | undefined = token.lang
      const valid = lang && hljs.getLanguage(lang)
      const code = valid
        ? hljs.highlight(text, { language: lang as string }).value
        : hljs.highlightAuto(text).value
      return `<pre><code class="hljs language-${lang || ''}">${code}</code></pre>`
    }
  }
})

export function renderMarkdown(md: string): string {
  if (!md) return ''
  return DOMPurify.sanitize(marked.parse(md, { async: false }) as string)
}
