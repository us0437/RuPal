package com.rupal.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(entities = [CaptureEvent::class], version = 1, exportSchema = true)
abstract class RuPalDatabase : RoomDatabase() {
    abstract fun captureDao(): CaptureDao

    companion object {
        /** Opens the SQLCipher-encrypted database. The passphrase comes from [KeyManager]. */
        fun open(context: Context, passphrase: ByteArray): RuPalDatabase =
            Room.databaseBuilder(context, RuPalDatabase::class.java, "rupal.db")
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .build()
    }
}
