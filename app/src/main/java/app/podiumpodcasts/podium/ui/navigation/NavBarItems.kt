package app.podiumpodcasts.podium.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import app.podiumpodcasts.podium.R
import kotlinx.serialization.Serializable

@Serializable
enum class NavBarItems(
    val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val navKey: NavKey
) {
    HOME(R.string.route_home, Icons.Outlined.Home, Icons.Rounded.Home, Home),
    SUBSCRIPTIONS(
        R.string.route_subscriptions,
        Icons.Outlined.Subscriptions,
        Icons.Rounded.Subscriptions,
        Subscriptions
    ),
    DISCOVER(R.string.route_discover, Icons.Outlined.Explore, Icons.Rounded.Explore, Discover),
    LIBRARY(R.string.route_library, Icons.Outlined.School, Icons.Rounded.School, Library)
}