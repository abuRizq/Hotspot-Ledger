package com.hotspotledger.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * The Material 3 shape scale.
 *
 * Replaces `LedgerRadius`, whose `Int` constants forced every call site to write
 * `LedgerRadius.md.dp` and which 21 hardcoded `RoundedCornerShape(N.dp)` sites bypassed
 * anyway — including one-off 9dp and 6dp values that matched nothing.
 *
 * Slightly rounder than stock M3, which is the expressive register: generous corners on
 * containers, tighter on small controls.
 */
val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Fully rounded — chips, pills, avatars. */
val PillShape = RoundedCornerShape(percent = 50)
