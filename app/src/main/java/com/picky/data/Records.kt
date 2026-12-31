package com.picky.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import androidx.datastore.preferences.preferencesDataStore
import com.picky.domain.*

val Context.preferences by preferencesDataStore("picky")
enum class Round(val table: String) { ALL("all_deck"), MONTH("deck"), PK("pk_deck") }

/** Single writer owned by PickyModel. A swipe touches one ordered row and one queue row. */
class Records(context: Context) : SQLiteOpenHelper(context, "picky.db", null, 7) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE deck (position INTEGER PRIMARY KEY, photo TEXT UNIQUE, direction TEXT, prior TEXT, decided INTEGER UNIQUE)")
        db.execSQL("CREATE TABLE marks (photo TEXT PRIMARY KEY, kind TEXT NOT NULL)")
        addTransfers(db)
        addReviewTransfers(db)
        addProgress(db)
        addGroups(db)
        splitRounds(db)
    }

    private fun addTransfers(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE deck ADD COLUMN source TEXT")
        db.execSQL("ALTER TABLE deck ADD COLUMN destination TEXT")
        db.execSQL("CREATE TABLE transfers (photo TEXT PRIMARY KEY, source TEXT, destination TEXT, prior TEXT, undo INTEGER)")
    }

    private fun addReviewTransfers(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE transfers ADD COLUMN review INTEGER NOT NULL DEFAULT 0")
    }

    private fun addProgress(db: SQLiteDatabase) {
        // V4 retained keeps only in the latest deck. Existing queue edits take precedence.
        db.execSQL("INSERT OR IGNORE INTO marks(photo,kind) SELECT photo,'KEEP' FROM deck WHERE direction IS NOT NULL")
    }

    private fun addGroups(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE deck ADD COLUMN cluster INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE transfers ADD COLUMN peers TEXT")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE deck ADD COLUMN decided INTEGER")
            db.execSQL("UPDATE deck SET decided=position WHERE direction IS NOT NULL")
            db.execSQL("CREATE UNIQUE INDEX deck_decided ON deck(decided)")
        }
        if (oldVersion < 3) addTransfers(db)
        if (oldVersion < 4) addReviewTransfers(db)
        if (oldVersion < 5) addProgress(db)
        if (oldVersion < 6) addGroups(db)
        if (oldVersion < 7) splitRounds(db)
    }

    private fun splitRounds(db: SQLiteDatabase) {
        for (mode in listOf(Round.ALL, Round.PK)) {
            db.execSQL("CREATE TABLE ${mode.table} (position INTEGER PRIMARY KEY, photo TEXT UNIQUE, direction TEXT, " +
                "prior TEXT, decided INTEGER UNIQUE, source TEXT, destination TEXT, cluster INTEGER NOT NULL DEFAULT 0)")
        }
        db.execSQL("ALTER TABLE transfers ADD COLUMN mode TEXT NOT NULL DEFAULT 'MONTH'")
        db.execSQL("UPDATE transfers SET mode='PK' WHERE peers IS NOT NULL")
        db.execSQL("INSERT INTO pk_deck SELECT position,photo,direction,prior,decided,source,destination,cluster FROM deck WHERE cluster>0")
        db.execSQL("DELETE FROM deck WHERE cluster>0")
    }

    fun start(photos: List<Photo>) = writableDatabase.transaction {
        execSQL("DELETE FROM deck")
        insertGroups(Round.MONTH, listOf(photos), 0)
    }

    fun appendGroups(groups: List<List<Photo>>, firstId: Int) = writableDatabase.transaction {
        insertGroups(Round.PK, groups, firstId)
    }

    private fun SQLiteDatabase.insertGroups(mode: Round, groups: List<List<Photo>>, firstId: Int) {
        compileStatement("INSERT INTO ${mode.table}(photo,cluster) VALUES (?,?)").use { insert ->
            groups.forEachIndexed { index, photos ->
                insert.bindLong(2, (firstId + index).toLong())
                for (photo in photos) {
                    insert.bindString(1, photo.key)
                    insert.executeInsert()
                }
            }
        }
    }

    // Journal the authorized operation before touching MediaStore. Recovery never moves a file.
    fun prepare(step: Step, undo: Boolean, mode: Round, review: Boolean = false, peers: List<String> = emptyList()) {
        val path = requireNotNull(step.transfer)
        writableDatabase.execSQL("INSERT OR REPLACE INTO transfers VALUES (?,?,?,?,?,?,?,?)",
            arrayOf<Any?>(step.photo.key, path.from, path.to, step.before?.name, if (undo) 1 else 0, if (review) 1 else 0,
                peers.takeIf { it.isNotEmpty() }?.joinToString("\n"), mode.name))
    }

    private fun recover(visible: Map<String, Photo>) {
        readableDatabase.rawQuery("SELECT photo, source, destination, prior, undo, review, peers, mode FROM transfers", null).use {
            while (it.moveToNext()) {
                val photo = visible[it.getString(0)] ?: continue
                val path = Transfer(it.getString(1), it.getString(2))
                val undo = it.getInt(4) != 0
                val step = Step(photo, Decision.FAVORITE, it.getString(3)?.let(Decision::valueOf), path)
                if (photo.folder?.path == (if (undo) path.from else path.to)) {
                    if (it.getInt(5) != 0) finishReview(photo, undo)
                    else resolve(Round.valueOf(it.getString(7)), step, it.getString(6)?.split("\n").orEmpty(), undo)
                } else writableDatabase.execSQL("DELETE FROM transfers WHERE photo=?", arrayOf(photo.key))
            }
        }
    }

    fun read(album: Album, mode: Round): Session {
        val visible = album.photos.associateBy { it.key }
        recover(visible)
        val session = Session()
        readableDatabase.rawQuery("SELECT photo, kind FROM marks ORDER BY rowid", null).use {
            while (it.moveToNext()) {
                val photo = visible[it.getString(0)] ?: continue
                session.mark(photo, Decision.valueOf(it.getString(1)))
            }
        }
        if (mode == Round.PK) {
            // A decision in another mode invalidates the entire unplayed group. Its other
            // candidates may be matched again. A mere permission change never breaks a group.
            writableDatabase.execSQL("DELETE FROM pk_deck WHERE cluster IN (" +
                "SELECT cluster FROM pk_deck JOIN marks USING(photo) WHERE direction IS NULL)")
        }
        readableDatabase.rawQuery("SELECT photo, direction, prior, source, destination, cluster FROM ${mode.table} ORDER BY decided, position", null).use {
            while (it.moveToNext()) {
                val key = it.getString(0)
                if (it.getInt(5) > 0) session.clusters[key] = it.getInt(5)
                val photo = visible[key] ?: continue
                if (it.isNull(1)) {
                    if (session.eligible(photo)) session.remaining.addLast(photo)
                }
                else session.history.addLast(Step(photo, Decision.valueOf(it.getString(1)),
                    it.getString(2)?.let(Decision::valueOf),
                    it.getString(3)?.let { source -> Transfer(source, it.getString(4)) }))
            }
        }
        if (mode == Round.ALL) {
            val additions = session.newcomers(album)
            if (additions.isNotEmpty()) {
                writableDatabase.transaction { insertGroups(mode, listOf(additions), 0) }
                session.remaining.addAll(additions)
            }
        }
        session.restoreGroups()
        return session
    }

    private fun SQLiteDatabase.writeMark(key: String, kind: Decision?) {
        if (kind == null)
            execSQL("DELETE FROM marks WHERE photo=?", arrayOf(key))
        else execSQL("INSERT OR REPLACE INTO marks VALUES (?,?)", arrayOf(key, kind.name))
    }

    // The last step anchors undo. For an all-remove decision it also has REMOVE.
    // Persist only the keys displayed to the user, never a later scan batch.
    fun resolve(mode: Round, winner: Step, peers: List<String>, undo: Boolean) = writableDatabase.transaction {
        for (key in peers) {
            if (undo) {
                execSQL("UPDATE ${mode.table} SET direction=NULL,decided=NULL WHERE photo=?", arrayOf(key))
                writeMark(key, null)
            } else {
                execSQL("UPDATE ${mode.table} SET direction='REMOVE',decided=(SELECT COALESCE(MAX(decided),0)+1 FROM ${mode.table}) WHERE photo=?",
                    arrayOf(key))
                writeMark(key, Decision.REMOVE)
            }
        }
        if (undo) rewind(mode, winner) else decide(mode, winner)
    }

    fun decide(mode: Round, step: Step) = writableDatabase.transaction {
        // After access changes, cards may be processed out of their original order.
        execSQL("UPDATE ${mode.table} SET direction=?,prior=?,source=?,destination=?,decided=(SELECT COALESCE(MAX(decided),0)+1 FROM ${mode.table}) WHERE photo=?",
            arrayOf(step.direction.name, step.before?.name, step.transfer?.from, step.transfer?.to, step.photo.key))
        if (step.transfer != null) execSQL("DELETE FROM transfers WHERE photo=?", arrayOf(step.photo.key))
        writeMark(step.photo.key, step.mark)
    }

    fun rewind(mode: Round, step: Step) = writableDatabase.transaction {
        execSQL("UPDATE ${mode.table} SET direction=NULL,prior=NULL,source=NULL,destination=NULL,decided=NULL WHERE photo=?", arrayOf(step.photo.key))
        if (step.transfer != null) execSQL("DELETE FROM transfers WHERE photo=?", arrayOf(step.photo.key))
        writeMark(step.photo.key, step.before)
    }

    // Filing an existing star must never advance or rewind the sorting deck.
    fun finishReview(photo: Photo, undo: Boolean) = writableDatabase.transaction {
        writeMark(photo.key, if (undo) Decision.FAVORITE else Decision.KEEP)
        execSQL("DELETE FROM transfers WHERE photo=?", arrayOf(photo.key))
    }

    fun changeMark(photo: Photo, kind: Decision?) = writableDatabase.writeMark(photo.key, kind)

    fun markedKeys(): Set<String> = readableDatabase.rawQuery("SELECT photo FROM marks", null).use {
        buildSet { while (it.moveToNext()) add(it.getString(0)) }
    }

    fun confirmed(keys: List<String>) = writableDatabase.transaction {
        for (key in keys) {
            // A later review decision wins over a delayed activity result.
            if (update("marks", android.content.ContentValues().apply { put("kind", Decision.KEEP.name) },
                    "photo=? AND kind=?", arrayOf(key, Decision.REMOVE.name)) != 1) continue
            execSQL("DELETE FROM transfers WHERE photo=?", arrayOf(key))
            for (mode in Round.entries) execSQL("DELETE FROM ${mode.table} WHERE photo=?", arrayOf(key))
        }
    }
}
