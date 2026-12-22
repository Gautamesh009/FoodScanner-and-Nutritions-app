package com.regionalfoodscanner.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.regionalfoodscanner.app.data.local.dao.MealDao
import com.regionalfoodscanner.app.data.local.dao.OfflineRecipeDao
import com.regionalfoodscanner.app.data.local.entity.MealIngredientEntity
import com.regionalfoodscanner.app.data.local.entity.MealLogEntity
import com.regionalfoodscanner.app.data.local.entity.OfflineRecipeEntity
import com.regionalfoodscanner.app.data.local.entity.RepeatMealCacheEntity
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.UserGoal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FoodScannerTypeConverters {
    @TypeConverter
    fun fromUserGoal(goal: UserGoal): String = goal.name

    @TypeConverter
    fun toUserGoal(value: String): UserGoal =
        runCatching { UserGoal.valueOf(value) }.getOrDefault(UserGoal.FAT_LOSS)

    @TypeConverter
    fun fromMealSource(source: MealSource): String = source.name

    @TypeConverter
    fun toMealSource(value: String): MealSource =
        runCatching { MealSource.valueOf(value) }.getOrDefault(MealSource.OFFLINE_ESTIMATE)
}

@Database(
    entities = [
        MealLogEntity::class,
        MealIngredientEntity::class,
        RepeatMealCacheEntity::class,
        OfflineRecipeEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(FoodScannerTypeConverters::class)
abstract class FoodScannerDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun offlineRecipeDao(): OfflineRecipeDao

    companion object {
        private const val DATABASE_NAME = "regional_food_scanner.db"

        @Volatile
        private var instance: FoodScannerDatabase? = null

        fun getInstance(context: Context): FoodScannerDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appContext: Context): FoodScannerDatabase {
            val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            lateinit var database: FoodScannerDatabase
            database = Room.databaseBuilder(
                appContext,
                FoodScannerDatabase::class.java,
                DATABASE_NAME,
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedScope.launch {
                            database.offlineRecipeDao().insertAll(OfflineRecipeSeedData.recipes)
                        }
                    }
                })
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
            return database
        }
    }
}
