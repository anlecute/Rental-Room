package com.example.rentalapp.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.House
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.rentalapp.R
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.NavBorder
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextSecondary

/**
 * Tabs of the landlord. Icon names follow the Lucide reference in the README:
 * House, DoorClosed, Zap, CreditCard, Wrench.
 */
enum class LandlordTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    DASHBOARD(R.string.nav_dashboard, Icons.Filled.House),
    ROOMS(R.string.nav_rooms, Icons.Filled.MeetingRoom),
    UTILITIES(R.string.nav_utilities, Icons.Filled.FlashOn),
    BILLS(R.string.nav_bills, Icons.Filled.CreditCard),
    MAINTENANCE(R.string.nav_maintenance, Icons.Filled.Handyman)
}

/** Tabs of the tenant. */
enum class TenantTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, Icons.Filled.House),
    BILLS(R.string.nav_bills, Icons.Filled.CreditCard),
    MAINTENANCE(R.string.nav_maintenance, Icons.Filled.Handyman),
    SETTINGS(R.string.settings_title, Icons.Filled.Settings)
}

@Composable
fun LandlordBottomBar(
    selectedTab: LandlordTab,
    onTabSelected: (LandlordTab) -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomBar(modifier = modifier) {
        LandlordTab.entries.forEach { tab ->
            AppBottomBarItem(
                selected = tab == selectedTab,
                onClick = { onTabSelected(tab) },
                icon = tab.icon,
                label = stringResource(tab.labelRes)
            )
        }
    }
}

@Composable
fun TenantBottomBar(
    selectedTab: TenantTab,
    onTabSelected: (TenantTab) -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomBar(modifier = modifier) {
        TenantTab.entries.forEach { tab ->
            AppBottomBarItem(
                selected = tab == selectedTab,
                onClick = { onTabSelected(tab) },
                icon = tab.icon,
                label = stringResource(tab.labelRes)
            )
        }
    }
}

@Composable
private fun AppBottomBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = AppSizes.dividerThickness, color = NavBorder)
        NavigationBar(
            containerColor = CardBackground,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0),
            modifier = Modifier.fillMaxWidth().height(AppSizes.bottomBarHeight)
        ) {
            content()
        }
    }
}

@Composable
private fun RowScope.AppBottomBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(AppSizes.navIcon)
            )
        },
        label = {
            Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Primary,
            selectedTextColor = Primary,
            indicatorColor = CardBackground,
            unselectedIconColor = TextSecondary,
            unselectedTextColor = TextSecondary
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun LandlordBottomBarPreview() {
    var selected by remember { mutableStateOf(LandlordTab.DASHBOARD) }
    RentalAppTheme {
        LandlordBottomBar(selectedTab = selected, onTabSelected = { selected = it })
    }
}

@Preview(showBackground = true)
@Composable
private fun TenantBottomBarPreview() {
    var selected by remember { mutableStateOf(TenantTab.HOME) }
    RentalAppTheme {
        TenantBottomBar(selectedTab = selected, onTabSelected = { selected = it })
    }
}
