package com.anirudh.offlinefirstsyncengine.db



import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.anirudh.offlinefirstsyncengine.ds.Command
import com.anirudh.offlinefirstsyncengine.ds.Document

@Database(entities = [Document::class, Command::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun commandDao(): CommandDao

    companion object {
        // Volatile ensures that the value of INSTANCE is always up-to-date and
        // the same for all execution threads.
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            // Return the existing instance if it exists, otherwise create the database.
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "collab_text_database"
                ).build()
                INSTANCE = instance
                // return instance
                instance
            }
        }
    }
}
