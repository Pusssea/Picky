import { Organizer } from '../Organizer'
import { Photo } from '../domain/Rules'
import { Palette } from './Palette'
import { Tool, Primary } from './Controls'

@Component
export struct Home {
  @ObjectLink model: Organizer
  @Prop theme: Palette
  @State private year: number = 0
  @State private selected: number[] = []
  @State private picking: boolean = false
  private widthVp: number = 0
  private heightVp: number = 0
  private timer: number = -1
  private startX: number = 0
  private startY: number = 0
  @State private first: number = 0
  back: () => void = () => {}
  settings: () => void = () => {}
  launch: (months: number[]) => void = () => {}
  review: (bin: boolean) => void = () => {}

  aboutToAppear(): void {
    this.year = this.years()[0] ?? new Date().getFullYear()
  }
  aboutToDisappear(): void {
    clearTimeout(this.timer)
  }
  private years(): number[] {
    return Array.from(new Set<number>(this.model.available.map((p: Photo) =>
      Math.floor(p.month / 100)))).sort((a: number, b: number) => b - a)
  }
  private inMonth(key: number): Photo[] {
    return this.model.available.filter((p: Photo) => p.month === key)
  }
  private count(): number {
    return this.model.available.filter((p: Photo) => this.selected.includes(p.month)).length
  }
  private add(key: number): void {
    if (key && !this.selected.includes(key) && this.inMonth(key).length) this.selected = this.selected.concat([key])
  }
  private touch(e: TouchEvent): void {
    if (e.type === TouchType.Up || e.type === TouchType.Cancel) {
      clearTimeout(this.timer)
      if (!this.picking && this.first && e.type === TouchType.Up) {
        if (this.selected.includes(this.first)) this.selected = this.selected.filter((m: number) => m !== this.first)
        else this.add(this.first)
      }
      this.first = 0
      this.picking = false
      return
    }
    if (e.touches.length !== 1) {
      clearTimeout(this.timer)
      this.first = 0
      return
    }
    const x = e.touches[0].x
    const y = e.touches[0].y
    const key = x < 0 || y < 0 || x >= this.widthVp || y >= this.heightVp ? 0 :
      this.year * 100 + 1 + Math.floor(3 * x / this.widthVp) + Math.floor(4 * y / this.heightVp) * 3
    if (e.type === TouchType.Down) {
      this.first = key
      this.startX = x
      this.startY = y
      this.timer = setTimeout(() => {
        this.picking = true
        this.add(this.first)
      }, 400)
    } else if (this.picking) this.add(key)
    else if (Math.hypot(x - this.startX, y - this.startY) > 10) {
      clearTimeout(this.timer)
      this.first = 0
    }
  }
  private canResume(): boolean {
    return !this.model.settings.pk && this.model.settings.months.length > 0 && this.model.groups.length > 0
  }
  private pickAll(): void {
    this.selected = this.count() === this.model.available.length ? [] :
      Array.from(new Set<number>(this.model.available.map((p: Photo) => p.month)))
  }

  @Builder
  cell(key: number, rows: Photo[]) {
    Column() {
      Stack({ alignContent: Alignment.TopEnd }) {
        if (rows.length) {
          Image(rows[0].uri).width('100%').height('100%').objectFit(ImageFit.Cover).draggable(false)
        }
        if (this.selected.includes(key) && rows.length) {
          Text('✓').textAlign(TextAlign.Center).fontColor(this.theme.paper).fontSize(14)
            .width(22).height(22).borderRadius(11).backgroundColor(this.theme.accent).margin(5)
        }
      }.width('100%').layoutWeight(1).backgroundColor(this.theme.line).borderRadius(6).clip(true)
      Row() {
        Text((key % 100) + ' 月').fontSize(14).fontColor(this.theme.ink)
        Blank()
        if (rows.length) {
          Text(rows.length.toString()).fontSize(12).fontColor(this.theme.muted)
        }
      }.width('100%').height(32).padding({ left: 2, right: 2 })
    }.layoutWeight(1).height('100%').padding({ top: 7, left: 7, right: 7 })
    .backgroundColor(this.selected.includes(key) && rows.length ? this.theme.pink : Color.Transparent)
    .opacity(rows.length ? (this.first === key ? 0.7 : 1) : 0.5).borderRadius(12).hitTestBehavior(HitTestMode.None)
  }

  build() {
    Column() {
      Row() {
        if (this.model.allowed) {
          Tool({ icon: 'back', label: '返回全部照片', color: this.theme.ink, act: this.back })
          Text('按月选择').fontSize(21).fontColor(this.theme.ink)
        } else {
          Text() {
            Span('Picky').fontColor(this.theme.ink)
            Span('.').fontColor(this.theme.accent)
          }.fontFamily('serif').fontSize(42).fontStyle(FontStyle.Italic).fontWeight(FontWeight.Bold)
        }
        Blank()
        Tool({ icon: 'settings', label: '设置', color: this.theme.ink, act: this.settings })
      }.height(80).width('100%')
      Divider().color(this.theme.ink)
      if (!this.model.allowed) {
        Blank()
        Text('选择允许整理的照片，所有操作都在本机完成。').fontColor(this.theme.ink)
          .margin({ bottom: 18 }).textAlign(TextAlign.Center)
        Primary({ text: '允许访问照片', theme: this.theme, act: () => { this.model.reload(true) } })
        Blank()
      } else {
        if (this.model.available.length === 0) {
          Blank()
          Text('没有待整理的照片').fontSize(21).fontColor(this.theme.ink)
          Text('已处理和自定义相册里的照片已跳过').fontColor(this.theme.muted).margin(12)
          Button('刷新图库').backgroundColor(Color.Transparent).fontColor(this.theme.accent)
            .onClick(() => { this.model.reload() })
          Blank()
        } else {
          Row() {
            Text(this.year.toString()).fontFamily('serif').fontSize(34).fontColor(this.theme.ink)
            Tool({ icon: 'back', label: '上一年', color: this.theme.ink,
              usable: this.years().indexOf(this.year) < this.years().length - 1,
              act: () => { this.year = this.years()[this.years().indexOf(this.year) + 1] } })
            Tool({ icon: 'next', label: '下一年', color: this.theme.ink, usable: this.years().indexOf(this.year) > 0,
              act: () => { this.year = this.years()[this.years().indexOf(this.year) - 1] } })
            Blank()
            Button(this.count() === this.model.available.length ? '全部整理  ☑' : '全部整理  ☐').backgroundColor(Color.Transparent)
              .fontColor(this.theme.ink).fontSize(15).height(48).onClick(() => this.pickAll())
          }.height(62).width('100%')
          Column({ space: 4 }) {
            ForEach([0, 1, 2, 3], (i: number) => {
              Row({ space: 4 }) {
                ForEach([1, 2, 3], (j: number) => {
                  this.cell(this.year * 100 + i * 3 + j, this.inMonth(this.year * 100 + i * 3 + j))
                }, (j: number) => this.year + '-' + i + '-' + j + '-' + this.model.available.length)
              }.layoutWeight(1).width('100%')
            }, (i: number) => i.toString())
          }.layoutWeight(1).width('100%')
          .onAreaChange((_a: Area, b: Area) => {
            this.widthVp = Number(b.width)
            this.heightVp = Number(b.height)
          }).onTouch((e: TouchEvent) => this.touch(e))
        }
        Divider().color(this.theme.line)
        Row() {
          Text('待整理 ' + this.model.available.length + ' 张').fontColor(this.theme.muted).fontSize(14)
          Blank()
          Tool({ icon: 'bin', label: '待删除', color: this.theme.ink, act: () => this.review(true) })
          Text(this.model.bin.length.toString()).fontColor(this.theme.ink)
          Tool({ icon: 'star', label: '临时收藏', color: this.theme.ink, act: () => this.review(false) })
          Text(this.model.stars.length.toString()).fontColor(this.theme.ink)
        }.height(50).width('100%')
        Primary({ text: this.count() > 0 ? '开始整理 ' + this.count() + ' 张' :
          (this.canResume() ? '继续整理' : '选择月份'), theme: this.theme,
          usable: this.count() > 0 || this.canResume(), act: () => {
            if (this.count()) this.launch(this.selected)
            else this.launch([])
          } })
      }
    }.width('100%').height('100%').padding({ left: 22, right: 22, bottom: 12 })
  }
}
