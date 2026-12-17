package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.BottomNavTab
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.NavBarBg
import com.example.ui.theme.TextSecondary

@Composable
fun SecureVpnBottomBar(
    activeTab: BottomNavTab,
    onSelectTab: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NavBarBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HorizontalDivider(thickness = 1.dp, color = DividerSubtle.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = stringResource(R.string.nav_home),
                selected = activeTab == BottomNavTab.HOME,
                tag = "nav_home",
                onClick = { onSelectTab(BottomNavTab.HOME) },
                modifier = Modifier.weight(1f)
            ) { tint, isSelected ->
                Icon(
                    imageVector = if (isSelected) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(23.dp)
                )
            }

            BottomNavItem(
                label = stringResource(R.string.nav_stats),
                selected = activeTab == BottomNavTab.STATS,
                tag = "nav_stats",
                onClick = { onSelectTab(BottomNavTab.STATS) },
                modifier = Modifier.weight(1f)
            ) { tint, _ ->
                FeatureGlyphIcon(
                    type = FeatureGlyph.STATS_BARS,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            BottomNavItem(
                label = stringResource(R.string.nav_upgrade),
                selected = activeTab == BottomNavTab.UPGRADE,
                tag = "nav_upgrade",
                onClick = { onSelectTab(BottomNavTab.UPGRADE) },
                modifier = Modifier.weight(1f)
            ) { tint, _ ->
                FeatureGlyphIcon(
                    type = FeatureGlyph.CROWN,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            BottomNavItem(
                label = stringResource(R.string.nav_help),
                selected = activeTab == BottomNavTab.HELP,
                tag = "nav_help",
                onClick = { onSelectTab(BottomNavTab.HELP) },
                modifier = Modifier.weight(1f)
            ) { tint, _ ->
                FeatureGlyphIcon(
                    type = FeatureGlyph.HELP_CIRCLE,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (Color, Boolean) -> Unit
) {
    val activeColor = CyanNeon
    val tint = if (selected) activeColor else TextSecondary
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = activeColor),
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(42.dp)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(listOf(Color.Transparent, activeColor, Color.Transparent)),
                        shape = RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)
                    )
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            iconContent(tint, selected)
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
