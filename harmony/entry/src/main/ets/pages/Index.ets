import { Gallery } from '../data/Gallery'
import { Records } from '../data/Records'
@Entry
@Component
struct Index {
  private gallery?: Gallery
  private records?: Records
  build() {
    Text("Picky")
  }
}
