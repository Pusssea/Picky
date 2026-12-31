import { Action } from '../domain/Rules'

@Component
export struct EdgeDust {
  @Prop @Watch('draw') progress: number
  @Prop @Watch('draw') side: Action
  @Prop amount: number
  private ctx: CanvasRenderingContext2D = new CanvasRenderingContext2D(new RenderingContextSettings(true))
  private draw(): void {
    const c = this.ctx
    const w = c.width
    const h = c.height
    c.clearRect(0, 0, w, h)
    if (!this.progress || !w || !h || this.side === Action.None) return
    const top = this.side === Action.Star
    const left = this.side === Action.Remove
    const color = top ? '#F2B942' : left ? '#EF5350' : '#36B878'
    const depth = 34 * this.progress
    const x = top || left ? 0 : w
    c.fillStyle = color
    if (this.progress > 0.8) {
      for (let step = 0; step < depth; step++) {
        c.globalAlpha = 0.18 * (1 - step / depth) * (this.progress - 0.8) * 5
        if (top) c.fillRect(0, step, w, 1)
        else c.fillRect(x + (left ? step : -step - 1), 0, 1, h)
      }
    }
    for (let i = 0; i < (10 + 84 * this.progress) * this.amount / 100; i++) {
      const t = (i * 0.61803) % 1
      const d = (Math.sin(i * 97) + 1) * depth * 0.65
      c.globalAlpha = (0.58 + 0.3 * Math.sin(i)) * this.progress
      c.beginPath()
      c.arc(top ? w * t : x + (left ? d : -d), top ? d : h * t,
        1.1 + (i % 8) * 0.3, 0, Math.PI * 2)
      c.fill()
    }
    c.globalAlpha = 1
  }

  build() {
    Canvas(this.ctx).width('100%').height('100%').hitTestBehavior(HitTestMode.None).onReady(() => this.draw())
  }
}
