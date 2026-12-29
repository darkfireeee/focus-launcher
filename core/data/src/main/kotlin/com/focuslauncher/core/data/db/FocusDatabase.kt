package com.focuslauncher.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.focuslauncher.core.data.db.dao.AiAnalysisReportDao
import com.focuslauncher.core.data.db.dao.AppTagMappingDao
import com.focuslauncher.core.data.db.dao.BlockerControlDao
import com.focuslauncher.core.data.db.dao.GoalTaskDao
import com.focuslauncher.core.data.db.dao.ProofNoteDao
import com.focuslauncher.core.data.db.entity.AiAnalysisReportEntity
import com.focuslauncher.core.data.db.entity.AlarmConfigEntity
import com.focuslauncher.core.data.db.entity.AppTagMappingEntity
import com.focuslauncher.core.data.db.entity.BatchedNotificationLogEntity
import com.focuslauncher.core.data.db.entity.BlockerProfileEntity
import com.focuslauncher.core.data.db.entity.CalendarSyncOutboxEntity
import com.focuslauncher.core.data.db.entity.DailyQuotaUsageEntity
import com.focuslauncher.core.data.db.entity.EntityLinkEntity
import com.focuslauncher.core.data.db.entity.FocusSessionLogEntity
import com.focuslauncher.core.data.db.entity.GoalEntity
import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.NoteFtsEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactFtsEntity
import com.focuslauncher.core.data.db.entity.RespiteScheduleEntity
import com.focuslauncher.core.data.db.entity.TaskEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        GoalEntity::class,
        TaskEntity::class,
        TimeBlockEntity::class,
        AlarmConfigEntity::class,
        FocusSessionLogEntity::class,
        BlockerProfileEntity::class,
        DailyQuotaUsageEntity::class,
        AppTagMappingEntity::class,
        RespiteScheduleEntity::class,
        ProofArtifactEntity::class,
        ProofArtifactFtsEntity::class,
        NoteEntity::class,
        NoteFtsEntity::class,
        EntityLinkEntity::class,
        BatchedNotificationLogEntity::class,
        CalendarSyncOutboxEntity::class,
        AiAnalysisReportEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun appTagMappingDao(): AppTagMappingDao
    abstract fun goalTaskDao(): GoalTaskDao
    abstract fun proofNoteDao(): ProofNoteDao
    abstract fun blockerControlDao(): BlockerControlDao
    abstract fun aiAnalysisReportDao(): AiAnalysisReportDao

    companion object {
        private const val DB_NAME = "focus_launcher_vault.db"

        /**
         * Opens the encrypted CE Room database (Main process single-writer only).
         */
        fun createEncrypted(
            context: Context,
            passphraseProvider: DatabasePassphraseProvider = KeystoreDatabasePassphraseProvider(context)
        ): FocusDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = passphraseProvider.getOrCreatePassphrase()
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                FocusDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
        }

        /**
         * Unencrypted in-memory database strictly for unit tests.
         */
        fun createInMemoryForTests(context: Context): FocusDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                FocusDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
