package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MatejPortal
import com.example.data.MatejPortals
import com.example.data.PortalCategory
import com.example.data.PortalHealthState
import com.example.data.ThemePreference
import com.example.ui.MatejMailUiState
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusOfflineBgDark
import com.example.ui.theme.StatusOfflineBgLight
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusOnlineBgDark
import com.example.ui.theme.StatusOnlineBgLight

@Composable
fun HubScreen(
    uiState: MatejMailUiState,
    onOpenPortal: (MatejPortal) -> Unit,
    onSetDefaultPortal: (String) -> Unit,
    onCheckAllHealth: () -> Unit,
    onCheckSingleHealth: (MatejPortal) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaultPortal = MatejPortals.findById(uiState.preferences.defaultPortalId)
    val query = uiState.searchQuery.trim()
    val filteredPortals = if (query.isEmpty()) {
        uiState.portals
    } else {
        uiState.portals.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.host.contains(query, ignoreCase = true) ||
                it.regionLabel.contains(query, ignoreCase = true)
        }
    }
    val primaryPortals = filteredPortals.filter { it.category == PortalCategory.PRIMARY }
    val cloudPortals = filteredPortals.filter { it.category == PortalCategory.CLOUD_NODE }

    val darkTheme = when (uiState.preferences.themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "hero_banner") {
                    HeroPortalBanner(
                        defaultPortal = defaultPortal,
                        isCheckingAll = uiState.isCheckingAll,
                        onOpenDefault = { onOpenPortal(defaultPortal) },
                        onCheckAll = onCheckAllHealth,
                    )
                }

                item(key = "search_bar") {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_search_input"),
                        placeholder = {
                            Text(stringResource(R.string.hub_search_hint))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(visible = uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("hub_clear_search"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = stringResource(R.string.hub_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }

                if (filteredPortals.isEmpty()) {
                    item(key = "empty_search") {
                        EmptySearchCard(onClear = { onSearchQueryChange("") })
                    }
                } else {
                    if (primaryPortals.isNotEmpty()) {
                        item(key = "header_primary") {
                            SectionHeader(
                                icon = Icons.Filled.Language,
                                title = stringResource(R.string.hub_section_primary),
                                count = primaryPortals.size,
                            )
                        }
                        item(key = "grid_primary") {
                            PortalGrid(
                                portals = primaryPortals,
                                columns = if (isWide) 2 else 1,
                                defaultPortalId = defaultPortal.id,
                                healthById = uiState.healthById,
                                darkTheme = darkTheme,
                                onOpenPortal = onOpenPortal,
                                onSetDefaultPortal = onSetDefaultPortal,
                                onCheckSingleHealth = onCheckSingleHealth,
                            )
                        }
                    }

                    if (cloudPortals.isNotEmpty()) {
                        item(key = "header_cloud") {
                            SectionHeader(
                                icon = Icons.Filled.Cloud,
                                title = stringResource(R.string.hub_section_cloud),
                                count = cloudPortals.size,
                            )
                        }
                        item(key = "grid_cloud") {
                            PortalGrid(
                                portals = cloudPortals,
                                columns = if (isWide) 2 else 1,
                                defaultPortalId = defaultPortal.id,
                                healthById = uiState.healthById,
                                darkTheme = darkTheme,
                                onOpenPortal = onOpenPortal,
                                onSetDefaultPortal = onSetDefaultPortal,
                                onCheckSingleHealth = onCheckSingleHealth,
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HeroPortalBanner(
    defaultPortal: MatejPortal,
    isCheckingAll: Boolean,
    onOpenDefault: () -> Unit,
    onCheckAll: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_matejmail_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC061329),
                                Color(0xE6071836),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = stringResource(R.string.hub_hero_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBAE6FD),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.hub_hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.hub_hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onOpenDefault,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0A397F),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("hero_open_default_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.hub_launch_default, defaultPortal.host),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    FilledTonalButton(
                        onClick = onCheckAll,
                        enabled = !isCheckingAll,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.12f),
                            disabledContentColor = Color.White.copy(alpha = 0.7f),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_check_all_button"),
                    ) {
                        if (isCheckingAll) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.NetworkCheck,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCheckingAll) {
                                stringResource(R.string.hub_checking)
                            } else {
                                stringResource(R.string.hub_check_all)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun PortalGrid(
    portals: List<MatejPortal>,
    columns: Int,
    defaultPortalId: String,
    healthById: Map<String, PortalHealthState>,
    darkTheme: Boolean,
    onOpenPortal: (MatejPortal) -> Unit,
    onSetDefaultPortal: (String) -> Unit,
    onCheckSingleHealth: (MatejPortal) -> Unit,
) {
    val rows = portals.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { portal ->
                    PortalCard(
                        portal = portal,
                        isDefault = portal.id == defaultPortalId,
                        healthState = healthById[portal.id] ?: PortalHealthState.Idle,
                        darkTheme = darkTheme,
                        onOpen = { onOpenPortal(portal) },
                        onSetDefault = { onSetDefaultPortal(portal.id) },
                        onCheckHealth = { onCheckSingleHealth(portal) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size < columns) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PortalCard(
    portal: MatejPortal,
    isDefault: Boolean,
    healthState: PortalHealthState,
    darkTheme: Boolean,
    onOpen: () -> Unit,
    onSetDefault: () -> Unit,
    onCheckHealth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = if (isDefault) 1.5.dp else 1.dp,
            color = if (isDefault) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDefault) 2.dp else 0.dp),
        modifier = modifier.testTag("portal_card_${portal.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = if (portal.category == PortalCategory.PRIMARY) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = portal.shortBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (portal.category == PortalCategory.PRIMARY) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = portal.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isDefault) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = stringResource(R.string.hub_default_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = portal.host,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onSetDefault,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("set_default_${portal.id}"),
                ) {
                    Icon(
                        imageVector = if (isDefault) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.settings_default_portal),
                        tint = if (isDefault) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Text(
                text = portal.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HealthStatusChip(
                    healthState = healthState,
                    darkTheme = darkTheme,
                    onClick = onCheckHealth,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = portal.regionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthStatusChip(
    healthState: PortalHealthState,
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    val bgColor: Color
    val contentColor: Color
    val label: String

    when (healthState) {
        PortalHealthState.Idle -> {
            bgColor = MaterialTheme.colorScheme.surfaceVariant
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            label = stringResource(R.string.hub_status_idle)
        }
        PortalHealthState.Checking -> {
            bgColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            label = stringResource(R.string.hub_status_checking)
        }
        is PortalHealthState.Reachable -> {
            bgColor = if (darkTheme) StatusOnlineBgDark else StatusOnlineBgLight
            contentColor = if (darkTheme) Color(0xFF86EFAC) else StatusOnline
            label = stringResource(
                R.string.hub_status_online,
                healthState.httpCode,
                healthState.latencyMs,
            )
        }
        is PortalHealthState.Unreachable -> {
            bgColor = if (darkTheme) StatusOfflineBgDark else StatusOfflineBgLight
            contentColor = if (darkTheme) Color(0xFFFCA5A5) else StatusOffline
            label = stringResource(R.string.hub_status_offline)
        }
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (healthState) {
                PortalHealthState.Checking -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.8.dp,
                        color = contentColor,
                    )
                }
                is PortalHealthState.Reachable -> {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(13.dp),
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(contentColor),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun EmptySearchCard(onClear: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.hub_empty_search),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onClear) {
                Text(stringResource(R.string.hub_clear_search))
            }
        }
    }
}
