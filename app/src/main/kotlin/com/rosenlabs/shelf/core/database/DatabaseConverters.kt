package com.rosenlabs.shelf.core.database

import androidx.room.TypeConverter
import java.math.BigDecimal
import kotlin.time.Instant

/** How Room stores the types it does not know. Amounts are TEXT, so they keep every decimal. */
class DatabaseConverters {

    @TypeConverter
    fun bigDecimalToText(value: BigDecimal): String = value.toPlainString()

    @TypeConverter
    fun textToBigDecimal(value: String): BigDecimal = BigDecimal(value)

    @TypeConverter
    fun instantToEpochMillis(value: Instant): Long = value.toEpochMilliseconds()

    @TypeConverter
    fun epochMillisToInstant(value: Long): Instant = Instant.fromEpochMilliseconds(value)
}
