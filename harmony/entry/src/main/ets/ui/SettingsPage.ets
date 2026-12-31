import { Organizer } from '../Organizer'
import { Book, Action, Photo } from '../domain/Rules'
import { Receipt } from '../data/Records'
import { Palette, palette } from './Palette'
import { Tool, Primary } from './Controls'

@Component
export struct SettingsPage {
  @ObjectLink model: Organizer
  @Prop theme: Palette
  @Link section: string
  @State private sample: number = 0
  @State private search: string = ''
  exit: () => void = () => {}
  color: (tone: number) => void = () => {}

  private selected(): string[] {
    return this.model.books().map((b: Book) => b.uri)
  }

  private pin(book: Book): void {
    const items = this.selected()
    if (items.includes(book.uri)) items.splice(items.indexOf(book.uri), 1)
    else if (items.length < 4) items.push(book.uri)
    else return
    this.model.settings.pinned = items
    this.model.settings.custom = true
    this.model.save()
  }

  private setColor(book: Book, color: string): void {
    const s = this.model.settings
    if (!s.tinted.includes(book.uri)) s.tinted.push(book.uri)
    s.colors[s.tinted.indexOf(book.uri)] = color
    this.model.save()
  }

  private note(r: Receipt): string {
    const books = this.model.library.books.filter((b: Book) => b.members.has(r.key)).map((b: Book) => b.name)
    if (!this.model.library.index.has(r.key)) {
      if (r.state === Action.Submitted) return '系统已接收，主图库已移出。请到最近删除核对'
      return '当前不可见，保留记录'
    }
    if (r.state === Action.Unverified) return '上次回收未核实，已回到待删除'
    if (books.length) return '图库相册 · ' + books.join('、')
    if (r.state === Action.Star) return '临时收藏'
    if (r.state === Action.Remove) return '待删除'
    if (r.state === Action.Filed) return '原相册成员关系有变化'
    return '图库可见'
  }

  @Builder
  choices(title: string, items: string[], selected: number, act: (index: number) => void) {
    Column({ space: 12 }) {
      Text(title).width('100%').fontColor(this.theme.ink).fontWeight(FontWeight.Medium)
      Row() {
        ForEach(items, (item: string, index: number) => {
          Button(item, { type: ButtonType.Normal }).layoutWeight(1).height(48).fontSize(14)
            .fontColor(selected === index ? this.theme.paper : this.theme.ink)
            .backgroundColor(selected === index ? this.theme.ink : this.theme.paper)
            .onClick(() => act(index))
        }, (item: string) => item)
      }.width('100%').borderRadius(24).clip(true).border({ width: 1, color: this.theme.ink })
    }
  }

  @Builder
  toggle(title: string, usable: boolean, act: (yes: boolean) => void) {
    Row() {
      Text(title).fontColor(this.theme.ink).layoutWeight(1)
      Toggle({ type: ToggleType.Switch, isOn: usable }).selectedColor(this.theme.ink).onChange(act)
    }.width('100%').height(54)
  }

  @Builder
  calibrate() {
    Column({ space: 12 }) {
      Text('按平时习惯拖动，松手记录判定距离').fontColor(this.theme.muted)
      if (this.model.library.photos.length) {
        Image(this.model.library.photos[0].uri).objectFit(ImageFit.Contain).draggable(false)
          .layoutWeight(1).width('100%').borderRadius(6)
          .gesture(PanGesture().onActionEnd((e: GestureEvent) => {
            const x = Math.abs(e.offsetX)
            const y = Math.abs(e.offsetY)
            const base = x > y ? Number(e.target.area.width) * 0.28 : Number(e.target.area.height) * 0.23
            if (Math.max(x, y) >= 20 && base > 0) {
              this.sample = Math.max(60, Math.min(150, Math.round(100 * Math.max(x, y) / base)))
            }
          }))
      }
      Primary({ text: this.sample ? '应用 ' + this.sample + '%' : '等待拖动', theme: this.theme,
        usable: this.sample > 0, act: () => {
          this.model.settings.strength = this.sample
          this.model.save()
          this.section = '手势与预览'
        } })
    }.layoutWeight(1)
  }

  @Builder
  records() {
    Row() {
      TextInput({ placeholder: '搜索文件名', text: this.search }).layoutWeight(1)
        .onChange((v: string) => { this.search = v })
      Button('刷新').backgroundColor(Color.Transparent).fontColor(this.theme.accent)
        .onClick(() => { this.model.reload() })
    }.margin({ top: 12, bottom: 12 })
    Text('图库不开放最近删除列表，请在系统图库中核对。').fontColor(this.theme.muted).fontSize(14)
    List() {
      ForEach(this.model.receipts.filter((r: Receipt) => r.name.toLowerCase().includes(this.search.toLowerCase())),
        (r: Receipt) => {
          ListItem() {
            Column({ space: 6 }) {
              Text(r.name).width('100%').fontColor(this.theme.ink)
              Text(this.note(r)).width('100%').fontSize(14).fontColor(this.theme.muted)
            }.padding({ top: 14, bottom: 14 })
          }
        }, (r: Receipt) => r.key + this.note(r))
    }.divider({ strokeWidth: 1, color: this.theme.line }).layoutWeight(1)
  }

  @Builder
  entry(title: string, detail: string) {
    Button({ type: ButtonType.Normal }) {
      Row() {
        Column({ space: 4 }) {
          Text(title).fontSize(17).fontColor(this.theme.ink)
          Text(detail).fontSize(14).fontColor(this.theme.muted)
        }.alignItems(HorizontalAlign.Start).layoutWeight(1)
        Text('→').fontSize(22).fontColor(this.theme.muted)
      }.width('100%')
    }.backgroundColor(Color.Transparent).width('100%').constraintSize({ minHeight: 56 })
      .padding({ top: 6, bottom: 6 }).onClick(() => { this.section = title })
  }

  build() {
    Column() {
      Row() {
        Tool({ icon: 'back', label: '返回', color: this.theme.ink, act: this.exit })
        Text(this.section || '设置')
          .fontColor(this.theme.ink).fontSize(21).fontWeight(FontWeight.Medium)
      }.width('100%').height(60)
      Divider().color(this.theme.line)
      if (this.section === '无感调节') {
        this.calibrate()
      } else if (this.section === '核对图库') {
        this.records()
      } else {
        Scroll() {
          Column({ space: 14 }) {
            if (!this.section) {
              this.choices('外观', ['跟随系统', '浅色', '深色'], this.model.settings.tone, (index: number) => {
                this.model.settings.tone = index
                this.model.save()
                this.color(index)
              })
              Divider().color(this.theme.line)
              this.toggle('添加撤回功能', this.model.settings.undo, (v: boolean) => {
                this.model.settings.undo = v
                this.model.clearUndo()
                this.model.save()
              })
              Divider().color(this.theme.line)
              this.entry('手势与预览', '拖动力度、粒子浓度、照片放大')
              Divider().color(this.theme.line)
              this.entry('逐张整理', '全部照片和按月选择的底部按钮')
              Divider().color(this.theme.line)
              this.entry('相似照片 PK', '点选操作、整组待删按钮')
              Divider().color(this.theme.line)
              this.entry('图库联动', '核对图库、收藏夹相册')
            } else if (this.section === '手势与预览') {
              Row() {
                Text('拖动判定力度 · ' + this.model.settings.strength + '%').fontColor(this.theme.ink)
                Blank()
                Button('恢复默认').backgroundColor(Color.Transparent).fontColor(this.theme.accent)
                  .onClick(() => { this.model.settings.strength = 100; this.model.save() })
              }.width('100%')
              Row() {
                Slider({ min: 60, max: 150, value: this.model.settings.strength, step: 1 }).layoutWeight(1)
                  .selectedColor(this.theme.accent).blockColor(this.theme.accent)
                  .onChange((n: number, mode: SliderChangeMode) => {
                    this.model.settings.strength = n
                    if (mode === SliderChangeMode.End || mode === SliderChangeMode.Click) this.model.save()
                  })
                Button('无感调节').fontColor(this.theme.accent).backgroundColor(Color.Transparent)
                  .enabled(this.model.library.photos.length > 0)
                  .onClick(() => { this.sample = 0; this.section = '无感调节' })
              }
              Text('粒子浓度 · ' + this.model.settings.particles + '%').width('100%').fontColor(this.theme.ink)
              Slider({ min: 0, max: 150, value: this.model.settings.particles, step: 10 })
                .selectedColor(this.theme.accent).blockColor(this.theme.accent)
                .onChange((n: number, mode: SliderChangeMode) => {
                  this.model.settings.particles = n
                  if (mode === SliderChangeMode.End || mode === SliderChangeMode.Click) this.model.save()
                })
              Divider().color(this.theme.line)
              this.choices('照片放大', ['双指缩放', '长按放大', '关闭'], this.model.settings.zoom, (i: number) => {
                this.model.settings.zoom = i
                this.model.save()
              })
            } else if (this.section === '相似照片 PK') {
              this.choices('PK 点选后', ['选择相册', '直接保留', '临时收藏'], this.model.settings.pkTap, (i: number) => {
                this.model.settings.pkTap = i
                this.model.save()
              })
              this.toggle('PK 全部删除按钮', this.model.settings.trashButton, (v: boolean) => {
                this.model.settings.trashButton = v
                this.model.save()
              })
            } else if (this.section === '逐张整理') {
              Text('底部点按操作').width('100%').fontColor(this.theme.ink)
              ForEach(['待删除', '临时收藏', '保留'], (name: string, index: number) => {
                this.toggle(name, this.model.settings.buttons[index], (v: boolean) => {
                  this.model.settings.buttons[index] = v
                  this.model.save()
                })
              })
              Divider().color(this.theme.line)
              Text('全部照片与按月选择共用这些按钮。关闭按钮后仍可滑动。').fontColor(this.theme.muted).fontSize(14)
            } else {
              Primary({ text: '核对图库', theme: this.theme, usable: this.model.allowed, act: () => {
                this.section = '核对图库'
                this.model.reload()
              } })
              Text('收藏夹相册 · ' + this.selected().length + ' / 4').width('100%').fontColor(this.theme.ink)
              Text('在系统图库中新建相册后，返回刷新即可选择。').width('100%').fontColor(this.theme.muted).fontSize(14)
              ForEach(this.model.library.books, (book: Book) => {
                this.toggle(book.name, this.selected().includes(book.uri), (_v: boolean) => this.pin(book))
                if (this.selected().includes(book.uri)) {
                  Row() {
                    ForEach(palette, (c: string) => {
                      Button(this.model.settings.colors[this.model.settings.tinted.indexOf(book.uri)] === c ? '✓' : '')
                        .backgroundColor(c).width(44).height(40).borderRadius(6)
                        .onClick(() => this.setColor(book, c))
                    })
                  }.width('100%').justifyContent(FlexAlign.SpaceBetween)
                }
              }, (b: Book) => b.uri + b.name)
            }
          }.padding({ top: 16, bottom: 24 })
        }.layoutWeight(1).scrollBar(BarState.Off)
      }
    }.padding({ left: 22, right: 22, bottom: 12 }).width('100%').height('100%')
  }
}
