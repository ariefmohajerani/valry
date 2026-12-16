package com.valry.app.di

import android.content.Context
import androidx.room.Room
import com.valry.app.data.local.ValryDatabase
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.TransactionDao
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
        ).build()
    }

    @Provides
    fun provideCategoryDao(database: ValryDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideTransactionDao(database: ValryDatabase): TransactionDao = database.transactionDao()
}
