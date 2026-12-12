package com.gasstation.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.GasStationBackground
import com.gasstation.core.designsystem.component.GasStationGuidanceCard
import com.gasstation.core.designsystem.component.GasStationTopBar
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.R as DesignR

@Composable
fun SettingsLoadingScreen(section: SettingsSection? = null, onBackClick: (() -> Unit)? = null) {
    SettingsStateScaffold(section, onBackClick) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = driveEdge())) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 30.dp).semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSurface, strokeWidth = 2.dp)
                Text(
                    text = stringResource(R.string.settings_loading),
                    style = GasStationTheme.typography.bannerBody,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            repeat(5) { SettingsLoadingRow() }
        }
    }
}

@Composable
fun SettingsLoadFailureScreen(section: SettingsSection? = null, onBackClick: (() -> Unit)? = null, onRetry: () -> Unit) {
    SettingsStateScaffold(section, onBackClick) {
        Box(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            GasStationGuidanceCard(
                title = stringResource(R.string.settings_load_failed_title),
                body = stringResource(R.string.settings_load_failed_body),
                actionLabel = stringResource(R.string.settings_retry),
                onAction = onRetry,
            )
        }
    }
}

@Composable
internal fun SettingsStateScaffold(
    section: SettingsSection? = null,
    onBackClick: (() -> Unit)? = null,
    backEnabled: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    GasStationBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = snackbarHost,
            topBar = {
                GasStationTopBar(
                    title = {
                        val titleStyle = GasStationTheme.typography.topBarTitle
                        Text(
                            text = stringResource(section?.titleResId ?: R.string.settings_title),
                            style = if (section == null) titleStyle else titleStyle.copy(fontSize = 21.sp, lineHeight = 26.sp),
                            modifier = Modifier.semantics { heading() },
                        )
                    },
                    navigationIcon = {
                        if (onBackClick != null) {
                            IconButton(onClick = onBackClick, enabled = backEnabled) {
                                Icon(painterResource(DesignR.drawable.drive_back), stringResource(R.string.settings_back))
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) { content() }
        }
    }
}

@Composable
private fun SettingsLoadingRow() {
    val color = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth().height(96.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.size(46.dp).background(color, RoundedCornerShape(16.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Spacer(Modifier.fillMaxWidth(0.5f).height(26.dp).background(color, RoundedCornerShape(7.dp)))
            Spacer(Modifier.fillMaxWidth(0.65f).height(15.dp).background(color, RoundedCornerShape(5.dp)))
        }
    }
}
