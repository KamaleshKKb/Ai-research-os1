package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        UserProfileEntity::class,
        ProjectEntity::class,
        ResearchReportEntity::class,
        ResearchPlanStepEntity::class,
        SourceEntity::class,
        ClaimEntity::class,
        ClaimEvidenceCrossRef::class,
        MemoryEntity::class,
        DecisionEntity::class,
        MonitoringItemEntity::class,
        MonitoringTopicEntity::class,
        MonitoringRunEntity::class,
        ChangeEntity::class,
        InAppNotificationEntity::class,
        ActionAuditEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun researchReportDao(): ResearchReportDao
    abstract fun sourceDao(): SourceDao
    abstract fun claimDao(): ClaimDao
    abstract fun memoryDao(): MemoryDao
    abstract fun decisionDao(): DecisionDao
    abstract fun monitoringDao(): MonitoringDao
    abstract fun monitoringTopicDao(): MonitoringTopicDao
    abstract fun monitoringRunDao(): MonitoringRunDao
    abstract fun changeDao(): ChangeDao
    abstract fun inAppNotificationDao(): InAppNotificationDao
    abstract fun actionAuditDao(): ActionAuditDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ai_research_os.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
