package com.anfaro.courier.core.database

import android.content.Context
import androidx.room.Room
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
    fun provideDatabase(@ApplicationContext context: Context): CourierDatabase =
        Room.databaseBuilder(context, CourierDatabase::class.java, CourierDatabase.NAME)
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideProfileDao(db: CourierDatabase) = db.profileDao()

    @Provides
    fun provideCustomerDao(db: CourierDatabase) = db.customerDao()

    @Provides
    fun provideClusterDao(db: CourierDatabase) = db.clusterDao()

    @Provides
    fun provideVisitDao(db: CourierDatabase) = db.visitDao()

    @Provides
    fun provideSessionDao(db: CourierDatabase) = db.sessionDao()

    @Provides
    fun provideSavedRouteDao(db: CourierDatabase) = db.savedRouteDao()

    @Provides
    fun provideOutboxDao(db: CourierDatabase) = db.outboxDao()

    @Provides
    fun provideSyncStateDao(db: CourierDatabase) = db.syncStateDao()

    @Provides
    fun provideSalaryDao(db: CourierDatabase) = db.salaryDao()
}
