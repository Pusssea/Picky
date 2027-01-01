import { common, ConfigurationConstant } from '@kit.AbilityKit'
import { Organizer } from '../Organizer'
import { Action, Photo, Book, targetAt } from '../domain/Rules'
import { SettingsPage } from '../ui/SettingsPage'
import { Home } from '../ui/Home'
import { Palette, palette } from '../ui/Palette'
import { Tool, Primary } from '../ui/Controls'
import { Motion, PhotoTile } from '../ui/PhotoTile'
import { EdgeDust } from '../ui/EdgeDust'

enum View { Main, Bin, Stars, Album }

@Entry
@Component
struct Index {
  @State private model: Organizer = new Organizer()
  @State private theme: Palette = new Palette(false)
  @State private view: View = View.Main
  @State private settings: boolean = false
  @State private section: string = ''
  @State private months: boolean = false
  @State private selected: Photo | undefined = undefined
  @State private album: Book | undefined = undefined
  @State private chosen: Photo[] = []
  @State private multi: boolean = false
  @State private filing: Photo[] = []
  @State private winner: Photo | undefined = undefined
  @State private peek: string = ''
  @State private zoom: number = 0
  @State private area: number = 360
  @State private motion: Motion = new Motion(0, 0, 0, Action.None, 0)
  @State private target: Book | undefined = undefined
  @State private confirm: Photo[] = []
  @State private fading: boolean = false
  @State private picked: string = ''
  @State private flying: Action = Action.None
  @State private settledCards: string[] = []
  @State private groupHeight: number = 500
  @StorageProp('pickyForeground') @Watch('resume') private foreground: number = 0
  private ready: boolean = false
  private refreshAfterSwipe: boolean = false
  private timer: number = -1

  aboutToAppear(): void {
    this.model.open(this.getUIContext().getHostContext() as common.UIAbilityContext).then(() => {
      this.setTone(this.model.settings.tone)
      this.ready = true
    })
  }

  aboutToDisappear(): void {
    this.ready = false
    clearTimeout(this.timer)
    this.model.close()
  }

  private resume(): void {
    if (this.fading && this.flying !== Action.None) {
      this.refreshAfterSwipe = true
      return
    }
    if (this.ready && !this.model.busy) {
      this.setTone(this.model.settings.tone)
      this.clearSelection()
      this.winner = undefined
      this.view = View.Main
      this.model.reload()
    }
  }

  private setTone(mode: number): void {
    this.theme = new Palette(mode === 2 || (mode === 0 &&
      (this.getUIContext().getHostContext() as common.UIAbilityContext).config?.colorMode === ConfigurationConstant.ColorMode.COLOR_MODE_DARK))
  }

  private clearSelection(): void {
    this.multi = false
    this.chosen = []
    this.selected = undefined
    this.filing = []
    this.confirm = []
    this.peek = ''
    this.motion = new Motion(0, 0, 0, Action.None, 0)
    this.target = undefined
  }

  private closeSettings(): void {
    if (this.section === '核对图库') this.section = '图库联动'
    else if (this.section === '无感调节') this.section = '手势与预览'
    else if (this.section) this.section = ''
    else this.settings = false
  }

  private back(): boolean {
    if (this.model.busy || this.fading) return true
    this.model.message = ''
    if (this.confirm.length) this.confirm = []
    else if (this.winner || this.filing.length) {
      this.winner = undefined
      this.filing = []
    } else if (this.settings) this.closeSettings()
    else if (this.selected || this.multi) this.clearSelection()
    else if (this.view !== View.Main) this.view = View.Main
    else if (this.months) {
      this.months = false
      if (!this.model.isHome() && this.model.allowed) this.model.start([], false)
    } else if (this.model.active && !this.model.isHome()) {
      if (this.model.settings.pk) this.model.start([], false)
      else this.months = true
    } else return false
    return true
  }

  onBackPress(): boolean { return this.back() }

  private review(bin: boolean): void {
    this.clearSelection()
    this.view = bin ? View.Bin : View.Stars
    this.model.message = ''
  }

  private queue(): Photo[] {
    if (this.view === View.Bin) return this.model.bin
    if (this.view === View.Stars) return this.model.stars
    const current = this.model.library.books.find((b: Book) => b.uri === this.album?.uri)
    return this.model.library.photos.filter((p: Photo) => current?.members.has(p.key) === true)
  }

  private change(p: Photo, action: Action): void {
    this.clearSelection()
    this.model.review(p, this.view === View.Bin ? Action.Remove : Action.Star, action)
  }

  private submit(p: Photo, action: Action, book?: Book): void {
    this.winner = undefined
    this.model.choose(p, action, book)
  }

  private async finishSwipe(p: Photo, action: Action, book?: Book): Promise<void> {
    try {
      // Keep the outgoing card hidden until choose advances the queue or reports failure.
      await this.model.choose(p, action, book)
    } finally {
      this.flying = Action.None
      this.picked = ''
      this.fading = false
      if (this.refreshAfterSwipe) {
        this.refreshAfterSwipe = false
        if (!this.model.message) this.resume()
      }
    }
  }

  private decide(p: Photo, action: Action, book?: Book): void {
    if (this.fading || this.model.busy || this.winner) return
    if (!this.model.settings.pk) {
      this.picked = p.key
      this.fading = true
      this.getUIContext().animateTo({ duration: 210, curve: Curve.EaseOut }, () => {
        this.flying = action
      })
      this.timer = setTimeout(() => {
        this.finishSwipe(p, action, book)
      }, 210)
      return
    }
    this.picked = action === Action.Remove ? '' : p.key
    this.fading = true
    this.timer = setTimeout(() => {
      this.fading = false
      this.picked = ''
      if (action !== Action.None) this.submit(p, action, book)
      else if (this.model.settings.pkTap === 0) this.winner = p
      else this.submit(p, this.model.settings.pkTap === 1 ? Action.Keep : Action.Star)
    }, 470)
  }

  private color(b: Book): string {
    const s = this.model.settings
    const index = this.model.library.books.findIndex((book: Book) => book.uri === b.uri)
    return s.colors[s.tinted.indexOf(b.uri)] ?? palette[Math.max(0, index) % palette.length]
  }

  private tap(p: Photo): void {
    if (this.view === View.Main) {
      if (this.model.settings.pk) this.decide(p, Action.None)
    } else if (this.multi) {
      if (this.chosen.some((item: Photo) => item.key === p.key)) {
        this.chosen = this.chosen.filter((item: Photo) => item.key !== p.key)
      } else if (this.chosen.length < 200) this.chosen = this.chosen.concat([p])
    } else this.selected = this.selected ? undefined : p
  }

  @Builder
  tile(p: Photo, crop: boolean, swipe: boolean, deck: boolean = false) {
    PhotoTile({ uri: p.uri, crop: crop, canSwipe: swipe, zoom: this.model.settings.zoom,
      strength: this.model.settings.strength, restore: this.view === View.Bin,
      tappable: this.view !== View.Main || this.model.settings.pk, tap: () => this.tap(p),
      settled: () => {
        if (deck && !this.settledCards.includes(p.key)) this.settledCards = this.settledCards.concat([p.key])
      },
      preview: (scale: number) => {
        this.peek = scale > 0 ? p.uri : ''
        this.zoom = scale
      },
      update: (m: Motion) => {
        this.motion = m
        this.target = m.side === Action.Star && m.progress >= 1 && this.view === View.Main ?
          targetAt(this.model.books(), m.position, this.area) : undefined
      },
      release: (a: Action, x: number, full: boolean) => {
        if (this.view === View.Bin) this.change(p, a)
        else this.decide(p, a, a === Action.Star && full ? targetAt(this.model.books(), x, this.area) : undefined)
      }
    })
  }

  @Builder
  queueButton(bin: boolean) {
    Column() {
      Row() {
        Tool({ icon: bin ? 'bin' : 'star', label: bin ? '待删除' : '临时收藏', color: this.theme.ink,
        act: () => this.review(bin) })
        Text((bin ? this.model.bin.length : this.model.stars.length).toString()).fontColor(this.theme.ink)
      }
      Divider().width(28).strokeWidth(2)
        .color(this.view === (bin ? View.Bin : View.Stars) ? this.theme.accent : this.theme.paper)
    }.layoutWeight(1).justifyContent(FlexAlign.Center).height(54)
    .clickEffect({ level: ClickEffectLevel.LIGHT }).onClick(() => this.review(bin))
  }

  @Builder
  targets() {
    Column() {
      Row({ space: 6 }) {
        ForEach(this.model.books().slice(0, Math.ceil(this.model.books().length / 2)), (b: Book) => {
          this.bookTarget(b)
        }, (b: Book) => b.uri)
        Text('★  临时收藏').fontSize(13).height(62).textAlign(TextAlign.Center)
          .layoutWeight(this.model.books().length % 2 === 1 ? 2 : 1).fontColor(this.theme.yellow)
          .backgroundColor('#22F2B942').borderRadius(6).maxLines(2)
          .border({ width: this.motion.progress >= 1 && !this.target ? 2 : 0, color: this.theme.yellow })
        ForEach(this.model.books().slice(Math.ceil(this.model.books().length / 2)), (b: Book) => {
          this.bookTarget(b)
        }, (b: Book) => b.uri)
      }.width('100%')
      if (this.target) {
        Text('加入图库相册 · ' + this.target.name).fontColor(this.theme.ink).fontSize(14).margin(8)
      }
    }.width('100%').backgroundColor(this.theme.paper).hitTestBehavior(HitTestMode.None)
  }

  @Builder
  bookTarget(book: Book) {
    Text(book.name).fontSize(14).layoutWeight(1).height(62).fontColor(this.theme.ink).maxLines(2)
      .textOverflow({ overflow: TextOverflow.Ellipsis }).textAlign(TextAlign.Center)
      .backgroundColor('#30' + this.color(book).slice(1)).borderRadius(6)
      .border({ width: this.target?.uri === book.uri ? 2 : 0, color: this.color(book) })
      .translate({ y: this.target?.uri === book.uri ? -4 : 0 }).animation({ duration: 140 })
  }

  private lift(): number {
    return this.flying === Action.None ? 0.94 + this.motion.progress * 0.06 : 1
  }

  private front(p: Photo): boolean { return this.model.groups[0]?.[0]?.key === p.key }

  private deckReady(): boolean {
    return this.model.settings.pk || this.model.groups.slice(0, 2).every((g: Photo[]) =>
      this.settledCards.includes(g[0].key))
  }

  private departure(p: Photo): Action {
    return this.picked === p.key ? this.flying : Action.None
  }

  private cardOpacity(p: Photo): number {
    if (this.front(p)) return this.departure(p) === Action.None ? 1 : 0
    if (this.model.groups[1]?.[0]?.key !== p.key) return 0
    return this.picked === this.model.groups[0][0].key && this.flying !== Action.None ? 1 :
      Math.min(1, this.motion.progress * 1.4)
  }

  private cols(): number { return (this.model.groups[0]?.length ?? 0) > 4 ? 3 : 2 }
  private rows(): number { return Math.ceil((this.model.groups[0]?.length ?? 1) / this.cols()) }

  @Builder
  cards() {
    if (this.model.settings.pk) {
      Grid() {
        ForEach(this.model.groups[0] ?? [], (p: Photo, i: number) => {
          GridItem() {
            Stack() {
              this.tile(p, false, true)
              if (this.fading && this.picked !== p.key && this.model.settings.particles > 0) {
                Burst({ amount: this.model.settings.particles, color: this.theme.accent })
              }
            }.height('100%').width('100%').backgroundColor(this.theme.line).borderRadius(6)
            .opacity(this.fading && this.picked !== p.key ? 0.1 : 1).animation({ duration: 440 })
          }.zIndex(this.picked === p.key ? 2 : 1)
          .scale({ x: this.fading && this.picked === p.key ? 1.65 : 1, y: this.fading && this.picked === p.key ? 1.65 : 1 })
          .translate({ x: this.fading && this.picked === p.key ?
            ((this.cols() - 1) / 2 - (i % this.cols())) * (this.area - 24) / this.cols() : 0,
            y: this.fading && this.picked === p.key ?
            ((this.rows() - 1) / 2 - Math.floor(i / this.cols())) *
              this.groupHeight / this.rows() : 0 })
          .animation({ duration: 420, curve: Curve.EaseOut })
        }, (p: Photo) => p.key)
      }.columnsTemplate(this.cols() === 3 ? '1fr 1fr 1fr' : '1fr 1fr')
      .rowsTemplate('1fr '.repeat(this.rows()).trim()).columnsGap(6).rowsGap(6)
      .width('100%').height('100%').padding(12)
      .onAreaChange((_a: Area, b: Area) => { this.groupHeight = Number(b.height) })
    } else {
      // Keep the same decoded Image when a prefetched card becomes the front card.
      ForEach(this.model.groups.slice(0, 3).map((g: Photo[]) => g[0]), (p: Photo) => {
        Stack() {
          this.tile(p, false, true, true)
        }.width('100%').height('100%')
        .zIndex(this.front(p) ? 2 : 1)
        .hitTestBehavior(this.front(p) && this.deckReady() ? HitTestMode.Default : HitTestMode.None)
        .translate({ x: this.departure(p) === Action.Remove ? '-130%' : this.departure(p) === Action.Keep ? '130%' : '0%',
          y: this.departure(p) === Action.Star ? '-130%' : '0%' })
        .scale({ x: this.front(p) ? 1 : this.lift(), y: this.front(p) ? 1 : this.lift() })
        .opacity(this.cardOpacity(p))
        .onDisAppear(() => { this.settledCards = this.settledCards.filter((key: string) => key !== p.key) })
      }, (p: Photo) => p.key)
    }
  }

  @Builder
  modes() {
    Menu() {
      MenuItem({ content: '按月选择' }).onClick(() => { this.months = true })
      MenuItem({ content: '相似照片 PK' }).onClick(() => { this.model.start([], true) })
      MenuItem({ content: '模式三', labelInfo: '敬请期待' }).enabled(false)
      MenuItem({ content: '模式四', labelInfo: '敬请期待' }).enabled(false)
    }
  }

  @Builder
  sort() {
    Column() {
      Row() {
        if (!this.model.isHome()) {
          Tool({ icon: 'back', label: '返回', color: this.theme.ink, act: () => { this.back() } })
        }
        Tool({ icon: 'settings', label: '设置', color: this.theme.ink, act: () => { this.settings = true } })
        if (this.model.isHome()) {
          if (this.model.settings.undo) {
            this.undoButton()
          } else {
            Blank().width(48)
          }
        }
        Column({ space: 6 }) {
          Text(this.model.done + '   /   ' + (this.model.done + this.model.groups.length) +
            (this.model.scanning ? ' +' : '')).fontSize(16).fontColor(this.theme.ink)
          Progress({ value: this.model.done, total: Math.max(1, this.model.done + this.model.groups.length),
            type: ProgressType.Linear }).width(108).style({ strokeWidth: 2 }).color(this.theme.accent)
            .backgroundColor(this.theme.line)
        }.layoutWeight(1)
        if (this.model.isHome()) {
          Button('其他模式 ▾').height(48).fontSize(15).fontColor(this.theme.ink)
            .backgroundColor(Color.Transparent).bindMenu(this.modes, { placement: Placement.BottomRight })
        } else if (this.model.settings.undo) {
          this.undoButton()
        } else {
          Blank().width(48)
        }
      }.height(56).width('100%').padding({ left: 12, right: 12 })
      Stack({ alignContent: Alignment.Top }) {
        if (this.model.groups.length) {
          this.cards()
        } else {
          Column({ space: 14 }) {
            Text(this.model.scanning ? '正在查找相似照片' : this.model.done === 0 && this.model.settings.pk ?
              '没有找到相似照片' : this.model.done === 0 ? '没有待整理的照片' : '已整理 ' + this.model.done + (this.model.settings.pk ? ' 组' : ' 张'))
              .fontSize(18).fontColor(this.theme.muted)
            Button(this.model.isHome() ? '刷新图库' : this.model.settings.pk ? '返回全部照片' : '返回选月')
              .backgroundColor(Color.Transparent).fontColor(this.theme.accent)
              .onClick(() => {
                if (this.model.isHome()) this.model.reload()
                else this.back()
              })
          }.width('100%').height('100%').justifyContent(FlexAlign.Center)
        }
        if (this.motion.side === Action.Star) {
          this.targets()
        }
      }.width('100%').layoutWeight(1).clip(true)
      if (this.model.groups.length) {
        ForEach(this.model.groups.slice(0, 1), (group: Photo[]) => {
          this.actions(group[0])
        }, (group: Photo[]) => group[0].key)
      }
      Divider().color(this.theme.line).width('90%')
      Scroll() {
        Row({ space: 8 }) {
          ForEach(this.model.books(), (b: Book) => {
            Button(b.name + '  ' + b.members.size).fontColor(this.theme.ink).fontSize(14).borderRadius(6)
              .backgroundColor('#2A' + this.color(b).slice(1)).padding({ left: 10, right: 10, top: 7, bottom: 7 })
              .onClick(() => { this.album = b; this.view = View.Album })
          }, (b: Book) => b.uri + b.name + b.members.size)
        }
      }.scrollable(ScrollDirection.Horizontal).scrollBar(BarState.Off).height(48)
      Row() {
        this.queueButton(true)
        this.queueButton(false)
      }.width('100%')
    }.width('100%').height('100%')
  }

  @Builder
  undoButton() {
    Tool({ icon: 'undo', label: '撤回', color: this.theme.ink, usable: this.model.previous.length > 0,
      act: () => { this.model.undo() } })
  }

  @Builder
  actions(p: Photo) {
    Row() {
      if (this.model.settings.pk) {
        if (this.model.settings.trashButton) {
          Tool({ icon: 'bin', label: '整组加入待删除', color: this.theme.red, diameter: 56,
            bg: '#19EF5350', act: () => this.decide(p, Action.Remove) })
        }
        if (this.motion.side === Action.Remove && this.motion.progress >= 1) {
          Text('整组 ' + this.model.groups[0].length + ' 张待删除').fontColor(this.theme.red)
        }
      } else {
        if (this.model.settings.buttons[0]) {
          Tool({ icon: 'bin', label: '待删除', diameter: 66, color: this.theme.red,
            bg: '#19EF5350', act: () => this.decide(p, Action.Remove) })
        }
        if (this.model.settings.buttons[1]) {
          Tool({ icon: 'star', label: '临时收藏', diameter: 54, color: this.theme.yellow,
            bg: '#19F2B942', act: () => this.decide(p, Action.Star) })
        }
        if (this.model.settings.buttons[2]) {
          Tool({ icon: 'check', label: '保留', diameter: 66, color: this.theme.green,
            bg: '#1936B878', act: () => this.decide(p, Action.Keep) })
        }
      }
    }.width('100%').justifyContent(FlexAlign.SpaceEvenly).padding({ top: 10, bottom: 10 }).enabled(this.deckReady())
  }

  @Builder
  reviewPage() {
    Column() {
      Row() {
        Tool({ icon: 'back', label: '返回', color: this.theme.ink, act: () => { this.back() } })
        if (this.view === View.Album) {
          Text(this.album?.name ?? '').fontSize(21).fontColor(this.theme.ink).layoutWeight(1)
          Text(this.queue().length + ' 张').fontColor(this.theme.muted)
        } else {
          this.queueButton(true)
          this.queueButton(false)
          if (this.model.settings.undo && !this.selected && !this.multi) {
            this.undoButton()
          }
        }
      }.width('100%').height(60).padding({ left: 12, right: 12 })
      if (this.view === View.Stars && !this.selected) {
        Row() {
          if (this.multi) {
            Button('取消').backgroundColor(Color.Transparent).fontColor(this.theme.accent)
              .onClick(() => this.clearSelection())
            Text('已选 ' + this.chosen.length + ' 张').fontColor(this.theme.ink)
            Blank()
            Button(this.chosen.length === Math.min(200, this.model.stars.length) ? '取消全选' : '全选（最多 200 张）')
              .backgroundColor(Color.Transparent).fontColor(this.theme.accent).onClick(() => {
                this.chosen = this.chosen.length === Math.min(200, this.model.stars.length) ?
                  [] : this.model.stars.slice(0, 200)
              })
          } else {
            Text('新相册请在系统图库创建').fontColor(this.theme.muted).fontSize(14)
            Blank()
            Button('刷新').backgroundColor(Color.Transparent).fontColor(this.theme.accent)
              .onClick(() => { this.model.reload() })
          }
        }.width('100%').padding({ left: 12, right: 12 })
      }
      if (this.selected) {
        if (this.view === View.Bin) {
          Button('改为收藏').backgroundColor(Color.Transparent).fontColor(this.theme.yellow).height(48)
            .onClick(() => { if (this.selected) this.change(this.selected, Action.Star) })
        }
        Stack() {
          this.tile(this.selected, false, this.view === View.Bin)
        }.width('100%').layoutWeight(1).clip(true)
      } else if (this.queue().length) {
        Grid() {
          ForEach(this.queue(), (p: Photo) => {
            GridItem() {
              Stack({ alignContent: Alignment.TopEnd }) {
                this.tile(p, true, false)
                if (this.multi) {
                  Text(this.chosen.some((c: Photo) => c.key === p.key) ? '✓' : '')
                    .fontColor(this.theme.accent).backgroundColor(this.theme.paper)
                    .width(24).height(24).textAlign(TextAlign.Center).borderRadius(12).margin(6)
                    .hitTestBehavior(HitTestMode.None)
                }
              }.width('100%').aspectRatio(1).clip(true).borderRadius(6).backgroundColor(this.theme.line)
            }
          }, (p: Photo) => this.view + p.key)
        }.width('100%').layoutWeight(1).columnsTemplate('1fr 1fr 1fr').columnsGap(6).rowsGap(6).padding(12)
      } else {
        Text('暂无照片').layoutWeight(1).fontColor(this.theme.muted)
      }
      if (this.view === View.Bin && this.model.bin.length > 0) {
        Column() {
          Primary({ text: this.selected ? '改为保留' : '将 ' + (this.model.bin.length > 200 ? '前 ' : '') +
            Math.min(200, this.model.bin.length) + ' 张移入最近删除',
            theme: this.theme, danger: this.selected === undefined, act: () => {
              if (this.selected) this.change(this.selected, Action.Keep)
              else this.confirm = this.model.bin.slice(0, 200)
            } })
        }.padding({ left: 22, right: 22, top: 12, bottom: 12 })
      } else if (this.view === View.Stars && this.model.stars.length > 0) {
        Column() {
          Primary({ text: this.selected || this.multi ? '存到图库相册' : '选择照片存到图库相册', theme: this.theme,
            usable: !this.multi || this.chosen.length > 0, act: () => {
              if (this.selected) this.filing = [this.selected]
              else if (this.multi) this.filing = this.chosen.slice()
              else this.multi = true
            } })
          if (this.selected) {
            Button('取消收藏').backgroundColor(Color.Transparent).fontColor(this.theme.accent)
              .onClick(() => { if (this.selected) this.change(this.selected, Action.Keep) })
          }
        }.padding({ left: 22, right: 22, top: 12, bottom: 12 })
      }
    }.width('100%').height('100%')
  }

  private fileTo(book: Book): void {
    const rows = this.filing.slice()
    this.clearSelection()
    this.model.file(rows, book)
  }

  @Builder
  chooser() {
    Stack({ alignContent: Alignment.Bottom }) {
      Row().width('100%').height('100%').backgroundColor('#75000000').onClick(() => { this.back() })
      Column({ space: 12 }) {
        Text(this.winner ? '留下这张照片' : '存到图库相册').fontSize(21).fontColor(this.theme.ink).width('100%')
        if (this.winner) {
          Row({ space: 10 }) {
            Button('保留').layoutWeight(1).height(48).borderRadius(6).backgroundColor(this.theme.line)
              .fontColor(this.theme.green).onClick(() => { if (this.winner) this.submit(this.winner, Action.Keep) })
            Button('临时收藏').layoutWeight(1).height(48).borderRadius(6).backgroundColor(this.theme.line)
              .fontColor(this.theme.yellow).onClick(() => { if (this.winner) this.submit(this.winner, Action.Star) })
          }
        }
        Text(this.model.library.books.length ? '选择要加入的图库相册' : '请在系统图库中新建用户相册后返回刷新')
          .width('100%').fontSize(14).fontColor(this.theme.muted)
        List() {
          ForEach(this.model.library.books, (b: Book) => {
            ListItem() {
              Row() {
                Text(b.name).fontColor(this.theme.ink).layoutWeight(1)
                Text(b.members.size + ' 张').fontSize(14).fontColor(this.theme.muted)
              }.height(56).width('100%').clickEffect({ level: ClickEffectLevel.LIGHT }).onClick(() => {
                if (this.winner) this.submit(this.winner, Action.Filed, b)
                else this.fileTo(b)
              })
            }
          }, (b: Book) => b.uri)
        }.divider({ strokeWidth: 1, color: this.theme.line }).constraintSize({ maxHeight: 300 })
        Button('取消').width('100%').height(48).backgroundColor(Color.Transparent).fontColor(this.theme.accent)
          .onClick(() => { this.back() })
      }.padding(22).backgroundColor(this.theme.paper).borderRadius(16).width('100%')
        .constraintSize({ maxHeight: '95%' }).onClick(() => {})
    }.width('100%').height('100%')
  }

  @Builder
  confirmation() {
    Stack() {
      Row().width('100%').height('100%').backgroundColor('#80000000').onClick(() => { this.confirm = [] })
      Column({ space: 16 }) {
        Text('移入最近删除？').fontSize(21).width('100%').fontColor(this.theme.ink)
        Text('仅提交本次复核的 ' + this.confirm.length +
          ' 张原图。系统图库可能同步到其他设备，恢复期限由系统决定。取消将保留待删记录。')
          .fontSize(15).fontColor(this.theme.muted).lineHeight(22)
        Row() {
          Blank()
          Button('取消').height(48).backgroundColor(Color.Transparent).fontColor(this.theme.ink)
            .onClick(() => { this.confirm = [] })
          Button('确认移入').height(48).backgroundColor(Color.Transparent).fontColor(this.theme.accent)
            .onClick(() => {
              const rows = this.confirm.slice()
              this.confirm = []
              this.model.trash(rows)
            })
        }.width('100%')
      }.width('85%').padding(22).backgroundColor(this.theme.paper).borderRadius(18).onClick(() => {})
    }.width('100%').height('100%')
  }

  build() {
    Stack({ alignContent: Alignment.Center }) {
      if (this.settings) {
        SettingsPage({ model: this.model, theme: this.theme, section: $section, exit: () => { this.closeSettings() },
          color: (n: number) => this.setTone(n) })
      } else if (this.view !== View.Main) {
        this.reviewPage()
      } else if (this.model.active && !this.months) {
        this.sort()
      } else {
        Home({ model: this.model, theme: this.theme, settings: () => { this.settings = true },
          back: () => { this.back() },
          launch: (months: number[]) => {
            this.months = false
            if (months.length) this.model.start(months, false)
          },
          review: (bin: boolean) => this.review(bin) })
      }
      if (this.motion.progress > 0) {
        EdgeDust({ progress: this.motion.progress, side: this.motion.side, amount: this.model.settings.particles })
      }
      if (this.peek.length) {
        Image(this.peek).objectFit(ImageFit.Contain).width('100%').height('100%')
          .backgroundColor(this.theme.paper).scale({ x: this.zoom, y: this.zoom }).hitTestBehavior(HitTestMode.None)
      }
      if (this.winner || this.filing.length) { this.chooser() }
      if (this.confirm.length) { this.confirmation() }
      if (this.model.message.length && !this.winner && !this.confirm.length && !this.filing.length) {
        Column() {
          Blank()
          Text(this.model.message + '    ×').clickEffect({ level: ClickEffectLevel.LIGHT }).fontColor(this.theme.paper).fontSize(14)
            .padding(14).backgroundColor(this.theme.ink).borderRadius(6).width('92%')
            .onClick(() => { this.model.message = '' })
        }.width('100%').height('100%').padding({ bottom: 92 }).hitTestBehavior(HitTestMode.Transparent)
      }
      if (this.model.busy || this.fading) {
        Stack() {
          if (this.model.busy) {
            LoadingProgress().width(38).height(38).color(this.theme.accent)
          }
        }.width('100%').height('100%').hitTestBehavior(HitTestMode.Block)
      }
    }.width('100%').height('100%').backgroundColor(this.theme.paper)
      .onAreaChange((_a: Area, b: Area) => { this.area = Number(b.width) })
  }
}

@Component
struct Burst {
  @Prop amount: number
  @Prop color: string
  @State private t: number = 0
  aboutToAppear(): void {
    setTimeout(() => {
      this.getUIContext().animateTo({ duration: 440, curve: Curve.EaseOut }, () => { this.t = 1 })
    }, 10)
  }
  build() {
    Stack() {
      ForEach(Array.from({ length: Math.round(42 * this.amount / 100) }, (_v: number, i: number) => i), (i: number) => {
        Circle().width(3 + i % 4).height(3 + i % 4).fill(this.color)
          .translate({ x: Math.sin(i * 24) * (26 + this.t * 58), y: Math.cos(i * 36) * (28 + this.t * 70) })
      }, (i: number) => i.toString())
    }.width('100%').height('100%').hitTestBehavior(HitTestMode.None)
  }
}
