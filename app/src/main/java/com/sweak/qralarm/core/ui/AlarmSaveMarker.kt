package com.sweak.qralarm.core.ui

import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmSaveMarker @Inject constructor() {

    private val savedAlarm = AtomicReference<SavedAlarm?>(null)

    fun markSaveStarted(idOfAlarmToEdit: Long) {
        savedAlarm.set(
            if (idOfAlarmToEdit == 0L) SavedAlarm.New else SavedAlarm.Existing(idOfAlarmToEdit)
        )
    }

    fun consume(): SavedAlarm? = savedAlarm.getAndSet(null)

    sealed interface SavedAlarm {
        data object New : SavedAlarm
        data class Existing(val alarmId: Long) : SavedAlarm
    }
}
