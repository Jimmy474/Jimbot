package com.jimmy.database

import kotlinx.serialization.Serializable

@Serializable
data class Emoji(
    val id: ULong,
    val name: String,
    val animated: Boolean = true
) {
    override fun toString(): String {
        return "<${if (animated) "a" else ""}:$name:$id>"
    }
}