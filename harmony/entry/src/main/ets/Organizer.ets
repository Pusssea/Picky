import { common } from '@kit.AbilityKit'
import { Gallery } from './data/Gallery'
import { Records, Receipt, Settings } from './data/Records'
import { Action, Book, Change, Groups, Library, Photo, groupSteps } from './domain/Rules'

class History {
  before: Change[]
  after: Change[]
  group: Photo[]
  target?: Book
  constructor(before: Change[], after: Change[], group: Photo[], target?: Book) {
    this.before = before
    this.after = after
    this.group = group
    this.target = target
  }
}

@Observed
export class Organizer {
  library: Library = new Library([], [])
  settings: Settings = new Settings()
  receipts: Receipt[] = []
  available: Photo[] = []
  bin: Photo[] = []
  stars: Photo[] = []
  groups: Photo[][] = []
  active: boolean = false
  scanning: boolean = false
  busy: boolean = false
  allowed: boolean = false
  message: string = ''
  done: number = 0
  previous: History[] = []
  private store?: Records
  private gallery?: Gallery
  private marks: Map<string, Action> = new Map()
  private scanId: number = 0
  private homeOrder: Photo[][] = []
  private homeHistory: History[] = []
  private homeDone: number = 0

  isHome(): boolean {
    return this.active && !this.settings.pk && this.settings.months.length === 0
  }

  async open(ctx: common.UIAbilityContext): Promise<void> {
    this.busy = true
    try {
      this.gallery = new Gallery(ctx)
      this.store = await Records.open(ctx)
      this.settings = await this.store.settings()
      if (this.gallery.readable()) {
        await this.load()
        this.start([], false)
      }
    } catch {
      this.message = '暂时无法读取图库，请检查照片权限后重试'
    } finally {
      this.busy = false
    }
  }

  close(): void {
    this.stop()
    this.gallery?.release().catch(() => {})
  }

  private async load(): Promise<void> {
    if (!this.gallery || !this.store) throw new Error('init')
    const result = await this.gallery.scan()
    this.library = result
    this.receipts = await this.store.read()
    this.allowed = true
    this.project()
  }

  private project(): void {
    const remove: Photo[] = []
    const star: Photo[] = []
    this.marks.clear()
    for (const row of this.receipts) {
      // No automatic retry. Restored visibility requires another explicit review.
      const state = row.state === Action.Unverified ? Action.Remove : row.state
      this.marks.set(row.key, state)
      const p = this.library.index.get(row.key)
      if (!p) continue
      if (state === Action.Remove) remove.push(p)
      else if (row.state === Action.Star) star.push(p)
    }
    this.bin = remove
    this.stars = star
    this.available = this.library.photos.filter((p: Photo) =>
      !this.marks.has(p.key) && !this.library.organized.has(p.key))
  }

  async reload(request: boolean = false): Promise<void> {
    if (this.busy || !this.gallery) return
    this.busy = true
    try {
      if (request) await this.gallery.authorize(false)
      await this.load()
      this.message = ''
      if (!this.active) this.start([], false)
      else if (this.isHome()) this.restoreHome(this.groups)
      else if (this.groups.length > 0) {
        const keys = new Set<string>(this.available.map((p: Photo) => p.key))
        this.groups = this.groups.filter((g: Photo[]) => g.every((p: Photo) => keys.has(p.key)))
      }
    } catch {
      this.allowed = false
      this.stop()
      this.library = new Library([], [])
      this.receipts = []
      this.project()
      this.message = '无法读取图库，请在系统设置中允许访问图片和视频后重试'
    } finally {
      this.busy = false
    }
  }

  save(): void {
    this.settings = JSON.parse(JSON.stringify(this.settings)) as Settings
    this.store?.save(this.settings).catch(() => { this.message = '未能保存设置' })
  }

  books(): Book[] {
    return this.library.books.filter((b: Book) =>
      !this.settings.custom || this.settings.pinned.includes(b.uri)).slice(0, 4)
  }

  private shuffled(photos: Photo[]): Photo[][] {
    for (let i = photos.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1))
      const tmp = photos[i]
      photos[i] = photos[j]
      photos[j] = tmp
    }
    return photos.map((p: Photo) => [p])
  }

  private restoreHome(order: Photo[][]): void {
    const remaining = new Map<string, Photo>()
    this.available.forEach((p: Photo) => { remaining.set(p.key, p) })
    const kept: Photo[][] = []
    for (const row of order) {
      const current = remaining.get(row[0].key)
      if (current) kept.push([current])
      remaining.delete(row[0].key)
    }
    this.groups = kept.concat(this.shuffled(Array.from(remaining.values())))
  }

  start(months: number[], pk: boolean): void {
    if (this.isHome()) {
      this.homeOrder = this.groups
      this.homeHistory = this.previous
      this.homeDone = this.done
    }
    this.stop()
    this.settings.months = months.slice()
    this.settings.pk = pk
    this.active = true
    this.done = 0
    this.message = ''
    this.previous = []
    this.groups = []
    if (pk) {
      this.scanning = true
      this.find(this.scanId, this.available.slice())
    } else {
      if (months.length) {
        this.groups = this.shuffled(this.available.filter((p: Photo) => months.includes(p.month)))
      } else {
        this.restoreHome(this.homeOrder)
        this.previous = this.settings.undo ? this.homeHistory : []
        this.done = this.homeDone
        this.homeOrder = []
        this.homeHistory = []
      }
    }
  }

  clearUndo(): void {
    this.previous = []
    this.homeHistory = []
  }

  stop(): void {
    this.scanId++
    this.scanning = false
    this.active = false
  }

  private async find(id: number, input: Photo[]): Promise<void> {
    const gallery = this.gallery
    if (!gallery) return
    const groups = new Groups()
    for (let i = 0; i < input.length; i++) {
      if (this.scanId !== id) return
      const p = input[i]
      try {
        const image = await gallery.signature(p)
        if (this.scanId !== id) return
        groups.add(p, image)
      } catch {
        // An unreadable thumbnail remains eligible in the normal deck.
      }
      if ((i + 1) % 24 === 0 || i === input.length - 1) {
        if (this.scanId !== id) return
        const matches = groups.drain().filter((g: Photo[]) => g.every((item: Photo) =>
          this.library.index.has(item.key) && !this.marks.has(item.key) && !this.library.organized.has(item.key)))
        if (matches.length) this.groups = this.groups.concat(matches)
      }
    }
    if (id === this.scanId) this.scanning = false
  }

  private async persist(changes: Change[]): Promise<void> {
    if (!this.store) throw new Error('init')
    await this.store.write(changes)
    const touched = new Set<string>(changes.map((c: Change) => c.photo.key))
    const fresh = changes.filter((c: Change) => c.action !== Action.None).map((c: Change) =>
      new Receipt(c.photo.key, c.photo.name, c.action, c.target)).reverse()
    this.receipts = fresh.concat(this.receipts.filter((r: Receipt) => !touched.has(r.key)))
    this.project()
  }

  private remember(changes: Change[], group: Photo[], target?: Book): History {
    const before = changes.map((c: Change) => new Change(c.photo, this.marks.get(c.photo.key) ?? Action.None))
    return new History(before, changes, group, target)
  }

  private async commit(changes: Change[], group: Photo[], target?: Book): Promise<void> {
    const entry = this.remember(changes, group, target)
    await this.persist(changes)
    if (this.settings.undo) this.previous = this.previous.concat([entry])
    if (group.length) {
      this.groups = this.groups.slice(1)
      this.done++
    }
    if (target) await this.load()
  }

  async choose(p: Photo, action: Action, book?: Book): Promise<void> {
    const group = this.groups[0]
    if (!group || !this.active || !this.gallery || this.busy ||
      !group.some((r: Photo) => r.key === p.key) || group.some((r: Photo) => this.marks.has(r.key))) return
    this.busy = true
    this.message = ''
    try {
      const steps = groupSteps(group, p, book ? Action.Filed : action)
      if (book) {
        const result = await this.gallery.file([p], book, this.marks, Action.None)
        if (result.length !== 1) throw new Error('membership')
        steps.forEach((s: Change) => { if (s.photo.key === p.key) s.target = book.uri })
      }
      await this.commit(steps, group, book)
    } catch {
      this.message = book ? '未能核实相册成员，请检查图库与权限后刷新' : '记录未保存，请刷新后重试'
    } finally {
      this.busy = false
    }
  }

  async review(p: Photo, expected: Action, action: Action): Promise<void> {
    if (this.busy || this.marks.get(p.key) !== expected) return
    this.busy = true
    try {
      await this.commit([new Change(p, action)], [])
      this.message = action === Action.Star ? '已加入临时收藏' : '已保留'
    } catch {
      this.message = '操作未完成，请刷新'
    } finally {
      this.busy = false
    }
  }

  async file(rows: Photo[], target: Book): Promise<void> {
    if (this.busy || !this.gallery) return
    this.busy = true
    try {
      const verified = await this.gallery.file(rows, target, this.marks, Action.Star)
      if (verified.length) await this.commit(verified, [], target)
      this.message = '图库「' + target.name + '」已核实 ' + verified.length + ' / ' + rows.length + ' 张'
    } catch {
      this.message = '未能核实存入结果，请检查图库与权限后刷新'
    } finally {
      this.busy = false
    }
  }

  async trash(rows: Photo[]): Promise<void> {
    if (this.busy || !this.gallery) return
    this.busy = true
    this.message = ''
    try {
      const outcomes = await this.gallery.trash(rows, this.marks)
      this.clearUndo()
      // A partial result must not reorder the photos that are still waiting.
      const updates = outcomes.filter((c: Change) => c.action !== Action.Remove)
      if (updates.length) await this.persist(updates)
      const gone = outcomes.filter((c: Change) => c.action === Action.Submitted).length
      const unknown = outcomes.filter((c: Change) => c.action === Action.Unverified).length
      await this.load()
      this.message = unknown ? '系统已返回，无法核验的记录已保留，请检查图库' :
        '主图库已移出 ' + gone + ' 张，仍待删 ' + (rows.length - gone) + ' 张。请在图库的最近删除中核对'
    } catch {
      this.message = '操作取消或未核实，记录已保留。请检查图库及写入权限'
    } finally {
      this.busy = false
    }
  }

  async undo(): Promise<void> {
    const step = this.previous[this.previous.length - 1]
    if (!this.settings.undo || !step || this.busy || !this.gallery) return
    this.busy = true
    try {
      if (step.after.some((c: Change) => !this.library.index.has(c.photo.key) ||
        this.marks.get(c.photo.key) !== c.action)) throw new Error('changed')
      if (step.target) {
        const filed = step.after.filter((c: Change) => c.action === Action.Filed).map((c: Change) => c.photo)
        const verified = await this.gallery.file(filed, step.target, this.marks, Action.Filed, false)
        if (verified.length !== filed.length) throw new Error('partial')
      }
      await this.persist(step.before)
      if (step.group.length) {
        this.groups = [step.group].concat(this.groups)
        this.done = Math.max(0, this.done - 1)
      }
      this.previous = this.previous.slice(0, -1)
      if (step.target) await this.load()
      this.message = '已撤回'
    } catch {
      this.message = '未能核实撤回结果，请刷新图库'
    } finally {
      this.busy = false
    }
  }
}
