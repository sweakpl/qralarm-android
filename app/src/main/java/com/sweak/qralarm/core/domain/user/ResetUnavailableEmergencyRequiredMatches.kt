package com.sweak.qralarm.core.domain.user

import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ResetUnavailableEmergencyRequiredMatches @Inject constructor(
    private val userDataRepository: UserDataRepository
) {
    suspend operator fun invoke() {
        val requiredMatches = userDataRepository.emergencyRequiredMatches.first()

        if (requiredMatches !in EMERGENCY_AVAILABLE_REQUIRED_MATCHES) {
            userDataRepository.setEmergencyRequiredMatches(
                matches = EMERGENCY_DEFAULT_REQUIRED_MATCHES
            )
        }
    }
}
