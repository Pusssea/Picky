export class Palette {
  paper: string = '#F8F7F4'
  ink: string = '#202020'
  muted: string = '#6B6965'
  line: string = '#E5E3DF'
  pink: string = '#F9DAD9'
  accent: string = '#C94430'
  red: string = '#D33E39'
  yellow: string = '#A36C08'
  green: string = '#188353'
  constructor(dark: boolean) {
    if (dark) {
      this.paper = '#111213'
      this.ink = '#F5F3EE'
      this.muted = '#BCBAB7'
      this.line = '#363738'
      this.pink = '#603832'
      this.accent = '#FF9586'
      this.red = '#FF847E'
      this.yellow = '#FFCC63'
      this.green = '#65D59B'
    }
  }
}

export const palette: string[] = ['#DC635B', '#E59332', '#3AA879', '#4088CB', '#9569CB', '#CD6397']
