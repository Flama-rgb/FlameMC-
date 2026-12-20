package com.flamemc.app

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import com.llamatik.core.platform.StableDiffusionBridge
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Offline text-to-video adapter. Model weights are selected by the user and kept
 * in app-private storage; no provider key or cloud account is required.
 */
object LocalVideoEngine {
    fun initialize(modelPath: String, vaePath: String, t5Path: String): Boolean {
        val loaded = StableDiffusionBridge.initModel(
            modelPath = modelPath,
            threads = 4,
            vaePath = vaePath,
            t5xxlPath = t5Path
        )
        return loaded && StableDiffusionBridge.supportsVideoGeneration()
    }

    fun generateMp4(prompt: String, output: File): File {
        val packed = StableDiffusionBridge.txt2video(
            prompt = prompt,
            negativePrompt = "blurry, low quality, distorted",
            width = 512,
            height = 512,
            videoFrames = 16,
            fps = 8,
            cfgScale = 7.0f,
            seed = -1L
        )
        require(packed.size > 16) { "The video model returned no frames." }
        val header = ByteBuffer.wrap(packed, 0, 16).order(ByteOrder.LITTLE_ENDIAN)
        val frameCount = header.int
        val width = header.int
        val height = header.int
        val fps = header.int
        require(frameCount > 0 && width > 0 && height > 0 && fps > 0) { "The model returned an invalid video." }
        val frameSize = width * height * 4
        require(packed.size >= 16L + frameCount.toLong() * frameSize) { "The model returned incomplete frames." }
        val frames = ArrayList<ByteArray>(frameCount)
        for (i in 0 until frameCount) {
            val start = 16 + i * frameSize
            frames.add(packed.copyOfRange(start, start + frameSize))
        }
        output.parentFile?.mkdirs()
        encodeH264(frames, width, height, fps, output)
        return output
    }

    private fun encodeH264(frames: List<ByteArray>, width: Int, height: Int, fps: Int, output: File) {
        val mime = MediaFormat.MIMETYPE_VIDEO_AVC
        val encoderInfo = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(mime, true) } &&
                info.getCapabilitiesForType(mime).colorFormats.any {
                    it == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar ||
                    it == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar ||
                    it == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
                }
        } ?: error("This phone does not expose a compatible H.264 encoder.")
        val colorFormat = encoderInfo.getCapabilitiesForType(mime).colorFormats.first {
            it == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar ||
            it == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar ||
            it == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
        }
        val format = MediaFormat.createVideoFormat(mime, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createByCodecName(encoderInfo.name)
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var track = -1
        val info = MediaCodec.BufferInfo()
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            for ((index, rgba) in frames.withIndex()) {
                val inputIndex = codec.dequeueInputBuffer(10_000)
                check(inputIndex >= 0) { "Video encoder is busy. Try again." }
                val input = codec.getInputBuffer(inputIndex) ?: error("Encoder input buffer unavailable.")
                input.clear()
                input.put(toYuv420(rgba, width, height, colorFormat))
                codec.queueInputBuffer(inputIndex, 0, input.position(), index * 1_000_000L / fps, 0)
                drain(codec, muxer, info, false) { newTrack ->
                    track = newTrack
                    muxerStarted = true
                }
            }
            val eosIndex = codec.dequeueInputBuffer(10_000)
            check(eosIndex >= 0) { "Could not finish video encoding." }
            codec.queueInputBuffer(eosIndex, 0, 0, frames.size * 1_000_000L / fps, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            var ended = false
            while (!ended) {
                ended = drain(codec, muxer, info, true) { newTrack ->
                    track = newTrack
                    muxerStarted = true
                }
            }
            check(muxerStarted && track >= 0 && output.exists() && output.length() > 0) {
                "MP4 export failed on this phone."
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            if (muxerStarted) runCatching { muxer.stop() }
            muxer.release()
        }
    }

    private fun drain(
        codec: MediaCodec,
        muxer: MediaMuxer,
        info: MediaCodec.BufferInfo,
        waitForEos: Boolean,
        onFormat: (Int) -> Unit
    ): Boolean {
        var ended = false
        while (true) {
            val index = codec.dequeueOutputBuffer(info, if (waitForEos) 10_000 else 0)
            when {
                index == MediaCodec.INFO_TRY_AGAIN_LATER -> return ended
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> onFormat(muxer.addTrack(codec.outputFormat)).also { muxer.start() }
                index >= 0 -> {
                    val buffer = codec.getOutputBuffer(index)
                    if (info.size > 0 && buffer != null) {
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        muxer.writeSampleData(0, buffer, info)
                    }
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) ended = true
                    codec.releaseOutputBuffer(index, false)
                    if (ended) return true
                }
            }
        }
    }

    private fun toYuv420(rgba: ByteArray, width: Int, height: Int, colorFormat: Int): ByteArray {
        val ySize = width * height
        val output = ByteArray(ySize * 3 / 2)
        var yIndex = 0
        var uIndex = ySize
        var vIndex = ySize + ySize / 4
        val semiPlanar = colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar ||
            colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
        for (row in 0 until height) {
            for (col in 0 until width) {
                val p = (row * width + col) * 4
                val r = rgba[p].toInt() and 0xff
                val g = rgba[p + 1].toInt() and 0xff
                val b = rgba[p + 2].toInt() and 0xff
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                output[yIndex++] = y.coerceIn(0, 255).toByte()
                if (row % 2 == 0 && col % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    if (semiPlanar) {
                        val uv = ySize + (row / 2) * width + col
                        output[uv] = u.coerceIn(0, 255).toByte()
                        output[uv + 1] = v.coerceIn(0, 255).toByte()
                    } else {
                        output[uIndex++] = u.coerceIn(0, 255).toByte()
                        output[vIndex++] = v.coerceIn(0, 255).toByte()
                    }
                }
            }
        }
        return output
    }
}
