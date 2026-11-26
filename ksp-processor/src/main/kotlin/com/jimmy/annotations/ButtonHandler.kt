package com.jimmy.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class ButtonHandler(val id: String, vararg val buttonIds: String)
