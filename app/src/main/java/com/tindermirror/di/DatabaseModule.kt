package com.tindermirror.di

import android.content.Context
import androidx.room.Room
import com.tindermirror.data.db.TinderMirrorDatabase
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
    fun provideDatabase(
        @ApplicationContext context: Context
    ): TinderMirrorDatabase = Room.databaseBuilder(
        context,
        TinderMirrorDatabase::class.java,
        "tinder_mirror.db"
    ).build()

    @Provides fun provideMatchDao(db: TinderMirrorDatabase) = db.matchDao()
    @Provides fun provideMessageDao(db: TinderMirrorDatabase) = db.messageDao()
    @Provides fun provideProfileDao(db: TinderMirrorDatabase) = db.profileDao()
    @Provides fun provideAutomationDao(db: TinderMirrorDatabase) = db.automationDao()
    @Provides fun provideCronDao(db: TinderMirrorDatabase) = db.cronDao()
}
