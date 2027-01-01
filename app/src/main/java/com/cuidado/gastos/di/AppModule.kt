package com.cuidado.gastos.di

import android.content.Context
import com.cuidado.gastos.data.local.AppDatabase
import com.cuidado.gastos.data.local.CategoryDao
import com.cuidado.gastos.data.local.ExpenseDao
import com.cuidado.gastos.data.local.ParentDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.build(context)

    @Provides
    fun provideExpenseDao(db: AppDatabase): ExpenseDao = db.expenseDao()

    @Provides
    fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideParentDao(db: AppDatabase): ParentDao = db.parentDao()
}
