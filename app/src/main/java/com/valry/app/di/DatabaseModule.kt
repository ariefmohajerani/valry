package com.valry.app.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.ValryMigrations
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.DetectedDraftDao
import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideValryDatabase(
        @ApplicationContext context: Context,
    ): ValryDatabase {
        return Room.databaseBuilder(
            context,
            ValryDatabase::class.java,
            "valry_finance.db",
        )
            .addMigrations(
                ValryMigrations.MIGRATION_1_2,
                ValryMigrations.MIGRATION_2_3,
                ValryMigrations.MIGRATION_3_4,
                ValryMigrations.MIGRATION_4_5,
            )
            .build()
    }

    @Provides
    fun provideCategoryDao(database: ValryDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideWalletDao(database: ValryDatabase): WalletDao = database.walletDao()

    @Provides
    fun provideTransactionDao(database: ValryDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun providePlanningDao(database: ValryDatabase): PlanningDao = database.planningDao()

    @Provides
    fun providePendingSyncDao(database: ValryDatabase): PendingSyncDao = database.pendingSyncDao()

    @Provides
    fun provideDetectedDraftDao(database: ValryDatabase): DetectedDraftDao = database.detectedDraftDao()

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance().apply {
            runCatching {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
        }
    }
}
