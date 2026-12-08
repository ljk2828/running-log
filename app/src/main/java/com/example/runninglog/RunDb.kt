package com.example.runninglog

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/** 앱 내부 DB(SQLite). 기록은 이 기기에만 저장된다. */
class RunDb(context: Context) : SQLiteOpenHelper(context, "runs.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE runs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                distance_km REAL NOT NULL,
                duration_sec INTEGER,
                pace_sec INTEGER,
                heart_rate INTEGER,
                cadence INTEGER
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** 최신 날짜가 먼저. */
    fun all(): List<Run> =
        readableDatabase.query("runs", null, null, null, null, null, "date DESC, id DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Run(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        date = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("date"))),
                        distanceKm = c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        durationSec = c.intOrNull("duration_sec"),
                        paceSec = c.intOrNull("pace_sec"),
                        heartRate = c.intOrNull("heart_rate"),
                        cadence = c.intOrNull("cadence"),
                    )
                )
            }
        }

    /** id가 0이면 새로 넣고, 아니면 고친다. */
    fun save(run: Run) {
        val values = ContentValues().apply {
            put("date", run.date.toString())
            put("distance_km", run.distanceKm)
            put("duration_sec", run.durationSec)
            put("pace_sec", run.paceSec)
            put("heart_rate", run.heartRate)
            put("cadence", run.cadence)
        }
        if (run.id == 0L) writableDatabase.insertOrThrow("runs", null, values)
        else writableDatabase.update("runs", values, "id = ?", arrayOf(run.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("runs", "id = ?", arrayOf(id.toString()))
    }

    private fun Cursor.intOrNull(column: String): Int? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getInt(index)
    }
}
