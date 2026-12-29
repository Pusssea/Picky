package com.picky.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.picky.domain.*

val Context.preferences by preferencesDataStore("picky")
val resumeSort = booleanPreferencesKey("resume_sort")

/** Single writer owned by PickyModel. A swipe touches one ordered row and one queue row. */
class Records(context: Context) : SQLiteOpenHelper(context, "picky.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE deck (position INTEGER PRIMARY KEY, photo TEXT UNIQUE, direction TEXT, prior TEXT, decided INTEGER UNIQUE)")
        db.execSQL("CREATE TABLE marks (photo TEXT PRIMARY KEY, kind TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE deck ADD COLUMN decided INTEGER")
            db.execSQL("UPDATE deck SET decided=position WHERE direction IS NOT NULL")
            db.execSQL("CREATE UNIQUE INDEX deck_decided ON deck(decided)")
        }
    }

    fun start(photos: List<Photo>) = writableDatabase.transaction {
        execSQL("DELETE FROM deck")
        compileStatement("INSERT INTO deck(photo) VALUES (?)").use { insert ->
            for (photo in photos) {
                insert.bindString(1, photo.key)
                insert.executeInsert()
            }
        }
    }

    fun read(album: Album): Session {
        val visible = album.photos.associateBy { it.key }
        val session = Session()
        readableDatabase.rawQuery("SELECT photo, direction, prior FROM deck ORDER BY decided, position", null).use {
            while (it.moveToNext()) {
                val photo = visible[it.getString(0)] ?: continue
                if (it.isNull(1)) session.remaining.addLast(photo)
                else session.history.addLast(Step(photo, Decision.valueOf(it.getString(1)),
                    it.getString(2)?.let(Decision::valueOf)))
            }
        }
        readableDatabase.rawQuery("SELECT photo, kind FROM marks ORDER BY rowid", null).use {
            while (it.moveToNext()) {
                val photo = visible[it.getString(0)] ?: continue
                session.mark(photo, Decision.valueOf(it.getString(1)))
            }
        }
        return session
    }

    private fun SQLiteDatabase.writeMark(key: String, kind: Decision?) {
        if (kind == null || kind == Decision.KEEP)
            execSQL("DELETE FROM marks WHERE photo=?", arrayOf(key))
        else execSQL("INSERT OR REPLACE INTO marks VALUES (?,?)", arrayOf(key, kind.name))
    }

    fun decide(step: Step) = writableDatabase.transaction {
        // After access changes, cards may be processed out of their original order.
        execSQL("UPDATE deck SET direction=?,prior=?,decided=(SELECT COALESCE(MAX(decided),0)+1 FROM deck) WHERE photo=?",
            arrayOf(step.direction.name, step.before?.name, step.photo.key))
        writeMark(step.photo.key, step.direction)
    }

    fun rewind(step: Step) = writableDatabase.transaction {
        execSQL("UPDATE deck SET direction=NULL,prior=NULL,decided=NULL WHERE photo=?", arrayOf(step.photo.key))
        writeMark(step.photo.key, step.before)
    }

    fun changeMark(photo: Photo, kind: Decision?) = writableDatabase.writeMark(photo.key, kind)

    fun confirmed(keys: List<String>) = writableDatabase.transaction {
        for (key in keys) {
            writeMark(key, null)
            execSQL("DELETE FROM deck WHERE photo=?", arrayOf(key))
        }
    }
}
