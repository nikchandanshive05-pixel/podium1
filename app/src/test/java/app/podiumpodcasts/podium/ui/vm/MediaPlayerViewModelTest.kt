package app.podiumpodcasts.podium.ui.vm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPlayerViewModelTest {

    @Test
    fun initialState_andNullControllerOperations_areSafe() {
        val vm = MediaPlayerViewModel()

        assertFalse(vm.isPlayerVisible)
        assertFalse(vm.isPlaying)
        assertFalse(vm.canResumeCurrentEpisode)
        assertNull(vm.metadataOrigin)
        assertNull(vm.metadataEpisodeId)
        assertNull(vm.metadataImageSeedColor)
        assertEquals(SourceTypeState.Unknown, vm.mediaSourceType)
        assertTrue(vm.queue.isEmpty())

        // Calling controller-backed methods before controller registration should not throw
        vm.dequeue("non-existent-id")
        vm.play()
        vm.pause()
        vm.seek(1000L)
        vm.seekBack()
        vm.seekForward()
        vm.setPlaybackSpeed(1.5f)
    }
}
