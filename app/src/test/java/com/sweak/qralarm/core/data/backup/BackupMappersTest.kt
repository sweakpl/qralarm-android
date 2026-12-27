package com.sweak.qralarm.core.data.backup

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import com.sweak.qralarm.core.data.backup.dto.AlarmDto
import com.sweak.qralarm.core.domain.fixture.backupAlarm
import kotlinx.serialization.json.Json
import org.junit.Test

class BackupMappersTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `given backup alarm with vibrations off written before vibration intensity existed, when reading, then vibration intensity is zero`() {
        // Given
        val alarmJson = """{"alarmId":1,"areVibrationsEnabled":false}"""

        // When
        val backupAlarm = json.decodeFromString<AlarmDto>(alarmJson).toBackupAlarm()

        // Then
        assertThat(backupAlarm.vibrationIntensityPercentage).isEqualTo(0)
    }

    @Test
    fun `given backup alarm with vibrations on written before vibration intensity existed, when reading, then vibration intensity is the maximum`() {
        // Given
        val alarmJson = """{"alarmId":1,"areVibrationsEnabled":true}"""

        // When
        val backupAlarm = json.decodeFromString<AlarmDto>(alarmJson).toBackupAlarm()

        // Then
        assertThat(backupAlarm.vibrationIntensityPercentage).isEqualTo(100)
    }

    @Test
    fun `given backup alarm with vibration intensity, when writing and reading it back, then vibration intensity is kept`() {
        // Given
        val backupAlarm = backupAlarm(alarmId = 1).copy(vibrationIntensityPercentage = 30)

        // When
        val alarmJson = json.encodeToString(backupAlarm.toAlarmDto())
        val restoredAlarm = json.decodeFromString<AlarmDto>(alarmJson).toBackupAlarm()

        // Then
        assertThat(restoredAlarm.vibrationIntensityPercentage).isEqualTo(30)
        assertThat(
            restoredAlarm.toAlarmEntity(assignedCodeId = null).vibrationIntensityPercentage
        ).isEqualTo(30)
    }

    @Test
    fun `given backup alarm with zero vibration intensity, when writing, then older versions of the app read vibrations as off`() {
        // Given
        val backupAlarm = backupAlarm(alarmId = 1).copy(vibrationIntensityPercentage = 0)

        // When
        val alarmDto = backupAlarm.toAlarmDto()

        // Then
        assertThat(alarmDto.areVibrationsEnabled).isFalse()
    }

    @Test
    fun `given backup alarm with vibration intensity out of range, when reading, then it is limited to the maximum`() {
        // Given
        val alarmJson = """{"alarmId":1,"vibrationIntensityPercentage":500}"""

        // When
        val backupAlarm = json.decodeFromString<AlarmDto>(alarmJson).toBackupAlarm()

        // Then
        assertThat(backupAlarm.vibrationIntensityPercentage).isEqualTo(100)
    }
}
