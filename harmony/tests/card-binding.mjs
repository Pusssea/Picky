import { readFileSync } from 'node:fs'
import { stripTypeScriptTypes } from 'node:module'
import assert from 'node:assert/strict'

// Replay the SDK-generated ForEach callbacks without remounting the page.
// Run with Node 24 and the debug compiler's pages/Index.ts as argument.
const source = readFileSync(process.argv[2], 'utf8')
const start = source.indexOf('    cards(')
const end = source.indexOf('\n    }', start)
assert.ok(start > 0 && end > start)
const code = stripTypeScriptTypes('class Page { ' + source.slice(start, end) + '\n} }')
const stub = { create() {}, pop() {} }
const page = Function('If', 'ForEach', code + ';return new Page()')({ ...stub }, stub)
const groups = ['game', 'lamp', 'slide'].map(key => [{ key }])
const updates = []
const rendered = []
page.model = { groups, settings: { pk: false } }
page.ifElseBranchUpdateFunction = (_, mount) => mount()
page.observeComponentCreation2 = (render, type) => {
  if (type === stub) updates.push(render)
  render(updates.length, true)
}
page.forEachUpdateFunction = (id, items, build, key) => { rendered[id] = items.map(key) }
page.cards(groups[0])
assert.equal(updates.length, 2)
for (let i = 0; i < groups.length; i++) {
  page.model.groups = groups.slice(i)
  updates.forEach((render, j) => render(j + 1, false))
  console.log('queue head', groups[i][0].key, 'card', rendered[2], 'prefetch', rendered[1])
  assert.deepEqual(rendered[2], [groups[i][0].key])
  assert.deepEqual(rendered[1], groups.slice(i + 1).map(g => g[0].key + 'prefetch'))
}
