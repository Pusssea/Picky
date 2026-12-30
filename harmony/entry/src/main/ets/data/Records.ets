import { common } from '@kit.AbilityKit'
import { relationalStore } from '@kit.ArkData'
import { Action, Change } from '../domain/Rules'

export class Settings {
  tone: number = 0
  strength: number = 100
  particles: number = 100
  zoom: number = 0
  undo: boolean = false
  pkTap: number = 0
  trashButton: boolean = true
  buttons: boolean[] = [true, true, true]
  pinned: string[] = []
  custom: boolean = false
  colors: string[] = []
  tinted: string[] = []
  months: number[] = []
  pk: boolean = false
  active: boolean = false
}

export class Receipt {
  key: string
  name: string
  state: Action
  target: string
  constructor(key: string, name: string, state: Action, target: string) {
    this.key = key
    this.name = name
    this.state = state
    this.target = target
  }
}

export class Records {
  private db: relationalStore.RdbStore
  constructor(db: relationalStore.RdbStore) {
    this.db = db
  }

  static async open(ctx: common.UIAbilityContext): Promise<Records> {
    const db = await relationalStore.getRdbStore(ctx, {
      name: 'picky.db', securityLevel: relationalStore.SecurityLevel.S3
    })
    await db.executeSql('CREATE TABLE IF NOT EXISTS marks (id TEXT PRIMARY KEY, name TEXT, state INTEGER, target TEXT)')
    await db.executeSql('CREATE TABLE IF NOT EXISTS prefs (id INTEGER PRIMARY KEY, data TEXT)')
    return new Records(db)
  }

  async settings(): Promise<Settings> {
    const result = await this.db.querySql('SELECT data FROM prefs WHERE id=1')
    try {
      return result.goToFirstRow() ? JSON.parse(result.getString(0)) as Settings : new Settings()
    } finally {
      result.close()
    }
  }

  async save(options: Settings): Promise<void> {
    await this.db.executeSql('INSERT OR REPLACE INTO prefs VALUES(1,?)', [JSON.stringify(options)])
  }

  async read(): Promise<Receipt[]> {
    const result = await this.db.querySql('SELECT id,name,state,target FROM marks ORDER BY rowid DESC')
    const rows: Receipt[] = []
    try {
      while (result.goToNextRow()) {
        rows.push(new Receipt(result.getString(0), result.getString(1), result.getLong(2), result.getString(3)))
      }
      return rows
    } finally {
      result.close()
    }
  }

  async write(changes: Change[]): Promise<void> {
    this.db.beginTransaction()
    try {
      for (const c of changes) {
        if (c.action === Action.None) await this.db.executeSql('DELETE FROM marks WHERE id=?', [c.photo.key])
        else await this.db.executeSql('INSERT OR REPLACE INTO marks VALUES(?,?,?,?)',
          [c.photo.key, c.photo.name, c.action, c.target])
      }
      this.db.commit()
    } catch (error) {
      this.db.rollBack()
      throw new Error('records')
    }
  }
}
