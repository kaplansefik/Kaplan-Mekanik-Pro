package com.example.ui.screens

import com.example.domain.ai.VerifiedEngineCalculationBundle
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringResultOrigin
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: String,
    val disciplineId: String = EngineeringDiscipline.MECHANICAL.id,
    val isAutoDetectedDiscipline: Boolean = true,
    val resultOriginTag: String = if (isUser) "USER" else EngineeringResultOrigin.AI_ESTIMATE.name,
    val verifiedEngineBundle: VerifiedEngineCalculationBundle? = null,
    val attachedContextNote: String? = null,
    val isSavedToNotes: Boolean = false,
    val isSavedToCalcHistory: Boolean = false,
    val isSavedToFavorites: Boolean = false
)
