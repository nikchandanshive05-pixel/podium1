package app.podiumpodcasts.podium.ui.component.model.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.podiumpodcasts.podium.api.db.model.ListModel
import app.podiumpodcasts.podium.api.db.model.SystemLists
import app.podiumpodcasts.podium.ui.component.library.LibraryListRow
import coil3.compose.AsyncImage

private val FavoritesAccent = Color(0xFFF43F5E)
private val HearLaterAccent = Color(0xFFF59E0B)
private val CustomListAccent = Color(0xFF8B5CF6)

@Composable
fun ListLibraryItem(
    modifier: Modifier = Modifier,
    list: ListModel,
    onClick: () -> Unit
) {
    val systemList = list.systemList()
    val accentColor = when(systemList) {
        SystemLists.FAVORITES -> FavoritesAccent
        SystemLists.HEAR_LATER -> HearLaterAccent
        null -> CustomListAccent
    }
    val subtitle = when(list.itemCount) {
        0 -> "Empty"
        1 -> "1 item"
        else -> "${list.itemCount} items"
    }

    LibraryListRow(
        modifier = modifier,
        title = systemList?.label?.let { stringResource(it) }
            ?: list.name,
        subtitle = subtitle,
        iconContainerColor = accentColor.copy(alpha = 0.16f),
        iconContentColor = accentColor,
        badgeContainerColor = accentColor.copy(alpha = 0.16f),
        badgeContentColor = accentColor,
        count = list.itemCount,
        iconContent = {
            if(systemList != null) {
                Icon(
                    imageVector = systemList.icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                val imageUrls = list.getImageUrls()
                if((list.imageUrls ?: "").isBlank() || imageUrls.isEmpty()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.List,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        repeat(2) { row ->
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                repeat(2) { col ->
                                    val index = row * 2 + col
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(2.dp))
                                    ) {
                                        imageUrls.getOrNull(index)?.let { url ->
                                            AsyncImage(
                                                modifier = Modifier.fillMaxSize(),
                                                model = url,
                                                contentScale = ContentScale.Crop,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        onClick = onClick
    )
}