package com.sweak.qralarm.core.domain.alarm

import assertk.assertThat
import assertk.assertions.isFalse
import com.sweak.qralarm.core.domain.fake.FakeAlarmsRepository
import com.sweak.qralarm.core.domain.fixture.alarm
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Test

class StopAlarmRingingTest {

    private val alarmsRepository = FakeAlarmsRepository()
    private val alarmScheduler = mockk<AlarmScheduler>(relaxUnitFun = true)

    private val stopAlarmRinging = StopAlarmRinging(
        alarmsRepository = alarmsRepository,
        alarmScheduler = alarmScheduler
    )

    @Test
    fun `given running alarm, when its ringing is stopped, then it is not running before the ringing stops`() = runTest {
        // Given
        val alarmId = alarmsRepository.addOrEditAlarm(alarm(isAlarmRunning = true))
        var wasRunningWhenStopped = true
        every { alarmScheduler.stopRinging() } answers {
            wasRunningWhenStopped =
                runBlocking { alarmsRepository.getAlarm(alarmId)!!.isAlarmRunning }
        }

        // When
        stopAlarmRinging(alarmId)

        // Then
        assertThat(wasRunningWhenStopped).isFalse()
        verify { alarmScheduler.stopRinging() }
    }

    @Test
    fun `given no alarm with the id, when its ringing is stopped, then whatever rings is still stopped`() = runTest {
        // Given
        val missingAlarmId = 42L

        // When
        stopAlarmRinging(missingAlarmId)

        // Then
        verify { alarmScheduler.stopRinging() }
    }
}
