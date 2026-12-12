package com.example.nestra.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.nestra.data.dao.CategoryDao
import com.example.nestra.data.dao.DocumentDao
import com.example.nestra.data.dao.ItemDao
import com.example.nestra.data.dao.LocationDao
import com.example.nestra.data.dao.ReminderDao
import com.example.nestra.data.dao.SearchHistoryDao
import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.ItemEntity
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.data.entities.SearchHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ItemEntity::class,
        LocationEntity::class,
        CategoryEntity::class,
        DocumentEntity::class,
        ReminderEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NestraDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun locationDao(): LocationDao
    abstract fun categoryDao(): CategoryDao
    abstract fun documentDao(): DocumentDao
    abstract fun reminderDao(): ReminderDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        const val DATABASE_NAME = "nestra_vault.db"

        @Volatile
        private var INSTANCE: NestraDatabase? = null

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity(name = "Documents & IDs", icon = "badge", isDefault = true),
            CategoryEntity(name = "Electronics", icon = "devices", isDefault = true),
            CategoryEntity(name = "Keys & Cards", icon = "key", isDefault = true),
            CategoryEntity(name = "Audio & Gadgets", icon = "headphones", isDefault = true),
            CategoryEntity(name = "Clothing & Travel", icon = "checkroom", isDefault = true),
            CategoryEntity(name = "Health & Medical", icon = "medical", isDefault = true),
            CategoryEntity(name = "Tools & Hardware", icon = "build", isDefault = true),
            CategoryEntity(name = "Kitchen & Home", icon = "home", isDefault = true),
            CategoryEntity(name = "Valuables & Keepsakes", icon = "diamond", isDefault = true),
            CategoryEntity(name = "Other", icon = "inventory", isDefault = true)
        )

        /**
         * Preserved forward migration scaffold to prevent destructive data loss on future schema updates.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema v1 -> v2 safe additive migrations belong here.
            }
        }

        fun getInstance(context: Context): NestraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NestraDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.categoryDao()?.insertAll(DEFAULT_CATEGORIES)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
