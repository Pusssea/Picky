import { abilityAccessCtrl, common, Permissions } from '@kit.AbilityKit'
import { dataSharePredicates } from '@kit.ArkData'
import { photoAccessHelper as media } from '@kit.MediaLibraryKit'
import { Action, Book, Change, Library, Photo, Signature, afterDelete, checkBatch, userAlbum,
  verifiedMembers } from '../domain/Rules'

const READ: Permissions = 'ohos.permission.READ_IMAGEVIDEO'
const WRITE: Permissions = 'ohos.permission.WRITE_IMAGEVIDEO'

function convert(asset: media.PhotoAsset): Photo {
  const added = Number(asset.get(media.PhotoKeys.DATE_ADDED_MS))
  if (!asset.uri || !Number.isFinite(added) || added <= 0) throw new Error('identity')
  return new Photo(asset.uri, asset.displayName, added, Number(asset.get(media.PhotoKeys.DATE_TAKEN)))
}

function options(): media.FetchOptions {
  const predicates = new dataSharePredicates.DataSharePredicates()
  predicates.equalTo(media.PhotoKeys.PHOTO_TYPE, media.PhotoType.IMAGE)
  predicates.in(media.PhotoKeys.POSITION, [media.PositionType.LOCAL, media.PositionType.LOCAL_AND_CLOUD])
  predicates.orderByDesc(media.PhotoKeys.DATE_ADDED)
  return { fetchColumns: [media.PhotoKeys.DATE_ADDED_MS, media.PhotoKeys.DATE_TAKEN,
    media.PhotoKeys.WIDTH, media.PhotoKeys.HEIGHT], predicates: predicates }
}

export class Gallery {
  private ctx: common.UIAbilityContext
  private helper: media.PhotoAccessHelper
  private assets: Map<string, media.PhotoAsset> = new Map()
  private manager = abilityAccessCtrl.createAtManager()

  constructor(ctx: common.UIAbilityContext) {
    this.ctx = ctx
    this.helper = media.getPhotoAccessHelper(ctx)
  }

  readable(): boolean {
    const token = this.ctx.applicationInfo?.accessTokenId
    if (token === undefined) return false
    return this.manager.checkAccessTokenSync(token, READ) ===
      abilityAccessCtrl.GrantStatus.PERMISSION_GRANTED
  }

  async authorize(write: boolean): Promise<void> {
    const permission = write ? WRITE : READ
    if (this.manager.checkAccessTokenSync(this.ctx.applicationInfo.accessTokenId, permission) !== 0) {
      const grant = await this.manager.requestPermissionsFromUser(this.ctx, [permission])
      if (grant.authResults.length !== 1 || grant.authResults[0] !== 0) throw new Error('denied')
    }
    if (!this.readable()) throw new Error('denied')
  }

  private async images(album?: media.Album): Promise<Map<string, media.PhotoAsset>> {
    const result = album ? await album.getAssets(options()) : await this.helper.getAssets(options())
    const map = new Map<string, media.PhotoAsset>()
    try {
      const count = result.getCount()
      if (count === 0) return map
      const rows = await result.getAllObjects()
      if (rows.length !== count) throw new Error('incomplete')
      for (const asset of rows) map.set(convert(asset).key, asset)
      return map
    } finally {
      result.close()
    }
  }

  private async albums(): Promise<media.Album[]> {
    const result = await this.helper.getAlbums(media.AlbumType.USER, media.AlbumSubtype.USER_GENERIC)
    try {
      if (result.getCount() === 0) return []
      const all = await result.getAllObjects()
      return all.filter((a: media.Album) => userAlbum(a.albumName))
    } finally {
      result.close()
    }
  }

  private async book(album: media.Album): Promise<Book> {
    const assets = await this.images(album)
    return new Book(album.albumUri, album.albumName, new Set<string>(assets.keys()))
  }

  async scan(): Promise<Library> {
    const map = await this.images()
    const photos: Photo[] = []
    map.forEach((a: media.PhotoAsset) => { photos.push(convert(a)) })
    const books: Book[] = []
    for (const album of await this.albums()) books.push(await this.book(album))
    if (!this.readable()) throw new Error('denied')
    this.assets = map
    return new Library(photos, books)
  }

  async signature(p: Photo): Promise<Signature> {
    const asset = this.assets.get(p.key)
    if (!asset) throw new Error('missing')
    const pixel = await asset.getThumbnail({ width: 96, height: 96 })
    try {
      const info = await pixel.getImageInfo()
      await pixel.scale(9 / info.size.width, 8 / info.size.height)
      const buffer = new ArrayBuffer(288)
      await pixel.readPixelsToBuffer(buffer)
      return new Signature(new Uint8Array(buffer), Number(asset.get(media.PhotoKeys.WIDTH)) /
        Math.max(1, Number(asset.get(media.PhotoKeys.HEIGHT))))
    } finally {
      await pixel.release()
    }
  }

  private async target(book: Book): Promise<media.Album> {
    const albums = await this.albums()
    const found = albums.find((a: media.Album) => a.albumUri === book.uri && a.albumName === book.name)
    if (!found) throw new Error('changed')
    return found
  }

  async file(rows: Photo[], book: Book, marks: Map<string, Action>, expected: Action,
    adding: boolean = true): Promise<Change[]> {
    await this.authorize(true)
    const album = await this.target(book)
    const before = await this.book(album)
    const live = await this.images()
    checkBatch(rows, new Set<string>(live.keys()), marks, expected)
    if (rows.some((p: Photo) => before.members.has(p.key) === adding)) throw new Error('changed')
    const assets: media.PhotoAsset[] = []
    for (const row of rows) {
      const asset = live.get(row.key)
      if (!asset) throw new Error('changed')
      assets.push(asset)
    }
    const request = new media.MediaAlbumChangeRequest(album)
    if (adding) request.addAssets(assets)
    else request.removeAssets(assets)
    await this.helper.applyChanges(request)
    const after = await this.book(await this.target(book))
    if (!this.readable()) throw new Error('denied')
    return verifiedMembers(rows, after, adding)
  }

  // Called only with the immutable snapshot from the review confirmation.
  async trash(rows: Photo[], marks: Map<string, Action>): Promise<Change[]> {
    await this.authorize(true)
    const live = await this.images()
    checkBatch(rows, new Set<string>(live.keys()), marks, Action.Remove)
    const assets: media.PhotoAsset[] = []
    for (const row of rows) {
      const asset = live.get(row.key)
      if (!asset) throw new Error('changed')
      assets.push(asset)
    }
    await media.MediaAssetChangeRequest.deleteAssets(this.ctx, assets)
    try {
      const visible = await this.images()
      return afterDelete(rows, this.readable() ? new Set<string>(visible.keys()) : undefined)
    } catch {
      return afterDelete(rows, undefined)
    }
  }

  async release(): Promise<void> {
    this.assets.clear()
    await this.helper.release()
  }
}
