export enum Action {
  None, Remove, Keep, Star, Filed, Submitted, Unverified
}

export class Photo {
  key: string
  uri: string
  name: string
  month: number
  constructor(uri: string, name: string, added: number, taken: number) {
    this.uri = uri
    this.name = name
    this.key = uri + '#' + added.toString()
    const date = new Date(taken > 0 ? (taken < 100000000000 ? taken * 1000 : taken) : added)
    this.month = date.getFullYear() * 100 + date.getMonth() + 1
  }
}

export class Book {
  uri: string
  name: string
  members: Set<string>
  constructor(uri: string, name: string, members: Set<string>) {
    this.uri = uri
    this.name = name
    this.members = members
  }
}

export class Library {
  photos: Photo[]
  books: Book[]
  index: Map<string, Photo> = new Map()
  organized: Set<string> = new Set()
  constructor(photos: Photo[], books: Book[]) {
    this.photos = photos
    this.books = books
    photos.forEach((p: Photo) => { this.index.set(p.key, p) })
    books.forEach((b: Book) => { b.members.forEach((key: string) => { this.organized.add(key) }) })
  }
}

export class Change {
  photo: Photo
  action: Action
  target: string
  constructor(photo: Photo, action: Action, target: string = '') {
    this.photo = photo
    this.action = action
    this.target = target
  }
}

export function userAlbum(name: string): boolean {
  const key = name.toLowerCase().replace(/[ _-]/g, '')
  return key.length > 0 && !['qq', 'qqimages', 'qq图片', 'qq空间', 'mobileqq', 'com.tencent.mobileqq',
    'wechat', 'weixin', '微信', 'tencent', 'com.tencent.mm', 'qqzone', 'bilibili', 'bilibili下载',
    '哔哩哔哩', 'tv.danmaku.bili', 'com.bilibili.app.in', 'douyin', '抖音', 'xiaohongshu', '小红书',
    'weibo', '微博', '快手', 'kuaishou', 'screenshots', 'screenshot', '屏幕截图', '截屏', '屏幕录制',
    'screenrecordings', 'telegram', 'telegramimages', 'whatsapp', 'whatsappimages', 'instagram',
    'download', 'downloads', 'bluetooth', 'cache', '相机', 'camera'].includes(key)
}

export function checkBatch(rows: Photo[], live: Set<string>, marked: Map<string, Action>, expected: Action): void {
  const seen = new Set<string>()
  if (rows.length < 1 || rows.length > 200) throw new Error('batch')
  for (const p of rows) {
    if (!live.has(p.key) || seen.has(p.uri) || (marked.get(p.key) ?? Action.None) !== expected) {
      throw new Error('changed')
    }
    seen.add(p.uri)
  }
}

// Only an explicit, successful native response can reach this branch. The public
// SDK cannot enumerate Recently Deleted. Preserve a receipt, never assert membership.
export function afterDelete(rows: Photo[], visible: Set<string> | undefined): Change[] {
  return rows.map((p: Photo) => new Change(p, !visible ? Action.Unverified :
    (visible.has(p.key) ? Action.Remove : Action.Submitted)))
}

export function verifiedMembers(rows: Photo[], target: Book, adding: boolean): Change[] {
  return rows.filter((p: Photo) => target.members.has(p.key) === adding)
    .map((p: Photo) => new Change(p, adding ? Action.Filed : Action.None, target.uri))
}

export function groupSteps(group: Photo[], winner: Photo, decision: Action): Change[] {
  if (!group.some((p: Photo) => p.key === winner.key) || group.length > 9 || group.length === 0 ||
    ![Action.Keep, Action.Remove, Action.Star, Action.Filed].includes(decision)) throw new Error('group')
  return group.map((p: Photo) => new Change(p, p.key === winner.key ? decision : Action.Remove))
}

export class Drag {
  direction: Action = Action.None
  fraction: number = 0
  private horizontal: number = -1
  private distance: number = 0
  private strength: number = 1

  move(x: number, y: number, w: number, h: number, percent: number): void {
    this.strength = Math.min(150, Math.max(60, percent)) / 100
    const ax = Math.abs(x)
    const ay = Math.abs(y)
    if (ax > ay * 1.24) this.horizontal = 1
    else if (ay > ax * 1.24) this.horizontal = 0
    else if (this.horizontal < 0) this.horizontal = ax >= ay ? 1 : 0
    this.direction = this.horizontal === 1 ?
      (x < 0 ? Action.Remove : x > 0 ? Action.Keep : Action.None) : (y < 0 ? Action.Star : Action.None)
    this.distance = this.horizontal === 1 ? ax : ay
    const limit = (this.horizontal === 1 ? w * 0.28 : h * 0.23) * this.strength
    this.fraction = this.direction === Action.None || limit <= 0 ? 0 : Math.min(1, this.distance / limit)
  }

  release(vx: number, vy: number): Action {
    const speed = this.direction === Action.Remove ? -vx : this.direction === Action.Keep ? vx : -vy
    const cross = this.horizontal === 1 ? Math.abs(vy) : Math.abs(vx)
    const fling = speed > 1050 * this.strength && speed > cross &&
      this.distance >= 36 * this.strength && this.fraction >= 0.32
    return this.fraction >= 1 || fling ? this.direction : Action.None
  }
}

export function targetAt(books: Book[], x: number, width: number): Book | undefined {
  const side = Math.ceil(books.length / 2)
  const units = 2 * side + 1
  const index = Math.min(units - 1, Math.max(0, Math.floor(x * units / Math.max(1, width))))
  if (index < side) return books[index]
  if (index < units - (books.length - side)) return undefined
  return books[books.length - (units - index)]
}

export class Signature {
  aspect: number
  rgb: number[] = []
  light: number[] = []
  bucket: number
  constructor(rgba: Uint8Array, aspect: number) {
    this.aspect = aspect
    let total = 0
    for (let i = 0; i < 288; i += 4) {
      this.rgb.push(rgba[i], rgba[i + 1], rgba[i + 2])
      const y = Math.floor((rgba[i] * 3 + rgba[i + 1] * 6 + rgba[i + 2]) / 10)
      this.light.push(y)
      total += y
    }
    this.bucket = Math.floor(total / 72 / 24)
  }

  similar(other: Signature): boolean {
    if (Math.abs(this.aspect / other.aspect - 1) > 0.14) return false
    let difference = 0
    let edges = 0
    for (let i = 0; i < 72; i++) {
      for (let j = i * 3; j < i * 3 + 3; j++) difference += Math.abs(this.rgb[j] - other.rgb[j])
      if (difference > 72 * 3 * 22) return false
      if (i % 9 !== 0) {
        const x = this.light[i] - this.light[i - 1]
        const y = other.light[i] - other.light[i - 1]
        if (x * y <= 0 && Math.abs(x - y) > 12 && ++edges > 10) return false
      }
    }
    return true
  }
}

class Cluster {
  photos: Photo[]
  sample: Signature
  constructor(photo: Photo, sample: Signature) {
    this.photos = [photo]
    this.sample = sample
  }
}

export class Groups {
  private bins: Cluster[][] = []
  private ready: Photo[][] = []
  constructor() {
    for (let i = 0; i < 11; i++) this.bins.push([])
  }
  add(p: Photo, image: Signature): void {
    for (let k = Math.max(0, image.bucket - 1); k <= Math.min(10, image.bucket + 1); k++) {
      const bin = this.bins[k]
      for (let i = bin.length - 1; i >= 0; i--) {
        const match = bin[i]
        if (!match.sample.similar(image)) continue
        match.photos.push(p)
        if (match.photos.length === 2) this.ready.push(match.photos)
        if (match.photos.length === 9) bin.splice(i, 1)
        return
      }
    }
    const bin = this.bins[image.bucket]
    if (bin.length >= 64) bin.shift()
    bin.push(new Cluster(p, image))
  }
  drain(): Photo[][] {
    const result = this.ready
    this.ready = []
    this.bins = this.bins.map((b: Cluster[]) => b.filter((c: Cluster) => c.photos.length === 1))
    return result
  }
}
