package com.hotspotledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.MoneyToneDefaults

/** Vertical stacks the label under the value; horizontal puts an icon chip beside them. */
enum class StatLayout { Vertical, Horizontal }

/**
 * The one stat tile.
 *
 * The previous UI had five private near-duplicates of this — `HomeScreen.StatTile`,
 * `MoneyScreens.StatBox`, `MoreScreens.StatementTile`, `HomeScreen.OwedTile` and
 * `CardsScreens.PkgStat` — differing only in padding, label size and which type token they
 * used for the value. Two of them differed by nothing but the value's style, which was
 * almost certainly an accident.
 *
 * @param value a slot rather than a String so callers can pass [AmountText] and keep
 *   tabular alignment and the accessible reading.
 */
@Composable
fun StatTile(
    label: String,
    modifier: Modifier = Modifier,
    tone: MoneyTone = MoneyTone.Neutral,
    layout: StatLayout = StatLayout.Vertical,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    value: @Composable () -> Unit,
) {
    val spacing = LocalSpacing.current
    val toneColors = MoneyToneDefaults.colors(tone)
    val colors = CardDefaults.cardColors(
        containerColor = toneColors.container,
        contentColor = toneColors.onContainer,
    )

    val body: @Composable () -> Unit = {
        when (layout) {
            StatLayout.Vertical -> Column(
                modifier = Modifier.padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (icon != null) {
                    IconChip(icon = icon, tint = toneColors.content)
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = toneColors.onContainer,
                )
                value()
            }

            StatLayout.Horizontal -> Row(
                modifier = Modifier.padding(spacing.md).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    IconChip(icon = icon, tint = toneColors.content)
                }
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = toneColors.onContainer,
                    )
                    value()
                }
            }
        }
    }

    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, colors = colors) { body() }
    } else {
        Card(modifier = modifier, colors = colors) { body() }
    }
}

/** A small tinted square holding an icon — the tile's leading affordance. */
@Composable
fun IconChip(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 28.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                // 14% is one of only three places transparency is sanctioned at all — the
                // sheet scrim and the panels on an ink hero are the others.
                color = tint.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            // Decorative: the tile's own label already carries the meaning.
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.6f),
        )
    }
}
