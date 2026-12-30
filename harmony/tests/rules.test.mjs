import test from 'node:test'
import assert from 'node:assert/strict'
import { Action as A, Book, Library, Drag, Photo, Signature, Groups, verifiedMembers, groupSteps,
  userAlbum, afterDelete, checkBatch, targetAt } from '../entry/src/main/ets/domain/Rules.ts'

const photos = Array.from({ length: 201 }, (_, n) => new Photo('photo/' + n, 'img.jpg', 1000 + n, 0))
const [a, b, c] = photos
const live = new Set(photos.map(p => p.key))
const queue = new Map(photos.map(p => [p.key, A.Remove]))

test('exact queue snapshot, same URI replacement and limits', () => {
  checkBatch(photos.slice(0, 200), live, queue, A.Remove)
  for (const rows of [[], photos, [a, a], [new Photo(a.uri, a.name, 8000, 0)]]) {
    assert.throws(() => checkBatch(rows, live, queue, A.Remove))
  }
  assert.throws(() => checkBatch([a], live, queue, A.Star))
  assert.throws(() => checkBatch([a], new Set(), queue, A.Remove))
})
test('partial result, missing visibility and idempotent retry', () => {
  const outcomes = afterDelete([a, b], new Set([b.key]))
  assert.deepEqual(outcomes.map(c => c.action), [A.Submitted, A.Remove])
  assert.equal(afterDelete([a], undefined)[0].action, A.Unverified)
  assert.throws(() => checkBatch([a], live, new Map([[a.key, A.Submitted]]), A.Remove))
})
test('verify actual membership, never accept unrelated photos', () => {
  const book = new Book('1', '春天', new Set([a.key, c.key]))
  assert.deepEqual(verifiedMembers([a, b], book, true).map(c => c.photo), [a])
  assert.deepEqual(verifiedMembers([a, b], book, false).map(c => c.photo), [b])
  assert.deepEqual([...new Library([a,b], [book]).organized], [a.key,c.key])
})
test('direction lock, thresholds, fling, reverse and rebound', () => {
  const d = new Drag()
  for (const [x, y, expected] of [[-101,0,A.Remove],[103,0,A.Keep],[2,-140,A.Star],
    [0,280,A.None],[-110,0,A.Remove],[10,0,A.None]]) {
    d.move(x,y,360,600,100)
    assert.equal(d.release(0,0), expected)
  }
  d.move(40,0,360,600,100)
  assert.equal(d.release(1100,10), A.Keep)
  d.move(102,0,360,600,150)
  assert.equal(d.release(0,0), A.None)
})
test('central star remains accessible, skip app folders', () => {
  for(let n=0;n<=4;n++) assert.equal(targetAt(photos.slice(0,n), 180, 360), undefined)
  assert.equal(targetAt([a,b], 359, 360), b)
  assert.equal(targetAt([a,b,c], 0, 360), a)
  for(const name of ['QQ', 'bilibili', '微信','Screenshots']) assert.equal(userAlbum(name), false)
  assert.equal(userAlbum('QQ旅行'), true)
})
test('PK peers move to review only and winner survives', () => {
  for(const decision of [A.Filed, A.Keep, A.Remove, A.Star])
    assert.deepEqual(groupSteps([a,b,c], b, decision).map(c=>c.action), [A.Remove, decision, A.Remove])
  assert.throws(() => groupSteps([a,b], c, A.Keep))
})
test('streamed groups freeze once published, no false second winner', () => {
  const groups = new Groups()
  const sig = new Signature(new Uint8Array(288), 1)
  photos.slice(0,11).forEach(p=>groups.add(p,sig))
  assert.deepEqual(groups.drain().map(g=>g.length), [9,2])
  groups.add(a,sig)
  groups.add(b,new Signature(new Uint8Array(288).fill(255),1))
  assert.equal(groups.drain().length,0)
})
