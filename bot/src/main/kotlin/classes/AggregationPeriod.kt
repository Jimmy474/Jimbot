package com.jimmy.classes

import dev.turingcomplete.textcaseconverter.StandardTextCases
import dev.turingcomplete.textcaseconverter.StandardWordsSplitters
import dev.turingcomplete.textcaseconverter.toTextCase

enum class AggregationPeriod {
    MONTH,
    YEAR;

    val n = name.lowercase()
    val title = name.toTextCase(StandardTextCases.PASCAL_SNAKE_CASE, StandardWordsSplitters.UNDERSCORE).replace("_", " ")
}