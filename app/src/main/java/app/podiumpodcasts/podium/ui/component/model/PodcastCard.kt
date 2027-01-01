package app.podiumpodcasts.podium.ui.component.model

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.podiumpodcasts.podium.api.db.model.PodcastModel
import app.podiumpodcasts.podium.ui.dialog.ShimmerAsyncImage
import app.podiumpodcasts.podium.ui.theme.Typography

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PodcastCard(
    modifier: Modifier = Modifier,
    podcast: PodcastModel,
    badge: @Composable () -> Unit = { },
    fillWidth: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if(isPressed) 0.97f else 1f,
        label = "podcast_card_scale"
    )
    val artworkShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = (if(fillWidth) Modifier.fillMaxWidth() else Modifier)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Column(
                modifier = if(fillWidth) {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            onClick = onClick
                        )
                        .padding(4.dp)
                } else {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            onClick = onClick
                        )
                        .padding(8.dp)
                        .width(112.dp)
                }
            ) {
                Surface(
                    modifier = if(fillWidth) Modifier.fillMaxWidth() else Modifier,
                    shape = artworkShape,
                    shadowElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    ShimmerAsyncImage(
                        modifier = (if(fillWidth) {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        } else {
                            Modifier.size(112.dp)
                        })
                            .clip(artworkShape)
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = artworkShape
                            ),

                        model = podcast.imageUrl,
                        contentDescription = podcast.fetchTitle(),

                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = podcast.fetchTitle(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = Typography.titleSmallEmphasized
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = podcast.author,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = Typography.labelMedium
                )
            }

            Box(
                Modifier.align(Alignment.TopEnd)
            ) {
                badge()
            }
        }
    }
}