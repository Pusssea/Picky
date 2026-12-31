import { Palette } from './Palette'

@Component
export struct Tool {
  @Prop icon: string = ''
  @Prop label: string = ''
  @Prop color: string = '#202020'
  @Prop bg: string = '#00000000'
  @Prop diameter: number = 48
  @Prop usable: boolean = true
  act: () => void = () => {}

  private shape(): string {
    if (this.icon === 'bin') return 'M3 6H21M9 6V3H15V6M6 6V21H18V6M10 10V17M14 10V17'
    if (this.icon === 'star') return 'M12 2L15 9L22 9L16.5 14L18.5 21L12 17L5.5 21L7.5 14L2 9L9 9Z'
    if (this.icon === 'check') return 'M4 12L9 17L20 6'
    if (this.icon === 'undo') return 'M9 4L3 10L9 16M3 10H14C19 10 21 13 21 19'
    if (this.icon === 'next') return 'M4 12H20M13 5L20 12L13 19'
    if (this.icon === 'settings') return 'M10 2H14L15 5L18 6L21 5L23 9L20 12L23 15L21 19L18 18L15 19L14 22H10L9 19L6 18L3 19L1 15L4 12L1 9L3 5L6 6L9 5ZM15 12C15 16 9 16 9 12C9 8 15 8 15 12'
    return 'M20 12H4M11 5L4 12L11 19'
  }

  private pathInPixels(): string {
    const ratio = this.getUIContext().vp2px(1)
    return this.shape().replace(/[0-9]+(\.[0-9]+)?/g, (n: string): string => (Number(n) * ratio).toString())
  }

  build() {
    Button({ type: ButtonType.Circle }) {
      Path().width(24).height(24).commands(this.pathInPixels()).strokeWidth(1.8).stroke(this.color)
        .fill(this.icon === 'star' ? this.color : '#00000000')
    }.width(this.diameter).height(this.diameter).backgroundColor(this.bg).enabled(this.usable)
      .clickEffect({ level: ClickEffectLevel.LIGHT })
      .accessibilityText(this.label).onClick(this.act)
  }
}

@Component
export struct Primary {
  @Prop text: string
  @Prop theme: Palette
  @Prop usable: boolean = true
  @Prop danger: boolean = false
  act: () => void = () => {}
  build() {
    Button(this.text, { type: ButtonType.Normal }).width('100%').height(56).borderRadius(6)
      .backgroundColor(this.usable ? (this.danger ? this.theme.accent : this.theme.ink) : this.theme.line)
      .fontColor(this.usable ? this.theme.paper : this.theme.muted).fontSize(16).enabled(this.usable)
      .clickEffect({ level: ClickEffectLevel.LIGHT })
      .onClick(this.act)
  }
}
