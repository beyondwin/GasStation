package com.gasstation.feature.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveArtwork
import com.gasstation.core.designsystem.component.GasStationGuidanceCard
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.R as DesignR

@Composable
internal fun WatchlistLoadingState(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(modifier.padding(horizontal = driveEdge())) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), color = colors.onSurface, strokeWidth = 2.5.dp)
                Text(stringResource(R.string.watchlist_loading), style = GasStationTheme.typography.chip)
            }
        }
        items(5) {
            Row(
                modifier = Modifier.height(96.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(46.dp).background(colors.surfaceVariant, RoundedCornerShape(16.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shape = RoundedCornerShape(7.dp)
                    Box(Modifier.fillMaxWidth(0.48f).height(26.dp).background(colors.surfaceVariant, shape))
                    Box(Modifier.fillMaxWidth(0.62f).height(15.dp).background(colors.surfaceVariant, shape))
                }
            }
        }
    }
}

@Composable
internal fun WatchlistLoadFailureState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    GasStationGuidanceCard(
        title = stringResource(R.string.watchlist_load_failed_title),
        body = stringResource(R.string.watchlist_load_failed_body),
        actionLabel = stringResource(R.string.watchlist_retry),
        onAction = onRetry,
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 15.dp),
    )
}

@Composable
internal fun EmptyWatchlist(onNavigateNearby: () -> Unit, modifier: Modifier = Modifier) {
    GasStationGuidanceCard(
        title = stringResource(R.string.watchlist_empty_title),
        body = stringResource(R.string.watchlist_empty_body),
        actionLabel = stringResource(R.string.watchlist_empty_action),
        onAction = onNavigateNearby,
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 15.dp),
        leadingContent = { DriveArtwork(DesignR.drawable.drive_bookmark, Modifier.size(136.dp)) },
    )
}
