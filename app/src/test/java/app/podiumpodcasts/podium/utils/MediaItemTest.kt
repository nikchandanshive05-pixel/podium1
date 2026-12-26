package app.podiumpodcasts.podium.utils

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class MediaItemTest {

    @Test
    fun mediaMetadata_missingExtras_returnsSafeDefaultsAndNulls() {
        val metadata = MediaMetadata.EMPTY

        assertEquals("", metadata.getOrigin())
        assertEquals("", metadata.getEpisodeId())
        assertEquals("", metadata.getAudioUrl())
        assertNull(metadata.getImageSeedColor())
        assertFalse(metadata.isDownload())
        assertNull(metadata.getResumeAt())
    }

    @Test
    fun mediaItem_missingExtras_returnsSafeDefaultsAndNulls() {
        val mediaItem = MediaItem.EMPTY

        assertEquals("", mediaItem.getOrigin())
        assertEquals("", mediaItem.getEpisodeId())
        assertEquals("", mediaItem.getAudioUrl())
        assertNull(mediaItem.getImageSeedColor())
        assertFalse(mediaItem.isDownload())
        assertNull(mediaItem.getResumeAt())
    }
}
