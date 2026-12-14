package com.rosenlabs.shelf.feature.exchangerate.data

import com.rosenlabs.shelf.feature.exchangerate.data.remote.DollarQuoteDto
import com.rosenlabs.shelf.feature.exchangerate.domain.model.DollarQuote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Instant

class DollarQuoteMappersTest {

    private val balanz = DollarQuoteDto(
        slug = "balanz",
        name = "balanz",
        prettyName = "Balanz",
        ask = 1641.0,
        url = "https://balanz.com",
        slowChange = false,
        stale = false,
        lastSeenAt = "2026-12-13T05:57:03.814Z",
    )

    @Test
    fun `maps every field the policy reads`() {
        assertEquals(
            DollarQuote(
                slug = "balanz",
                name = "balanz",
                displayName = "Balanz",
                ask = BigDecimal("1641"),
                url = "https://balanz.com",
                slowChange = false,
                stale = false,
                lastSeenAt = Instant.parse("2026-12-13T05:57:03.814Z"),
            ),
            balanz.toDomain(),
        )
    }

    @Test
    fun `without a pretty name the name is shown, and without a name the slug`() {
        assertEquals("balanz", balanz.copy(prettyName = null).toDomain().displayName)
        assertEquals("balanz", balanz.copy(prettyName = null, name = "").toDomain().displayName)
    }

    @Test
    fun `a last seen time that cannot be read counts as missing`() {
        assertNull(balanz.copy(lastSeenAt = "yesterday").toDomain().lastSeenAt)
    }

    @Test
    fun `a missing ask stays missing`() {
        assertNull(balanz.copy(ask = null).toDomain().ask)
    }
}
