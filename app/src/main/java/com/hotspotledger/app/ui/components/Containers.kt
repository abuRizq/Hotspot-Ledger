package com.hotspotledger.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import com.hotspotledger.app.R
import com.hotspotledger.app.ui.theme.LedgerElevation
import com.hotspotledger.app.ui.theme.LocalLedgerAccents
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.MoneyToneDefaults
import com.hotspotledger.app.ui.theme.PillShape

/**
 * The one card.
 *
 * Replaces `SectionCard` (14dp), `RowCard` (12dp) and `ClickableRow` (14dp), whose three
 * different default paddings left sibling rows in the same list misaligned by 2dp.
 * Clickability is a parameter, not a separate component.
 *
 * Depth is carried by the hairline and only then by a shadow you have to look for. That is
 * why the surface is plain white rather than a tonal container: in this system a card is
 * separated from the paper behind it by its outline, not by being a different shade of
 * grey, and nothing lifts on press.
 *
 * @param shape defaults to the 14dp card radius; pass `MaterialTheme.shapes.large` for a
 *   hero card.
 * @param contentPadding pass `PaddingValues(0.dp)` for edge-to-edge content — a tinted
 *   hero band, or a full-width list that draws its own row padding.
 */
@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = LocalSpacing.current
    val padding = contentPadding ?: androidx.compose.foundation.layout.PaddingValues(spacing.lg)
    val cardShape = shape ?: MaterialTheme.shapes.medium
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    val border = BorderStroke(LedgerElevation.Hairline, MaterialTheme.colorScheme.outlineVariant)
    val elevation = CardDefaults.cardElevation(
        defaultElevation = LedgerElevation.Card,
        pressedElevation = LedgerElevation.Card,
        focusedElevation = LedgerElevation.Card,
        hoveredElevation = LedgerElevation.Raised,
    )

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = cardShape,
            colors = colors,
            elevation = elevation,
            border = border,
        ) {
            Column(Modifier.padding(padding), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = cardShape,
            colors = colors,
            elevation = elevation,
            border = border,
        ) {
            Column(Modifier.padding(padding), content = content)
        }
    }
}

/**
 * A card laid out as a single row — the standard list row: leading text block, trailing
 * figure or actions.
 */
@Composable
fun LedgerRowCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val spacing = LocalSpacing.current
    LedgerCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = spacing.lg,
            vertical = spacing.md,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Edit and delete for a list row.
 *
 * Both are real [IconButton]s, so they get the 48dp minimum touch target Material
 * guarantees. The previous implementation drew 15dp icons with 2dp of padding — about a
 * third of the accessible minimum — and the statement screen's delete was the worst of them.
 *
 * Delete is immediate and paired with an undo snackbar; there is deliberately no
 * confirmation dialog.
 */
@Composable
fun RowActions(
    itemLabel: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Lucide.Pencil,
                    contentDescription = stringResource(R.string.cd_edit_item, itemLabel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Lucide.Trash2,
                contentDescription = stringResource(R.string.cd_delete_item, itemLabel),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * The inline, tertiary action — «عرض الكل», «التقارير», "retry".
 *
 * Exists because Material's [TextButton] letters itself in `colorScheme.primary`, and
 * plum-500 on paper is 3.6:1 — below the 4.5:1 a text button needs. The brand's *text*
 * step is a shade darker, and routing every text button through here is what stops that
 * distinction from being re-litigated at each call site.
 */
@Composable
fun LedgerTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = LocalLedgerAccents.current.brandText,
        ),
        content = content,
    )
}

/** A muted caption introducing a group of related controls or rows. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * The quietest label in the system — a token caption, a unit under a figure.
 *
 * Distinct from [SectionLabel]: that one introduces a group and stays readable on its own,
 * this one is subordinate to whatever it annotates.
 */
@Composable
fun FaintLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = LocalLedgerAccents.current.textFaint,
        modifier = modifier,
    )
}

/** A label/value pair, as used in summary cards. */
@Composable
fun SummaryRow(
    label: String,
    modifier: Modifier = Modifier,
    emphasised: Boolean = false,
    value: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (emphasised) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (emphasised) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        value()
    }
}

/**
 * The one rule in the system.
 *
 * A 1dp hairline and nothing else: no 2dp rules, no coloured left-border accents, no
 * double separators.
 */
@Composable
fun LedgerDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = LedgerElevation.Hairline,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/**
 * A read-only state label — `نشط`, `مؤرشف`, `دين`, `بنك`.
 *
 * Tones map to the money set so a pill sitting next to a figure agrees with it. This is
 * deliberately not clickable: a state the user can *change* is a `FilterChip`, and the
 * difference matters because a chip that reads `أرشفة` names an action while a pill that
 * reads `مؤرشف` names the current state. Mixing the two is how a row ends up telling the
 * user what will happen instead of what is.
 */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: MoneyTone = MoneyTone.Neutral,
) {
    val toneColors = MoneyToneDefaults.colors(tone)
    val spacing = LocalSpacing.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = toneColors.onContainer,
        modifier = modifier
            .background(color = toneColors.container, shape = PillShape)
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
    )
}
