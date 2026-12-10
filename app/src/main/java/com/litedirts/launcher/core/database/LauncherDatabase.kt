package com.litedirts.launcher.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val minecraftVersion: String,
    val modLoader: String,
    val modLoaderVersion: String?,
    val allocatedRamMb: Int,
    val customJvmArgs: String,
    val javaVersion: Int,
    val resolutionScalePercent: Int,
    val gameDirectory: String,
    val lastPlayedTimestamp: Long
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val uuid: String,
    val type: String,
    val accessToken: String?,
    val refreshToken: String?,
    val skinUrl: String?,
    val isSelected: Boolean
)

@Dao
interface LauncherDao {
    @Query("SELECT * FROM profiles ORDER BY lastPlayedTimestamp DESC, name ASC")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity)

    @Delete
    suspend fun deleteProfile(profile: ProfileEntity)

    @Query("SELECT * FROM accounts ORDER BY isSelected DESC, username ASC")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity)

    @Query("UPDATE accounts SET isSelected = (id = :selectedId)")
    suspend fun selectAccount(selectedId: String)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)
}

@Database(entities = [ProfileEntity::class, AccountEntity::class], version = 2, exportSchema = false)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        fun getDatabase(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "litedirt_launcher.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        internal fun resetForTesting() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
