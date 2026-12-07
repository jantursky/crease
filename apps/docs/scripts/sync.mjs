// Copies files that live elsewhere in the repo into the docs site before a build.
//  - CHANGELOG.md          -> docs/_generated/changelog.md (without its top-level title)
//  - docs/prior-art.mdx    -> docs/_generated/faq.json (the FAQ section as FAQPage JSON-LD)
//  - samples/screenshots/* -> public/screenshots/* (both targets are gitignored)
import { cpSync, existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const root = new URL('../../../', import.meta.url)
const here = new URL('../', import.meta.url)
const path = (url) => fileURLToPath(url)

const changelog = new URL('CHANGELOG.md', root)
if (!existsSync(changelog)) {
  console.error(`sync: ${path(changelog)} is missing. The docs changelog page is generated from it.`)
  process.exit(1)
}
const lines = readFileSync(changelog, 'utf8').split('\n')
const body = lines[0]?.startsWith('# ') ? lines.slice(1).join('\n').trimStart() : lines.join('\n')
mkdirSync(new URL('docs/_generated/', here), { recursive: true })
writeFileSync(new URL('docs/_generated/changelog.md', here), body)

const screenshots = new URL('samples/screenshots/', root)
if (existsSync(screenshots)) {
  cpSync(path(screenshots), path(new URL('public/screenshots/', here)), { recursive: true })
} else {
  console.warn('sync: samples/screenshots/ not found, the examples page will show no screenshots.')
}

// FAQ: every `###` question under `## Frequently asked questions` with its answer, links and code marks stripped.
const priorArt = readFileSync(new URL('docs/prior-art.mdx', here), 'utf8')
const section = /^## Frequently asked questions\s*$([\s\S]*?)(?=^## |(?![\s\S]))/m.exec(priorArt)?.[1]
if (!section) {
  console.error('sync: docs/prior-art.mdx has no "## Frequently asked questions" section.')
  process.exit(1)
}
const plain = (text) =>
  text
    .replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
    .replace(/`([^`]*)`/g, '$1')
    .replace(/\s+/g, ' ')
    .trim()
const faq = section
  .split(/^### /m)
  .slice(1)
  .map((block) => {
    const [question, ...answer] = block.split('\n')
    return { question: plain(question), answer: plain(answer.join(' ')) }
  })
if (faq.length === 0 || faq.some((item) => !item.question || !item.answer)) {
  console.error('sync: the FAQ section needs at least one question, and every question needs an answer.')
  process.exit(1)
}
const faqPage = {
  '@context': 'https://schema.org',
  '@type': 'FAQPage',
  mainEntity: faq.map((item) => ({
    '@type': 'Question',
    name: item.question,
    acceptedAnswer: { '@type': 'Answer', text: item.answer },
  })),
}
writeFileSync(new URL('docs/_generated/faq.json', here), JSON.stringify(faqPage))
