package com.sweak.qralarm.di

import com.sweak.qralarm.BuildConfig
import com.sweak.qralarm.core.data.time.SystemDefaultZoneClock
import com.sweak.qralarm.core.domain.app.AppInfo
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object GlobalModule {

    @Provides
    fun provideClock(): Clock = SystemDefaultZoneClock

    @Provides
    fun provideAppInfo(): AppInfo = AppInfo(
        applicationId = BuildConfig.APPLICATION_ID,
        versionCode = BuildConfig.VERSION_CODE,
        versionName = BuildConfig.VERSION_NAME
    )
}
