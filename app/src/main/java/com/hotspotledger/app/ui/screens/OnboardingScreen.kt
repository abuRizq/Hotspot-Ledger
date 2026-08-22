package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wifi
import com.hotspotledger.app.R
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.components.LedgerTextButton
import com.hotspotledger.app.ui.theme.LocalLedgerAccents

/**
 * First run.
 *
 * Previously a fresh install dropped straight onto a home screen of zeroes with thirteen
 * blank screens behind it and no hint of what to do — `seedIfEmpty()` existed but was never
 * called by anything. This is the missing front door.
 */
@Composable
fun OnboardingScreen(
    contentPadding: PaddingValues,
    onAddPackage: () -> Unit,
    onLoadSample: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Lucide.Wifi,
            contentDescription = null,
            tint = LocalLedgerAccents.current.brandText,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = spacing.lg),
        )
        Text(
            text = stringResource(R.string.onboarding_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = spacing.sm),
        )

        Button(
            onClick = onAddPackage,
            modifier = Modifier.fillMaxWidth().padding(top = spacing.xl),
        ) {
            Text(stringResource(R.string.onboarding_add_package))
        }
        OutlinedButton(
            onClick = onLoadSample,
            modifier = Modifier.fillMaxWidth().padding(top = spacing.sm),
        ) {
            Text(stringResource(R.string.onboarding_sample_data))
        }
        LedgerTextButton(
            onClick = onRestoreBackup,
            modifier = Modifier.padding(top = spacing.xs),
        ) {
            Text(stringResource(R.string.onboarding_restore))
        }
    }
}
