package com.moosich.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.moosich.player.MoosicHApplication
import com.moosich.player.playback.audio.ReplayGainProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioDrainTest {
    @Test fun emptyInputBeforeAndAfterPcmDoesNotCopySharedBuffer() {
        val app = RuntimeEnvironment.getApplication() as MoosicHApplication
        val processor = ReplayGainProcessor(app.audio)
        processor.configure(AudioProcessor.AudioFormat(44100, 1, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.queueInput(AudioProcessor.EMPTY_BUFFER)
        assertFalse(processor.output.hasRemaining())
        val frame = ByteBuffer.allocateDirect(2).order(ByteOrder.nativeOrder())
        frame.putShort(1234)
        frame.flip()
        processor.queueInput(frame)
        assertEquals(1234, processor.output.short.toInt())
        processor.queueInput(AudioProcessor.EMPTY_BUFFER)
        processor.queueEndOfStream()
        assertTrue(processor.isEnded)
    }
}
