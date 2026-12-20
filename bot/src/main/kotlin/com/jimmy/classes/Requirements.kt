package com.jimmy.classes

import kotlinx.serialization.Serializable

@Serializable
data class Requirements(
    val optionalsRequired: Int,
    val requiredTroops: Map<String, Int>,
    val optionalTroops: Map<String, Int>,
)