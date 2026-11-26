package com.jimmy.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class ModalHandler(
    val id: String,
    val fields: Array<String> = []
)

@Target(AnnotationTarget.LOCAL_VARIABLE)
@Retention(AnnotationRetention.SOURCE)
annotation class ModalExtraData(val ordinal: Int = 0)
