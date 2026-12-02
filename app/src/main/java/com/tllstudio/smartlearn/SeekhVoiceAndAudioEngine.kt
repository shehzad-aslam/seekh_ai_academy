package com.tllstudio.smartlearn

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SeekhVoiceAndAudioEngine(
    private val context: Context,
    private val onMoodChanged: (BuddyMood) -> Unit,
    private val onWordSpokenByTts: (Int, Int) -> Unit = { _, _ -> },
    private val onSpeechRecognizedWords: (List<String>) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioExecutor = Executors.newFixedThreadPool(4)
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    var isSoundEnabled: Boolean = true
    var onTtsWordRangeListener: ((Int, Int) -> Unit)? = null
    var onTtsDoneListener: (() -> Unit)? = null
    var onRecognizedWordsListener: ((List<String>) -> Unit)? = null
    var onSpeechSessionResetListener: (() -> Unit)? = null
    var onVoiceRmsPulseListener: ((Float) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    tts?.language = Locale.US
                    tts?.setPitch(1.10f) // Warm, friendly AI tutor voice
                    tts?.setSpeechRate(0.93f) // Clear educational pacing
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onMoodChanged(BuddyMood.SPEAKING) }
                        }

                        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                            mainHandler.post {
                                onWordSpokenByTts(start, end)
                                onTtsWordRangeListener?.invoke(start, end)
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                onMoodChanged(BuddyMood.IDLE)
                                onTtsDoneListener?.invoke()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                onMoodChanged(BuddyMood.IDLE)
                                onTtsDoneListener?.invoke()
                            }
                        }
                    })
                }
            }
        } catch (_: Exception) {
        }
    }

    fun isCurrentlySpeaking(): Boolean = try { tts?.isSpeaking == true } catch (_: Exception) { false }

    fun speak(
        text: String,
        flushQueue: Boolean = true,
        utteranceId: String = "seekh_utt_${System.currentTimeMillis()}"
    ) {
        if (!isSoundEnabled) return
        val cleanText = text.replace("_", " ").trim()
        if (cleanText.isEmpty()) return
        onMoodChanged(BuddyMood.SPEAKING)
        if (isTtsReady && tts != null) {
            val params = Bundle()
            val queueMode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(cleanText, queueMode, params, utteranceId)
            val wordCount = cleanText.split(Regex("\\s+")).size.coerceAtLeast(1)
            val estMs = (wordCount * 380L).coerceIn(900L, 6800L)
            mainHandler.postDelayed({
                if (tts?.isSpeaking != true) {
                    onMoodChanged(BuddyMood.IDLE)
                }
            }, estMs)
        } else {
            playTapSound()
            val wordCount = cleanText.split(Regex("\\s+")).size.coerceAtLeast(1)
            val estMs = (wordCount * 350L).coerceIn(850L, 4500L)
            mainHandler.postDelayed({
                onMoodChanged(BuddyMood.IDLE)
            }, estMs)
        }
    }

    // Pronounce a single letter, phonics blend, or syllable with a gentle crystal tap chime
    fun speakPhoneticToken(token: String) {
        if (!isSoundEnabled) return
        playTapSound()
        val spoken = when (token.lowercase().trim()) {
            "s" -> "sss"
            "b" -> "buh"
            "m" -> "mmm"
            "p" -> "puh"
            "c" -> "kuh"
            "t" -> "tuh"
            "r" -> "rrr"
            "f" -> "fff"
            "d" -> "duh"
            "l" -> "lll"
            "n" -> "nnn"
            "g" -> "guh"
            "h" -> "huh"
            "k" -> "kuh"
            "w" -> "wuh"
            "sh" -> "shh"
            "ch" -> "chuh"
            "th" -> "thh"
            "fl" -> "fluh"
            "st" -> "stuh"
            "tr" -> "truh"
            "br" -> "bruh"
            "cl" -> "cluh"
            "gr" -> "gruh"
            else -> token.lowercase().trim()
        }
        speak(spoken, flushQueue = true, utteranceId = "phoneme_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        onMoodChanged(BuddyMood.IDLE)
    }

    // 1. Soft Crystal Marimba Tap Sound (Synthesized clean sine wave with exponential envelope)
    fun playTapSound() {
        if (!isSoundEnabled) return
        playSynthesizedNotes(listOf(NoteSpec(659.25, 65, 0.28f)))
    }

    // 2. Cheerful Ascending Major Arpeggio Chime (C5 -> E5 -> G5 -> C6)
    fun playSuccessChime() {
        if (!isSoundEnabled) return
        playSynthesizedNotes(
            listOf(
                NoteSpec(523.25, 70, 0.30f),
                NoteSpec(659.25, 70, 0.32f),
                NoteSpec(783.99, 75, 0.34f),
                NoteSpec(1046.50, 140, 0.36f)
            )
        )
    }

    // 3. Acoustic Balloon Pop + Sparkle Overtone
    fun playBalloonPopSound() {
        if (!isSoundEnabled) return
        audioExecutor.execute {
            try {
                val sampleRate = 24000
                val durationMs = 110
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / numSamples
                    // Pitch drops rapidly from 820 Hz to 170 Hz for realistic balloon pop, followed by high sparkle
                    val freq = if (progress < 0.45) {
                        820.0 - (650.0 * (progress / 0.45))
                    } else {
                        1174.66 // D6 sparkle
                    }
                    val env = exp(-4.5 * progress)
                    val sample = sin(2.0 * PI * freq * t) * env * 0.45
                    pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcmBuffer(pcm, sampleRate)
            } catch (_: Exception) {
            }
        }
    }

    // 4. Kid-Friendly Soft Double Woodblock Error Tone (Never harsh)
    fun playErrorTone() {
        if (!isSoundEnabled) return
        playSynthesizedNotes(
            listOf(
                NoteSpec(293.66, 85, 0.30f),
                NoteSpec(246.94, 125, 0.30f)
            )
        )
    }

    // 5. Celebration Clapping + Fanfare Chime
    fun playClappingSound() {
        if (!isSoundEnabled) return
        playSuccessChime()
        playAssetAudioSafe("sounds/clapping.mp3")
    }

    // 6. Safe Phoneme & SFX Playback (Maps character/index to musical chime + phoneme audio)
    fun playPhonemeSound(index: Int = 0) {
        if (!isSoundEnabled) return
        // If index is an ASCII character code (e.g. 'a'..'z' or 'A'..'Z'), pronounce the letter phonetically + play marimba note!
        if (index in 65..90 || index in 97..122) {
            val ch = index.toChar().lowercaseChar()
            val scaleFreqs = listOf(523.25, 587.33, 659.25, 698.46, 783.99, 880.00, 987.77, 1046.50)
            val freq = scaleFreqs[(ch - 'a').mod(scaleFreqs.size)]
            playSynthesizedNotes(listOf(NoteSpec(freq, 75, 0.30f)))
            return
        }
        val safeIdx = index.mod(36).coerceAtLeast(0)
        playTapSound()
        playAssetAudioSafe("phonemes/$safeIdx.ogg")
    }

    // 7. Musical Island & Coloring Studio Polyphonic Synthesized Instruments
    fun playPianoNote(freqHz: Double) {
        if (!isSoundEnabled) return
        audioExecutor.execute {
            try {
                val sampleRate = 24000
                val durationMs = 420
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val attack = (i.toDouble() / (sampleRate * 0.008)).coerceAtMost(1.0)
                    val decay = exp(-4.8 * (i.toDouble() / count))
                    val wave = 0.62 * sin(2.0 * PI * freqHz * t) +
                        0.26 * sin(4.0 * PI * freqHz * t) +
                        0.12 * sin(6.0 * PI * freqHz * t)
                    val sample = wave * attack * decay * 0.42
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcmBuffer(pcm, sampleRate)
            } catch (_: Exception) {
            }
        }
    }

    fun playXylophoneNote(freqHz: Double) {
        if (!isSoundEnabled) return
        audioExecutor.execute {
            try {
                val sampleRate = 24000
                val durationMs = 300
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val attack = (i.toDouble() / (sampleRate * 0.004)).coerceAtMost(1.0)
                    val decay = exp(-6.8 * (i.toDouble() / count))
                    val wave = 0.72 * sin(2.0 * PI * freqHz * t) +
                        0.28 * sin(2.0 * PI * freqHz * 3.0 * t) * exp(-10.0 * (i.toDouble() / count))
                    val sample = wave * attack * decay * 0.44
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcmBuffer(pcm, sampleRate)
            } catch (_: Exception) {
            }
        }
    }

    fun playDrumSound(drumType: String) {
        if (!isSoundEnabled) return
        audioExecutor.execute {
            try {
                val sampleRate = 24000
                val rng = java.util.Random(System.nanoTime())
                val durationMs = when (drumType) {
                    "CYMBAL" -> 340
                    "KICK" -> 210
                    "SNARE" -> 170
                    "HIHAT" -> 95
                    else -> 190
                }
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val p = i.toDouble() / count
                    val sample = when (drumType) {
                        "KICK" -> {
                            val freq = 165.0 * exp(-7.5 * p) + 42.0
                            sin(2.0 * PI * freq * t) * exp(-5.2 * p) * 0.65
                        }
                        "SNARE" -> {
                            val tone = sin(2.0 * PI * (195.0 - 55.0 * p) * t) * exp(-8.0 * p) * 0.45
                            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-7.0 * p) * 0.40
                            (tone + noise) * 0.65
                        }
                        "HIHAT" -> {
                            val noise = (rng.nextDouble() * 2.0 - 1.0)
                            val shimmer = sin(2.0 * PI * 6400.0 * t) * 0.35 + noise * 0.65
                            shimmer * exp(-12.0 * p) * 0.38
                        }
                        "TOM_HIGH" -> {
                            val freq = 240.0 * exp(-3.0 * p) + 125.0
                            sin(2.0 * PI * freq * t) * exp(-5.5 * p) * 0.55
                        }
                        "TOM_LOW" -> {
                            val freq = 155.0 * exp(-2.8 * p) + 80.0
                            sin(2.0 * PI * freq * t) * exp(-5.2 * p) * 0.58
                        }
                        else -> { // CYMBAL
                            val noise = (rng.nextDouble() * 2.0 - 1.0)
                            val metal = sin(2.0 * PI * 3210.0 * t) * 0.25 + sin(2.0 * PI * 5180.0 * t) * 0.25 + noise * 0.5
                            metal * exp(-4.8 * p) * 0.38
                        }
                    }
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcmBuffer(pcm, sampleRate)
            } catch (_: Exception) {
            }
        }
    }

    fun playPaintSplashSound() {
        if (!isSoundEnabled) return
        playSynthesizedNotes(
            listOf(
                NoteSpec(440.0, 42, 0.25f),
                NoteSpec(698.46, 55, 0.28f)
            )
        )
    }

    fun playSparkleChime() {
        if (!isSoundEnabled) return
        playSynthesizedNotes(
            listOf(
                NoteSpec(880.0, 50, 0.24f),
                NoteSpec(1174.66, 55, 0.26f),
                NoteSpec(1396.91, 75, 0.28f)
            )
        )
    }

    fun playOceanWaveSound() {
        if (!isSoundEnabled) return
        audioExecutor.execute {
            try {
                val sampleRate = 24000
                val durationMs = 680
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                val rng = java.util.Random(42L)
                var smooth = 0.0
                for (i in 0 until count) {
                    val p = i.toDouble() / count
                    val env = sin(PI * p) // Smooth swell in and out like ocean surf
                    val raw = rng.nextDouble() * 2.0 - 1.0
                    smooth = smooth * 0.86 + raw * 0.14 // Low-pass warm surf filter
                    val sample = smooth * env * 0.55
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcmBuffer(pcm, sampleRate)
            } catch (_: Exception) {
            }
        }
    }

    private data class NoteSpec(val freqHz: Double, val durationMs: Int, val amplitude: Float)

    private fun playSynthesizedNotes(notes: List<NoteSpec>) {
        audioExecutor.execute {
            try {
                val sampleRate = 24000
                val totalMs = notes.sumOf { it.durationMs }
                val totalSamples = (sampleRate * totalMs) / 1000
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                for (note in notes) {
                    val count = (sampleRate * note.durationMs) / 1000
                    for (i in 0 until count) {
                        if (cursor + i >= totalSamples) break
                        val t = i.toDouble() / sampleRate
                        val attack = (i.toDouble() / (sampleRate * 0.006)).coerceAtMost(1.0)
                        val decay = exp(-4.2 * (i.toDouble() / count))
                        val wave = sin(2.0 * PI * note.freqHz * t) + 0.25 * sin(4.0 * PI * note.freqHz * t)
                        val sample = wave * attack * decay * note.amplitude
                        pcm[cursor + i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    cursor += count
                }
                playPcmBuffer(pcm, sampleRate)
            } catch (_: Exception) {
            }
        }
    }

    private fun playPcmBuffer(pcm: ShortArray, sampleRate: Int) {
        try {
            val byteCount = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteCount.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size * 1000L) / sampleRate) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Exception) {
        }
    }

    private fun playAssetAudioSafe(assetPath: String) {
        try {
            mediaPlayer?.release()
            mediaPlayer = null
            val mp = MediaPlayer()
            try {
                // First try direct uncompressed file descriptor
                val afd = context.assets.openFd(assetPath)
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            } catch (_: Exception) {
                // Fallback for compressed assets: stream to cache file and play from file path
                val safeName = assetPath.replace("/", "_")
                val cachedFile = File(context.cacheDir, safeName)
                if (!cachedFile.exists() || cachedFile.length() == 0L) {
                    context.assets.open(assetPath).use { input ->
                        FileOutputStream(cachedFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                mp.setDataSource(cachedFile.absolutePath)
            }
            mp.setOnCompletionListener { player ->
                try {
                    player.release()
                } catch (_: Exception) {
                }
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
        } catch (_: Exception) {
        }
    }

    fun startVoiceListening(onFallbackTick: () -> Unit) {
        stopSpeaking()
        playTapSound()
        isListening = true
        onMoodChanged(BuddyMood.LISTENING)
        mainHandler.post {
            try {
                if (SpeechRecognizer.isRecognitionAvailable(context)) {
                    if (speechRecognizer == null) {
                        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                    }
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    }
                    speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            onMoodChanged(BuddyMood.LISTENING)
                            onSpeechSessionResetListener?.invoke()
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {
                            if (isListening && rmsdB > 2.0f) {
                                onVoiceRmsPulseListener?.invoke(rmsdB)
                            }
                        }
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {}
                        override fun onError(error: Int) {
                            if (isListening) {
                                onSpeechSessionResetListener?.invoke()
                                mainHandler.postDelayed({
                                    if (isListening) {
                                        try { speechRecognizer?.startListening(intent) } catch (_: Exception) {}
                                    }
                                }, 180L)
                            }
                        }
                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                val words = matches.first().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
                                onSpeechRecognizedWords(words)
                                onRecognizedWordsListener?.invoke(words)
                            }
                            onSpeechSessionResetListener?.invoke()
                            if (isListening) {
                                mainHandler.postDelayed({
                                    if (isListening) {
                                        try { speechRecognizer?.startListening(intent) } catch (_: Exception) {}
                                    }
                                }, 140L)
                            }
                        }
                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                val words = matches.first().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
                                onSpeechRecognizedWords(words)
                                onRecognizedWordsListener?.invoke(words)
                            }
                        }
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                    onSpeechSessionResetListener?.invoke()
                    speechRecognizer?.startListening(intent)
                } else {
                    onFallbackTick()
                }
            } catch (_: Exception) {
                onFallbackTick()
            }
        }
    }

    fun stopVoiceListening() {
        isListening = false
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        onMoodChanged(BuddyMood.IDLE)
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
            mediaPlayer?.release()
            speechRecognizer?.destroy()
            audioExecutor.shutdownNow()
        } catch (_: Exception) {
        }
    }
}
