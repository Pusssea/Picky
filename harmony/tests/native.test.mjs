// Run the product adapter, database statements and controller with local doubles.
// This process has no device connection, gallery permissions or production files.
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { DatabaseSync } from 'node:sqlite'
import { readFileSync } from 'node:fs'
import { stripTypeScriptTypes } from 'node:module'
import * as rules from '../entry/src/main/ets/domain/Rules.ts'

function load(path, deps) {
  const source = readFileSync(new URL('../entry/src/main/ets/' + path, import.meta.url), 'utf8')
    .replace(/^import [^']*'[^']+'\s*/gm, '').replace(/^@Observed$/gm, '').replaceAll('export class ', 'class ')
  const names = [...source.matchAll(/^class (\w+)/gm)].map(m => m[1])
  const js = stripTypeScriptTypes(source, { mode: 'transform' })
  return Function(...Object.keys(deps), js + '\nreturn {' + names.join(',') + '}')(...Object.values(deps))
}

function memoryStore() {
  const db = new DatabaseSync(':memory:')
  return {
    executeSql: async (sql, args = []) => db.prepare(sql).run(...args),
    beginTransaction: () => db.exec('BEGIN'),
    commit: () => db.exec('COMMIT'),
    rollBack: () => db.exec('ROLLBACK'),
    async querySql(sql) {
      const rows = db.prepare(sql).all().map(r => Object.values(r))
      let i = -1
      return { goToFirstRow: () => ++i < rows.length, goToNextRow: () => ++i < rows.length,
        getString: col => rows[i][col], getLong: col => rows[i][col], close() {} }
    }
  }
}

function cursor(rows) {
  return { getCount: () => rows.length, getAllObjects: async () => rows.slice(), close() {} }
}

async function fixture() {
  const sys = {
    photos: [1, 2, 3].map(n => ({
      uri: 'file://test/' + n, displayName: n + '.jpg', added: 1700000000000 + n,
      get(col) { return col === 'added' ? this.added : 0 }
    })),
    members: [], deleted: [], writes: 0,
    allow: true, accept: true, partial: false, invisible: false, noChange: false,
    async getAssets() {
      if (this.invisible) throw Error('visibility')
      return cursor(this.photos)
    },
    async getAlbums() {
      return cursor([{ albumUri: 'book/1', albumName: '旅行', getAssets: async () => cursor(this.members) },
        { albumUri: 'book/2', albumName: 'QQ' }])
    },
    async applyChanges(request) {
      this.writes++
      if (!this.noChange) request.apply()
    }
  }
  const media = {
    getPhotoAccessHelper: () => sys, AlbumType: {}, AlbumSubtype: {},
    PhotoKeys: { DATE_ADDED_MS: 'added' }, PhotoType: {}, PositionType: {},
    MediaAssetChangeRequest: {
      async deleteAssets(ctx, rows) {
        if (!sys.accept) throw Error('cancel')
        sys.deleted.push(rows.map(p => p.uri))
        const removed = sys.partial ? rows.slice(0, 1) : rows
        sys.photos = sys.photos.filter(p => !removed.includes(p))
        if (sys.interrupt) sys.invisible = true
      }
    },
    MediaAlbumChangeRequest: class {
      constructor(book) { assert.equal(book.albumUri, 'book/1') }
      addAssets(rows) { this.apply = () => sys.members.push(...rows) }
      removeAssets(rows) { this.apply = () => { sys.members = sys.members.filter(p => !rows.includes(p)) } }
    }
  }
  const abilityAccessCtrl = {
    GrantStatus: { PERMISSION_GRANTED: 0 },
    createAtManager: () => ({
      checkAccessTokenSync: (_, p) => p.includes('WRITE') && !sys.allow ? -1 : 0,
      requestPermissionsFromUser: async () => ({ authResults: [-1] })
    })
  }
  const dataSharePredicates = { DataSharePredicates: class { equalTo() {} in() {} orderByDesc() {} } }
  const db = memoryStore()
  const relationalStore = { getRdbStore: async () => db, SecurityLevel: { S3: 3 } }
  const gallery = load('data/Gallery.ets', { ...rules, media, abilityAccessCtrl, dataSharePredicates })
  const records = load('data/Records.ets', { ...rules, relationalStore })
  const { Organizer } = load('Organizer.ets', { ...rules, ...gallery, ...records })
  const ctx = { applicationInfo: { accessTokenId: 42 } }
  const model = new Organizer()
  await model.open(ctx)
  assert.equal(model.allowed, true)
  const [a, b, c] = model.available
  assert.equal(model.library.books.length, 1)
  model.groups = [[a], [b], [c]]
  model.active = true
  model.settings.undo = true
  return { model, ctx, Organizer, sys, a, b, c, book: model.library.books[0] }
}

const A = rules.Action
test('swipe stays hidden through slow writes, duplicate release, resume and failure', async () => {
  const source = readFileSync(new URL('../entry/src/main/ets/pages/Index.ets', import.meta.url), 'utf8')
  const methods = source.slice(source.indexOf('  private async finishSwipe'), source.indexOf('  private color('))
  const js = stripTypeScriptTypes('class Screen { ' + methods + ' }', { mode: 'transform' })
  for (const action of [A.Remove, A.Keep]) {
    for (const fail of [false, true]) {
      const { model, a, b } = await fixture()
      const write = model.store.write.bind(model.store)
      const gate = Promise.withResolvers()
      model.store.write = async changes => {
        await gate.promise
        if (fail) throw new Error('write failed')
        return write(changes)
      }
      const timers = []
      const ui = Function('Action', 'Curve', 'setTimeout', js + ';return new Screen()')(
        A, {}, fn => timers.push(fn))
      ui.model = model
      ui.getUIContext = () => ({ animateTo: (_, fn) => fn() })
      ui.resume = () => assert.equal(model.busy, false)
      ui.decide(a, action)
      ui.refreshAfterSwipe = true
      timers.shift()()
      ui.decide(a, action)
      assert.equal(timers.length, 0)
      assert.equal(ui.flying, action)
      assert.equal(ui.fading, true)
      gate.resolve()
      await new Promise(resolve => setImmediate(resolve))
      assert.equal(ui.fading, false)
      assert.equal(ui.flying, A.None)
      assert.equal(model.groups[0][0].key, fail ? a.key : b.key)
      assert.equal(model.done, fail ? 0 : 1)
      assert.equal(Boolean(model.message), fail)
    }
  }
})

test('cancel and permission denial leave every reviewed item intact', async () => {
  const { model, a, sys } = await fixture()
  await model.choose(a, A.Remove)
  assert.equal(sys.deleted.length, 0)
  sys.allow = false
  await model.trash([a])
  sys.allow = true
  sys.accept = false
  await model.trash([a])
  assert.equal(sys.deleted.length, 0)
  assert.deepEqual(model.bin.map(p => p.key), [a.key])
})

test('wrong URI generation cannot be modified or submitted to trash', async () => {
  const { model, a, b, sys, book } = await fixture()
  sys.photos[0].added++
  await model.choose(a, A.Filed, book)
  assert.equal(sys.writes, 0)
  await model.choose(a, A.Remove)
  await model.trash([a])
  await model.trash([b])
  assert.equal(sys.deleted.length, 0)
  assert.equal(model.bin.length, 1)
})

test('only the confirmed snapshot goes to the native API, no peers added on retry', async () => {
  const { model, a, b, c, sys, ctx, Organizer } = await fixture()
  for (const p of [a, b, c]) await model.choose(p, A.Remove)
  sys.partial = true
  await Promise.all([model.trash([a, b]), model.trash([a, b])])
  assert.deepEqual(sys.deleted, [[a.uri, b.uri]])
  assert.deepEqual(model.bin.map(p => p.key), [c.key, b.key])
  const next = new Organizer()
  await next.open(ctx)
  assert.deepEqual(next.bin.map(p => p.key), [c.key, b.key])
  assert.equal(next.receipts.find(r => r.key === a.key).state, A.Submitted)
})

test('a successful API return without membership cannot consume a star or PK group', async () => {
  const { model, a, b, c, book, sys } = await fixture()
  sys.noChange = true
  model.groups = [[a,b],[c]]
  await model.choose(b, A.Filed, book)
  assert.equal(model.groups[0].length, 2)
  assert.equal(model.bin.length, 0)
  await model.choose(b, A.Star)
  await model.file([b], book)
  assert.equal(model.stars[0].key, b.key)
  assert.deepEqual(sys.deleted, [])
})

test('actual membership, review and undo update the same original and local marks', async () => {
  const { model, a, book, sys } = await fixture()
  await model.choose(a, A.Star)
  await model.file([a], book)
  assert.equal(sys.members[0], sys.photos[0])
  assert.equal(model.library.books[0].members.has(a.key), true)
  assert.equal(model.stars.length, 0)
  await model.undo()
  assert.equal(sys.members.length, 0)
  assert.equal(model.stars[0].key, a.key)
  assert.equal(sys.photos.length, 3)
})

test('loss of visibility after system response does not assert a confirmed deletion', async () => {
  const { model, a, sys, Organizer, ctx } = await fixture()
  await model.choose(a, A.Remove)
  const item = sys.photos[0]
  sys.interrupt = true
  await model.trash([a])
  sys.invisible = false
  const next = new Organizer()
  await next.open(ctx)
  assert.equal(next.receipts.find(r => r.key === a.key).state, A.Unverified)
  sys.photos.push(item)
  await next.reload()
  assert.deepEqual(next.bin.map(p => p.key), [a.key])
  assert.equal(sys.deleted.length, 1)
})

test('PK album winner and its exact peer set survive restart without auto-deleting', async () => {
  const { model, a, b, c, book, sys, Organizer, ctx } = await fixture()
  model.groups = [[a,b,c]]
  await model.choose(b, A.Filed, book)
  assert.deepEqual(sys.members.map(p=>p.uri), [b.uri])
  assert.equal(model.bin.length, 2)
  assert.equal(sys.deleted.length, 0)
  const next = new Organizer()
  await next.open(ctx)
  assert.equal(next.available.length, 0)
  assert.equal(next.bin.length, 2)
})

test('cold launch always opens all remaining photos across modes and excludes filed photos', async () => {
  const { model, ctx, Organizer, sys, a, b, c } = await fixture()
  model.start([a.month], false)
  const sorted = model.groups[0][0]
  await model.choose(sorted, A.Keep)
  const filed = model.groups[0][0]
  sys.members = sys.photos.filter(p => p.uri === filed.uri)
  const next = new Organizer()
  await next.open(ctx)
  assert.equal(next.isHome(), true)
  const pending = [a,b,c].filter(p => p.key !== sorted.key && p.key !== filed.key)
  assert.deepEqual(next.groups.map(g => g[0].key), pending.map(p => p.key))
  sys.members = []
  await next.reload()
  assert.deepEqual(next.groups.map(g => g[0].key), [pending[0].key, filed.key])
})

test('home order and undo survive visiting a month, with no repeated decisions', async () => {
  const { model, a, b, c } = await fixture()
  await model.choose(a, A.Star)
  model.start([b.month], false)
  const other = model.groups[0][0]
  await model.choose(other, A.Remove)
  model.start([], false)
  assert.equal(model.done, 1)
  assert.deepEqual(model.groups.flat().map(p => p.key), [b,c].filter(p => p.key !== other.key).map(p => p.key))
  await model.undo()
  assert.equal(model.groups[0][0].key, a.key)
  assert.equal(model.stars.length, 0)
  assert.equal(model.bin[0].key, other.key)
})
