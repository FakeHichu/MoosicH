package com.moosich.player.data.library

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class CollectionDatabase(context: Context) : SQLiteOpenHelper(context, "collections.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE playlist (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, created INTEGER NOT NULL)")
        db.execSQL("""CREATE TABLE entry (
            playlist INTEGER NOT NULL REFERENCES playlist(id) ON DELETE CASCADE,
            uri TEXT NOT NULL, position INTEGER NOT NULL,
            PRIMARY KEY (playlist,uri), UNIQUE (playlist,position))""")
        db.execSQL("CREATE TABLE favorite (uri TEXT PRIMARY KEY NOT NULL, added INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE history (uri TEXT NOT NULL, track INTEGER NOT NULL, played INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX history_uri ON history(uri, played)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the first on-disk schema. A future version must supply an explicit migration.
        error("No migration from $oldVersion to $newVersion")
    }
}
