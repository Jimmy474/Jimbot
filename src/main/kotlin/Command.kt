package com.jimmy

abstract class Command(
    val category: JimbotCommand,
) {
    fun init(){}
}