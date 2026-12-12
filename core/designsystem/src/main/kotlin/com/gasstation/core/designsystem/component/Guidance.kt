package com.gasstation.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme

enum class GuidanceCardSlot {
    Leading,
    Title,
    Body,
    Action,
}

data class GuidanceCardContent(
    val title: String,
    val body: String,
    val actionLabel: String? = null,
    val hasLeadingContent: Boolean = false,
) {
    init {
        require(title.isNotBlank()) { "Guidance card title is required." }
        require(body.isNotBlank()) { "Guidance card body is required." }
        require(actionLabel == null || actionLabel.isNotBlank()) {
            "Guidance card action label must not be blank when provided."
        }
    }

    fun orderedSlots(): List<GuidanceCardSlot> = buildList {
        if (hasLeadingContent) add(GuidanceCardSlot.Leading)
        add(GuidanceCardSlot.Title)
        add(GuidanceCardSlot.Body)
        if (actionLabel != null) add(GuidanceCardSlot.Action)
    }

    fun orderedTextSlots(): List<TextSlotRole> = listOf(
        TextSlotRole(
            slot = StructuredTextSlot.Title,
            role = ChromeTextRole.SectionTitle,
        ),
        TextSlotRole(
            slot = StructuredTextSlot.Body,
            role = ChromeTextRole.Body,
        ),
    )
}

@Composable
fun GasStationGuidanceCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    require((actionLabel == null) == (onAction == null)) {
        "Guidance card action label and callback must be provided together."
    }

    val content = GuidanceCardContent(
        title = title,
        body = body,
        actionLabel = actionLabel,
        hasLeadingContent = leadingContent != null,
    )
    val spacing = GasStationTheme.spacing

    Column(
        modifier.fillMaxWidth().padding(horizontal = spacing.space12, vertical = spacing.space24),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.padding(bottom = spacing.space24)) {
            if (leadingContent != null) leadingContent() else DriveStatusIcon()
        }
        Text(
            content.title,
            style = GasStationTheme.typography.sectionTitle.copy(fontSize = 23.sp, lineHeight = 30.sp),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            content.body,
            modifier = Modifier.padding(top = 11.dp),
            style = GasStationTheme.typography.body.copy(lineHeight = 25.sp, lineBreak = androidx.compose.ui.text.style.LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (content.actionLabel != null && onAction != null) {
            Button(
                modifier = Modifier.padding(top = 26.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColorYellow, contentColor = ColorBlack),
                onClick = onAction,
                enabled = actionEnabled,
            ) {
                Text(content.actionLabel, style = GasStationTheme.typography.body, fontWeight = FontWeight.Bold)
            }
        }
    }
}
