package com.valry.app.di

import android.content.Context
import androidx.room.Room
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.ValryMigrations
import com.valry.app.data.local.dao.CategoryDao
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
            .addMigrations(ValryMigrations.MIGRATION_1_2)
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
}
