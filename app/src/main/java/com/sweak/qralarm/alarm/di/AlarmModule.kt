package com.sweak.qralarm.alarm.di

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.media.AudioManager
import com.sweak.qralarm.alarm.BroadcastAlarmMuter
import com.sweak.qralarm.alarm.QRAlarmManager
import com.sweak.qralarm.alarm.service.AlarmServiceRingingState
import com.sweak.qralarm.core.domain.alarm.AlarmMuter
import com.sweak.qralarm.core.domain.alarm.AlarmNotifier
import com.sweak.qralarm.core.domain.alarm.AlarmRingingState
import com.sweak.qralarm.core.domain.alarm.AlarmScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AlarmModule {

    @Provides
    @Singleton
    fun provideQRAlarmManager(
        alarmManager: AlarmManager,
        notificationManager: NotificationManager,
        @ApplicationContext context: Context
    ): QRAlarmManager = QRAlarmManager(alarmManager, notificationManager, context)

    @Provides
    fun provideAlarmScheduler(qrAlarmManager: QRAlarmManager): AlarmScheduler = qrAlarmManager

    @Provides
    fun provideAlarmNotifier(qrAlarmManager: QRAlarmManager): AlarmNotifier = qrAlarmManager

    @Provides
    fun provideAlarmMuter(broadcastAlarmMuter: BroadcastAlarmMuter): AlarmMuter =
        broadcastAlarmMuter

    @Provides
    fun provideAlarmRingingState(
        alarmServiceRingingState: AlarmServiceRingingState
    ): AlarmRingingState = alarmServiceRingingState

    @Provides
    fun provideAlarmManager(app: Application): AlarmManager =
        app.getSystemService(Service.ALARM_SERVICE) as AlarmManager

    @Provides
    fun provideNotificationManager(app: Application): NotificationManager =
        app.getSystemService(Service.NOTIFICATION_SERVICE) as NotificationManager

    @Provides
    fun provideAudioManager(app: Application): AudioManager =
        app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
}