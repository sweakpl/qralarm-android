package com.sweak.qralarm.core.domain.user

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ResetUnavailableEmergencyRequiredMatchesTest {

    private val userDataRepository = mockk<UserDataRepository>(relaxUnitFun = true)
    private val resetUnavailableEmergencyRequiredMatches =
        ResetUnavailableEmergencyRequiredMatches(userDataRepository)

    @Test
    fun `given required matches that are not offered, when resetting, then 50 is set`() = runTest {
        // Given
        every { userDataRepository.emergencyRequiredMatches } returns flowOf(30)

        // When
        resetUnavailableEmergencyRequiredMatches()

        // Then
        coVerify { userDataRepository.setEmergencyRequiredMatches(matches = 50) }
    }

    @Test
    fun `given offered required matches, when resetting, then they are kept`() = runTest {
        // Given
        every { userDataRepository.emergencyRequiredMatches } returns flowOf(250)

        // When
        resetUnavailableEmergencyRequiredMatches()

        // Then
        coVerify(exactly = 0) { userDataRepository.setEmergencyRequiredMatches(matches = any()) }
    }
}
