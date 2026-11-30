package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MoveEntity::class,
        UserGoalEntity::class,
        CustomComboEntity::class,
        GameplanEntity::class,
        TrainingLogEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MatLabDatabase : RoomDatabase() {
    abstract fun moveDao(): MoveDao
    abstract fun goalDao(): GoalDao
    abstract fun comboDao(): ComboDao
    abstract fun gameplanDao(): GameplanDao
    abstract fun trainingLogDao(): TrainingLogDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: MatLabDatabase? = null

        fun getInstance(context: Context): MatLabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MatLabDatabase::class.java,
                    "matlab_mma.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
