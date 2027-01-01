import { readFileSync } from 'node:fs'
import { stripTypeScriptTypes } from 'node:module'
import assert from 'node:assert/strict'

// Replay the SDK-generated ForEach callbacks without remounting the page.
// Run with Node 24 and the debug compiler's pages/Index.ts as argument.
const source = readFileSync(process.argv[2], 'utf8')
const start = source.indexOf('    private lift(')
const end = source.indexOf('\n    }', source.indexOf('    cards('))
assert.ok(start > 0 && end > start)
const code = stripTypeScriptTypes('class Page { ' + source.slice(start, end) + '\n} }')
const stub = { create() {}, pop() {} }
const page = Function('If', 'ForEach', 'Action', code + ';return new Page()')({ ...stub }, stub, { None: 0 })
const groups = ['game', 'lamp', 'slide', 'tree'].map(key => [{ key }])
const updates = []
const rendered = []
page.model = { groups, settings: { pk: false } }
page.ifElseBranchUpdateFunction = (_, mount) => mount()
page.observeComponentCreation2 = (render, type) => {
  if (type === stub) updates.push(render)
  render(updates.length, true)
}
page.forEachUpdateFunction = (id, items, build, key) => { rendered[id] = items.map(key) }
page.cards()
assert.equal(updates.length, 1, 'the front and prefetched cards must share one ForEach')
page.motion = { progress: 0 }
page.flying = 0
for (let i = 0; i < groups.length; i++) {
  const previous = rendered[1]
  page.model.groups = groups.slice(i)
  updates.forEach((render, j) => render(j + 1, false))
  const cards = groups.slice(i, i + 3).map(g => g[0])
  console.log('queue head', cards[0].key, 'mounted keys', rendered[1])
  assert.deepEqual(rendered[1], cards.map(p => p.key))
  if (i) assert.equal(previous[1], rendered[1][0])
  page.settledCards = [cards[0].key]
  assert.equal(page.deckReady(), cards.length === 1)
  assert.equal(page.cardOpacity(cards[0]), 1)
  if (cards.length > 1) {
    page.settledCards.push(cards[1].key)
    assert.equal(page.deckReady(), true)
    page.picked = cards[0].key
    page.flying = 1
    assert.deepEqual(cards.map(p => page.cardOpacity(p)), cards.map((_, j) => Number(j === 1)))
    page.model.groups = groups.slice(i + 1)
    assert.equal(page.cardOpacity(cards[1]), 1, 'promoted card must be visible even before animation cleanup')
    assert.equal(page.departure(cards[1]), 0)
    page.flying = 0
  }
}
