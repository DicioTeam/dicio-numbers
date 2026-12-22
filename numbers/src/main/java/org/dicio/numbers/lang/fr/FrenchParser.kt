package org.dicio.numbers.lang.fr

import org.dicio.numbers.parser.Parser
import org.dicio.numbers.parser.lexer.TokenStream
import org.dicio.numbers.unit.Duration
import org.dicio.numbers.unit.Number
import org.dicio.numbers.util.DurationExtractorUtils
import java.time.LocalDateTime

class FrenchParser : Parser("config/fr-fr") {
    override fun extractNumber(
        tokenStream: TokenStream,
        shortScale: Boolean,
        preferOrdinal: Boolean,
        integerOnly: Boolean
    ): () -> Number? {
        val extractor = FrenchNumberExtractor(tokenStream)
        return when {
            integerOnly -> extractor::numberMustBeInteger
            preferOrdinal -> extractor::numberPreferOrdinal
            else -> extractor::numberPreferFraction
        }
    }

    override fun extractDuration(
        tokenStream: TokenStream,
        shortScale: Boolean
    ): () -> Duration? {
        val extractor = FrenchNumberExtractor(tokenStream)
        return DurationExtractorUtils(tokenStream, extractor::numberNoOrdinal)::duration
    }

    override fun extractDateTime(
        tokenStream: TokenStream,
        shortScale: Boolean,
        preferMonthBeforeDay: Boolean,
        now: LocalDateTime
    ): () -> LocalDateTime? {
        return FrenchDateTimeExtractor(tokenStream, now)::dateTime
    }
}
