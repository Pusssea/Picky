import { Action, Drag } from '../domain/Rules'

export class Motion {
  x: number
  y: number
  position: number
  side: Action
  progress: number
  constructor(x: number, y: number, position: number, side: Action, progress: number) {
    this.x = x
    this.y = y
    this.position = position
    this.side = side
    this.progress = progress
  }
}

@Component
export struct PhotoTile {
  @Prop @Watch('resetImage') uri: string = ''
  @Prop zoom: number = 0
  @Prop strength: number = 100
  @Prop canSwipe: boolean = false
  @Prop crop: boolean = false
  @Prop tappable: boolean = false
  @State private pressed: boolean = false
  @Prop restore: boolean = false
  @State private dx: number = 0
  @State private dy: number = 0
  @State private broken: boolean = false
  private w: number = 1
  private h: number = 1
  private x0: number = 0
  private y0: number = 0
  private lastX: number = 0
  private lastY: number = 0
  private lastTime: number = 0
  private startTime: number = 0
  private vx: number = 0
  private vy: number = 0
  private dragging: boolean = false
  private consumed: boolean = false
  private timer: number = -1
  private distance: number = 0
  private drag: Drag = new Drag()
  tap: () => void = () => {}
  settled: () => void = () => {}
  preview: (scale: number) => void = () => {}
  update: (motion: Motion) => void = () => {}
  release: (action: Action, x: number, full: boolean) => void = () => {}

  private resetImage(): void {
    this.pressed = false
    this.broken = false
    this.consumed = true
    this.dx = 0
    this.dy = 0
    clearTimeout(this.timer)
  }

  aboutToDisappear(): void {
    clearTimeout(this.timer)
  }

  private reset(): void {
    clearTimeout(this.timer)
    this.preview(0)
    this.update(new Motion(0, 0, 0, Action.None, 0))
    this.getUIContext().animateTo({ duration: 185, curve: Curve.EaseOut }, () => {
      this.dx = 0
      this.dy = 0
    })
  }

  private handle(e: TouchEvent): void {
    const points = e.touches
    if (e.type !== TouchType.Move || points.length !== 1) this.pressed = false
    if (e.type === TouchType.Cancel) {
      this.consumed = true
      this.reset()
      return
    }
    if (e.type === TouchType.Up) {
      const tap = !this.consumed && !this.dragging && Date.now() - this.startTime < 420
      const commit = !this.consumed && this.dragging && this.canSwipe && !this.broken
      this.consumed = true
      if (commit) {
        const recent = Date.now() - this.lastTime < 100
        const action = this.drag.release(recent ? this.vx : 0, recent ? this.vy : 0)
        if (action !== Action.None && !(this.restore && action === Action.Remove)) {
          this.release(action, this.lastX, this.drag.fraction >= 1)
        }
      } else if (tap && (!this.broken || !this.canSwipe)) this.tap()
      this.reset()
      return
    }
    if (points.length === 0) return
    const x = points[0].windowX
    const y = points[0].windowY
    if (points.length > 1) {
      clearTimeout(this.timer)
      this.consumed = true
      this.dx = 0
      this.dy = 0
      this.update(new Motion(0, 0, 0, Action.None, 0))
      const gap = Math.hypot(points[1].windowX - x, points[1].windowY - y)
      if (this.distance === 0) this.distance = Math.max(1, gap)
      if (this.zoom === 0 && Math.abs(gap - this.distance) > 6) {
        this.preview(Math.min(6, Math.max(1, gap / this.distance)))
      }
      return
    }
    if (e.type === TouchType.Down) {
      this.pressed = this.tappable && !this.broken
      this.startTime = Date.now()
      this.lastTime = this.startTime
      this.drag = new Drag()
      this.x0 = x
      this.y0 = y
      this.lastX = x
      this.lastY = y
      this.vx = 0
      this.vy = 0
      this.distance = 0
      this.dragging = false
      this.consumed = false
      clearTimeout(this.timer)
      if (this.zoom === 1) {
        this.timer = setTimeout(() => {
          this.consumed = true
          this.pressed = false
          this.preview(this.crop ? 1 : 2)
        }, 400)
      }
      return
    }
    if (this.consumed || e.type !== TouchType.Move) return
    if (!this.dragging && Math.hypot(x - this.x0, y - this.y0) < 8) return
    this.pressed = false
    this.dragging = true
    clearTimeout(this.timer)
    if (!this.canSwipe || this.broken) return
    const time = Date.now()
    const seconds = Math.max(8, time - this.lastTime) / 1000
    this.vx = (x - this.lastX) / seconds
    this.vy = (y - this.lastY) / seconds
    this.lastTime = time
    this.lastX = x
    this.lastY = y
    this.dx = x - this.x0
    this.dy = y - this.y0
    this.drag.move(this.dx, this.dy, this.w, this.h, this.strength)
    const side = this.restore && this.drag.direction === Action.Remove ? Action.None : this.drag.direction
    this.update(new Motion(this.dx, this.dy, x, side, side === Action.None ? 0 : this.drag.fraction))
  }

  build() {
    Stack() {
      if (this.broken) {
        Text('暂时无法显示').fontColor('#888888')
      } else {
        Image(this.uri).width('100%').height('100%').borderRadius(6)
          .objectFit(this.crop ? ImageFit.Cover : ImageFit.Contain).draggable(false)
          .opacity(this.pressed ? 0.8 : 1)
          .onComplete(event => {
            if (event?.loadingStatus === 1) this.settled()
          })
          .onError(() => {
            this.broken = true
            this.settled()
          })
          .rotate({ angle: 8 * Math.max(-1, Math.min(1, this.dx / (this.w * 0.72))) })
          .translate({ x: this.dx, y: this.dy })
      }
    }.width('100%').height('100%')
    .onAreaChange((_a: Area, b: Area) => {
      this.w = Number(b.width)
      this.h = Number(b.height)
    }).onTouch((e: TouchEvent) => this.handle(e))
  }
}
