import { UIAbility } from '@kit.AbilityKit'
import { window } from '@kit.ArkUI'

export default class EntryAbility extends UIAbility {
  onForeground(): void {
    AppStorage.setOrCreate('pickyForeground', Date.now())
  }

  onWindowStageCreate(stage: window.WindowStage): void {
    stage.loadContent('pages/Index').catch(() => {
      console.error('Picky could not open its start page')
    })
  }
}
