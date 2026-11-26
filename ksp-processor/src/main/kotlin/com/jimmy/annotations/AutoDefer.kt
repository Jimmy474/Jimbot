package com.jimmy.annotations

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class AutoDefer(
    val ephemeral: Boolean = false
)
