package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Base64
import android.util.Log
import com.example.data.FirebaseBootstrap
import com.example.data.UserProfile
import com.example.data.VoiceParticipant
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt

/**
 * Real-time crystal-clear multi-speaker group voice engine.
 * - Uses VOICE_COMMUNICATION source + hardware AcousticEchoCanceler, NoiseSuppressor, and AutomaticGainControl.
 * - Compresses 16kHz 16-bit mono PCM frames 4:1 via IMA-ADPCM (~8 KB/s) over Firebase Realtime Database.
 * - Supports live participant presence, mic mute/unmute, speakerphone routing, and HD AAC-LC voice notes.
 */
class GroupVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val rtdb = FirebaseBootstrap.rtdb
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeGroupId = MutableStateFlow<String?>(null)
    val activeGroupId: StateFlow<String?> = _activeGroupId.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isCameraOn = MutableStateFlow(false)
    val isCameraOn: StateFlow<Boolean> = _isCameraOn.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _localSpeakingLevel = MutableStateFlow(0f)
    val localSpeakingLevel: StateFlow<Float> = _localSpeakingLevel.asStateFlow()

    private val _participants = MutableStateFlow<List<VoiceParticipant>>(emptyList())
    val participants: StateFlow<List<VoiceParticipant>> = _participants.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    fun clearVoiceError() {
        _voiceError.value = null
    }

    private var captureJob: Job? = null
    private var membersRef: DatabaseReference? = null
    private var membersListener: ValueEventListener? = null
    private var audioRef: DatabaseReference? = null
    private var audioListener: ChildEventListener? = null
    private var myMemberRef: DatabaseReference? = null
    private var myAudioRef: DatabaseReference? = null

    private val remoteTracks = ConcurrentHashMap<String, AudioTrack>()
    private val remoteLastSeq = ConcurrentHashMap<String, Long>()
    private val remoteDecoderStates = ConcurrentHashMap<String, ImaAdpcm.State>()

    private var currentUid: String = ""
    private var currentUser: UserProfile = UserProfile()

    // Voice note recorder
    private var voiceNoteRecorder: MediaRecorder? = null
    private var voiceNoteFile: File? = null
    private var voiceNoteStartMillis: Long = 0L

    @SuppressLint("MissingPermission")
    fun joinVoiceRoom(groupId: String, uid: String, user: UserProfile) {
        if (_activeGroupId.value == groupId) return
        leaveVoiceRoom()

        currentUid = uid
        currentUser = user
        _voiceError.value = null
        _activeGroupId.value = groupId
        _isMuted.value = false
        _isSpeakerOn.value = true

        configureCommunicationAudio(speakerOn = true)

        val roomBase = rtdb.getReference("voice_rooms").child(groupId)
        val mRef = roomBase.child("members")
        val aRef = roomBase.child("audio")
        membersRef = mRef
        audioRef = aRef

        val selfMember = mRef.child(uid)
        val selfAudio = aRef.child(uid)
        myMemberRef = selfMember
        myAudioRef = selfAudio

        selfMember.onDisconnect().removeValue()
        selfAudio.onDisconnect().removeValue()

        pushMemberPresence(speakingLevel = 0f)

        val mListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val memberUid = child.key ?: return@mapNotNull null
                    VoiceParticipant(
                        uid = memberUid,
                        fullName = child.child("fullName").getValue(String::class.java).orEmpty(),
                        username = child.child("username").getValue(String::class.java).orEmpty(),
                        avatarUrl = child.child("avatarUrl").getValue(String::class.java).orEmpty(),
                        isMuted = child.child("isMuted").getValue(Boolean::class.java) ?: false,
                        isCameraOn = child.child("isCameraOn").getValue(Boolean::class.java) ?: false,
                        speakingLevel = (child.child("speakingLevel").getValue(Double::class.java) ?: 0.0).toFloat()
                    )
                }
                _participants.value = list
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Members listener cancelled: ${error.message}")
                _voiceError.value = "Voice room sync error: ${error.message}"
            }
        }
        membersListener = mListener
        mRef.addValueEventListener(mListener)

        val aListener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                handleIncomingAudio(snapshot)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                handleIncomingAudio(snapshot)
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val speakerUid = snapshot.key ?: return
                releaseRemoteTrack(speakerUid)
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Audio listener cancelled: ${error.message}")
                _voiceError.value = "Voice audio stream error: ${error.message}"
            }
        }
        audioListener = aListener
        aRef.addChildEventListener(aListener)

        startCaptureLoop(uid, selfAudio)
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        if (next) _localSpeakingLevel.value = 0f
        pushMemberPresence(speakingLevel = 0f)
    }

    fun setCameraEnabled(enabled: Boolean) {
        if (_isCameraOn.value == enabled) return
        _isCameraOn.value = enabled
        pushMemberPresence(speakingLevel = _localSpeakingLevel.value)
    }

    fun toggleCamera() {
        setCameraEnabled(!_isCameraOn.value)
    }

    fun toggleSpeakerphone() {
        val next = !_isSpeakerOn.value
        _isSpeakerOn.value = next
        configureCommunicationAudio(speakerOn = next)
    }

    fun leaveVoiceRoom() {
        captureJob?.cancel()
        captureJob = null
        _localSpeakingLevel.value = 0f
        _isCameraOn.value = false

        membersListener?.let { listener -> membersRef?.removeEventListener(listener) }
        audioListener?.let { listener -> audioRef?.removeEventListener(listener) }
        membersListener = null
        audioListener = null

        myMemberRef?.removeValue()
        myAudioRef?.removeValue()
        myMemberRef = null
        myAudioRef = null
        membersRef = null
        audioRef = null

        remoteTracks.keys.toList().forEach { releaseRemoteTrack(it) }
        remoteLastSeq.clear()
        remoteDecoderStates.clear()

        _participants.value = emptyList()
        _activeGroupId.value = null
        resetAudioMode()
    }

    @SuppressLint("MissingPermission")
    private fun startCaptureLoop(uid: String, selfAudioRef: DatabaseReference) {
        captureJob = engineScope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(FRAME_SAMPLES * 4)

            var recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                Log.e(TAG, "AudioRecord failed to initialize")
                _voiceError.value = "Microphone capture could not start. Check audio permissions."
                return@launch
            }

            val aec = runCatching {
                if (AcousticEchoCanceler.isAvailable()) {
                    AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                } else null
            }.getOrNull()
            val ns = runCatching {
                if (NoiseSuppressor.isAvailable()) {
                    NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                } else null
            }.getOrNull()
            val agc = runCatching {
                if (AutomaticGainControl.isAvailable()) {
                    AutomaticGainControl.create(recorder.audioSessionId)?.apply { enabled = true }
                } else null
            }.getOrNull()

            val pcmBuffer = ShortArray(FRAME_SAMPLES)
            val encoderState = ImaAdpcm.State()
            var seq = 0L
            var lastLevelPush = 0L

            try {
                recorder.startRecording()
                while (isActive && _activeGroupId.value != null) {
                    val read = recorder.read(pcmBuffer, 0, FRAME_SAMPLES)
                    if (read <= 0) continue

                    if (_isMuted.value) {
                        _localSpeakingLevel.value = 0f
                        continue
                    }

                    val rms = computeNormalizedRms(pcmBuffer, read)
                    _localSpeakingLevel.value = rms

                    val now = System.currentTimeMillis()
                    if (now - lastLevelPush > 280L) {
                        lastLevelPush = now
                        pushMemberPresence(speakingLevel = rms)
                    }

                    // Light noise gate to avoid flooding RTDB with dead silence
                    if (rms < 0.006f) continue

                    val encoded = ImaAdpcm.encode(pcmBuffer, read, encoderState)
                    val b64 = Base64.encodeToString(encoded, Base64.NO_WRAP)
                    seq += 1L
                    selfAudioRef.setValue(
                        mapOf(
                            "uid" to uid,
                            "seq" to seq,
                            "ts" to ServerValue.TIMESTAMP,
                            "pcm" to b64
                        )
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Capture loop stopped", e)
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                runCatching { agc?.release() }
            }
        }
    }

    private fun handleIncomingAudio(snapshot: DataSnapshot) {
        val speakerUid = snapshot.key ?: return
        if (speakerUid == currentUid) return
        val seq = snapshot.child("seq").getValue(Long::class.java) ?: return
        val last = remoteLastSeq[speakerUid] ?: -1L
        if (seq <= last) return
        remoteLastSeq[speakerUid] = seq

        val b64 = snapshot.child("pcm").getValue(String::class.java) ?: return
        val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull() ?: return
        if (bytes.size <= 4) return

        val state = remoteDecoderStates.getOrPut(speakerUid) { ImaAdpcm.State() }
        val pcm = ImaAdpcm.decode(bytes, state)
        if (pcm.isEmpty()) return

        val track = getOrCreateRemoteTrack(speakerUid)
        runCatching {
            track.write(pcm, 0, pcm.size)
        }
    }

    private fun getOrCreateRemoteTrack(speakerUid: String): AudioTrack {
        return remoteTracks.getOrPut(speakerUid) {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(FRAME_SAMPLES * 4)

            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply { play() }
        }
    }

    private fun releaseRemoteTrack(speakerUid: String) {
        remoteLastSeq.remove(speakerUid)
        remoteDecoderStates.remove(speakerUid)
        remoteTracks.remove(speakerUid)?.let { track ->
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun pushMemberPresence(speakingLevel: Float) {
        val ref = myMemberRef ?: return
        ref.setValue(
            mapOf(
                "fullName" to currentUser.fullName.ifBlank { currentUser.username.ifBlank { "Vesper Member" } },
                "username" to currentUser.username.ifBlank { "member" },
                "avatarUrl" to currentUser.resolvedAvatarRef,
                "isMuted" to _isMuted.value,
                "isCameraOn" to _isCameraOn.value,
                "speakingLevel" to speakingLevel.toDouble()
            )
        ).addOnFailureListener { err ->
            Log.w(TAG, "Presence update failed: ${err.message}")
        }
    }

    private fun configureCommunicationAudio(speakerOn: Boolean) {
        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = speakerOn
        }
    }

    private fun resetAudioMode() {
        runCatching {
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = AudioManager.MODE_NORMAL
        }
    }

    private fun computeNormalizedRms(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i] / 32768.0
            sumSq += s * s
        }
        val rms = sqrt(sumSq / count).toFloat()
        return (rms * 5.5f).coerceIn(0f, 1f)
    }

    // HD AAC-LC Voice Note Recording for Group Chat
    fun startVoiceNoteRecording(): Boolean {
        stopVoiceNoteRecording(discard = true)
        return try {
            val file = File(appContext.cacheDir, "vesper_voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            voiceNoteRecorder = recorder
            voiceNoteFile = file
            voiceNoteStartMillis = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice note", e)
            stopVoiceNoteRecording(discard = true)
            false
        }
    }

    fun stopVoiceNoteRecording(discard: Boolean = false): Pair<File, Int>? {
        val recorder = voiceNoteRecorder ?: return null
        val file = voiceNoteFile
        voiceNoteRecorder = null
        voiceNoteFile = null

        val durationSec = ((System.currentTimeMillis() - voiceNoteStartMillis) / 1000L)
            .toInt()
            .coerceAtLeast(1)

        runCatching { recorder.stop() }
        runCatching { recorder.release() }

        if (discard || file == null || !file.exists() || file.length() < 512L) {
            file?.delete()
            return null
        }
        return file to durationSec
    }

    fun release() {
        leaveVoiceRoom()
        stopVoiceNoteRecording(discard = true)
    }

    companion object {
        private const val TAG = "GroupVoiceEngine"
        private const val SAMPLE_RATE = 16000
        private const val FRAME_SAMPLES = 1920 // 120ms per frame
    }
}

/**
 * Lightweight 4:1 IMA-ADPCM codec for crystal-clear speech over low bandwidth.
 */
private object ImaAdpcm {
    data class State(var predictor: Int = 0, var index: Int = 0)

    private val INDEX_TABLE = intArrayOf(
        -1, -1, -1, -1, 2, 4, 6, 8,
        -1, -1, -1, -1, 2, 4, 6, 8
    )

    private val STEP_TABLE = intArrayOf(
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17,
        19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
        50, 55, 60, 66, 73, 80, 88, 97, 107, 118,
        130, 143, 157, 173, 190, 209, 230, 253, 279, 307,
        337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
        876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358,
        5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
        15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
    )

    fun encode(pcm: ShortArray, count: Int, state: State): ByteArray {
        val outSize = 4 + (count + 1) / 2
        val out = ByteArray(outSize)
        // Header: predictor (16-bit LE), index, reserved
        val pred = state.predictor
        out[0] = (pred and 0xFF).toByte()
        out[1] = ((pred shr 8) and 0xFF).toByte()
        out[2] = state.index.toByte()
        out[3] = (count and 0xFF).toByte()

        var outPos = 4
        var highNibble = false
        var currentByte = 0

        for (i in 0 until count) {
            val nibble = encodeSample(pcm[i].toInt(), state)
            if (!highNibble) {
                currentByte = nibble and 0x0F
                highNibble = true
            } else {
                currentByte = currentByte or ((nibble and 0x0F) shl 4)
                out[outPos++] = currentByte.toByte()
                highNibble = false
            }
        }
        if (highNibble && outPos < out.size) {
            out[outPos] = currentByte.toByte()
        }
        return out
    }

    fun decode(data: ByteArray, state: State): ShortArray {
        if (data.size <= 4) return ShortArray(0)
        val predLow = data[0].toInt() and 0xFF
        val predHigh = data[1].toInt()
        state.predictor = ((predHigh shl 8) or predLow).toShort().toInt()
        state.index = (data[2].toInt() and 0xFF).coerceIn(0, 88)

        val nibbleBytes = data.size - 4
        val pcm = ShortArray(nibbleBytes * 2)
        var outIdx = 0
        for (i in 4 until data.size) {
            val b = data[i].toInt() and 0xFF
            pcm[outIdx++] = decodeSample(b and 0x0F, state).toShort()
            pcm[outIdx++] = decodeSample((b shr 4) and 0x0F, state).toShort()
        }
        return pcm
    }

    private fun encodeSample(sample: Int, state: State): Int {
        var diff = sample - state.predictor
        var nibble = 0
        if (diff < 0) {
            nibble = 8
            diff = -diff
        }
        var step = STEP_TABLE[state.index]
        var vpdiff = step shr 3
        if (diff >= step) {
            nibble = nibble or 4
            diff -= step
            vpdiff += step
        }
        step = step shr 1
        if (diff >= step) {
            nibble = nibble or 2
            diff -= step
            vpdiff += step
        }
        step = step shr 1
        if (diff >= step) {
            nibble = nibble or 1
            vpdiff += step
        }
        if ((nibble and 8) != 0) {
            state.predictor -= vpdiff
        } else {
            state.predictor += vpdiff
        }
        state.predictor = state.predictor.coerceIn(-32768, 32767)
        state.index = (state.index + INDEX_TABLE[nibble]).coerceIn(0, 88)
        return nibble
    }

    private fun decodeSample(nibble: Int, state: State): Int {
        val step = STEP_TABLE[state.index]
        var vpdiff = step shr 3
        if ((nibble and 4) != 0) vpdiff += step
        if ((nibble and 2) != 0) vpdiff += (step shr 1)
        if ((nibble and 1) != 0) vpdiff += (step shr 2)
        if ((nibble and 8) != 0) {
            state.predictor -= vpdiff
        } else {
            state.predictor += vpdiff
        }
        state.predictor = state.predictor.coerceIn(-32768, 32767)
        state.index = (state.index + INDEX_TABLE[nibble]).coerceIn(0, 88)
        return state.predictor
    }
}
