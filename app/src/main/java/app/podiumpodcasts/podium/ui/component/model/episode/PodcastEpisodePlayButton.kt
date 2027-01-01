package app.podiumpodcasts.podium.ui.component.model.episode

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Surface
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeBundle
import app.podiumpodcasts.podium.ui.component.common.ButtonLabelWithIconInset
import app.podiumpodcasts.podium.ui.formatEpisodePlayTime
import app.podiumpodcasts.podium.ui.vm.MediaPlayerViewModel

private enum class ButtonState {
    PLAYING,
    PLAYED,
    NOT_PLAYING
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PodcastEpisodePlayButton(
    bundle: PodcastEpisodeBundle,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ToggleButtonColors = ToggleButtonDefaults.toggleButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    interactionSource: MutableInteractionSource? = null
) {
    val context = LocalContext.current
    val vm = viewModel<MediaPlayerViewModel>()

    val episode = bundle.episode
    val playState = bundle.playState

    val isCurrentlyEpisode = vm.metadataEpisodeId == episode.id

    val buttonState = when(isCurrentlyEpisode && vm.isPlaying) {
        true -> ButtonState.PLAYING
        false -> when(playState?.played == true) {
            true -> ButtonState.PLAYED
            false -> ButtonState.NOT_PLAYING
        }
    }

    val progress = when {
        buttonState == ButtonState.PLAYED -> 1f
        episode.duration > 0 -> ((playState?.state ?: 0) / episode.duration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    val pillShape = RoundedCornerShape(50)
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

    val containerColor = when {
        !enabled -> colors.disabledContainerColor
        isCurrentlyEpisode -> colors.checkedContainerColor
        else -> colors.containerColor
    }
    val contentColor = when {
        !enabled -> colors.disabledContentColor
        isCurrentlyEpisode -> colors.checkedContentColor
        else -> colors.contentColor
    }
    val showProgressBar = progress > 0f && buttonState != ButtonState.PLAYED

    Surface(
        modifier = modifier
            .heightIn(min = ButtonDefaults.MinHeight)
            .clip(pillShape),
        shape = pillShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        enabled = enabled,
        interactionSource = resolvedInteractionSource,
        onClick = {
            if(!isCurrentlyEpisode) {
                vm.play(context, bundle)
            } else if(vm.isPlaying) {
                vm.pause()
            } else if(vm.canResumeCurrentEpisode) {
                vm.play()
            } else {
                vm.play(context, bundle)
            }
        }
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            if(showProgressBar) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            if(isCurrentlyEpisode)
                                contentColor.copy(alpha = 0.22f)
                            else
                                colors.checkedContainerColor.copy(alpha = 0.22f)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.04f))
                            .height(3.dp)
                            .background(
                                if(isCurrentlyEpisode)
                                    contentColor
                                else
                                    colors.checkedContainerColor
                            )
                    )
                }
            }

            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(buttonState) { state ->
                    ButtonLabelWithIconInset(
                        icon = when(state) {
                            ButtonState.PLAYING -> Icons.Rounded.Pause
                            ButtonState.PLAYED -> Icons.Rounded.PlayCircleOutline
                            ButtonState.NOT_PLAYING -> Icons.Rounded.PlayArrow
                        },
                        label = when(state) {
                            ButtonState.PLAYED -> stringResource(R.string.common_state_played)
                            else -> formatEpisodePlayTime(
                                context = context,
                                duration = episode.duration,
                                state = playState?.state ?: 0
                            )
                        }
                    )
                }
            }
        }
    }
}