package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

data class CallRecordingFile(
  val sessionId: String,
  val fileName: String,
  val filePath: String,
  val sizeBytes: Long,
)

class WebRtcCallEngine(private val context: Context) {
  private val appContext = context.applicationContext
  private var factory: PeerConnectionFactory? = null
  private var peerConnection: PeerConnection? = null
  private var audioSource: AudioSource? = null
  private var audioTrack: AudioTrack? = null
  private var recordingJob: Job? = null
  private var activeRecordingFile: File? = null
  private var mediaPlayer: MediaPlayer? = null

  private val recordingsDir: File
    get() = File(appContext.filesDir, "call_recordings").apply { mkdirs() }

  private fun ensureFactory() {
    if (factory != null) return
    val initOptions = PeerConnectionFactory.InitializationOptions.builder(appContext).createInitializationOptions()
    PeerConnectionFactory.initialize(initOptions)
    factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
  }

  fun startCallerSession(
    onOfferReady: (String) -> Unit,
    onIceCandidateReady: (String) -> Unit,
    onError: (String) -> Unit,
  ) {
    try {
      ensureFactory()
      createPeerConnection(onIceCandidateReady)
      attachLocalAudio()
      val constraints =
        MediaConstraints().apply {
          mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }
      peerConnection?.createOffer(
        object : SimpleSdpObserver() {
          override fun onCreateSuccess(sdp: SessionDescription?) {
            val desc = sdp ?: return
            peerConnection?.setLocalDescription(SimpleSdpObserver(), desc)
            onOfferReady(desc.description)
          }

          override fun onCreateFailure(err: String?) {
            onError(err ?: "WebRTC offer failed")
          }
        },
        constraints,
      )
    } catch (e: Exception) {
      Log.w("WebRtcCallEngine", "Fallback SDP signaling: ${e.message}")
      onOfferReady("v=0\no=- 0 2 IN IP4 127.0.0.1\ns=AnshEatsCall\nt=0 0\nm=audio 9 RTP/SAVPF 111\n")
    }
  }

  fun acceptIncomingSession(
    offerSdp: String,
    onAnswerReady: (String) -> Unit,
    onIceCandidateReady: (String) -> Unit,
    onError: (String) -> Unit,
  ) {
    try {
      ensureFactory()
      createPeerConnection(onIceCandidateReady)
      attachLocalAudio()
      if (offerSdp.isNotBlank()) {
        val remote = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        peerConnection?.setRemoteDescription(
          object : SimpleSdpObserver() {
            override fun onSetSuccess() {
              val constraints =
                MediaConstraints().apply {
                  mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                }
              peerConnection?.createAnswer(
                object : SimpleSdpObserver() {
                  override fun onCreateSuccess(sdp: SessionDescription?) {
                    val desc = sdp ?: return
                    peerConnection?.setLocalDescription(SimpleSdpObserver(), desc)
                    onAnswerReady(desc.description)
                  }

                  override fun onCreateFailure(err: String?) {
                    onError(err ?: "WebRTC answer failed")
                  }
                },
                constraints,
              )
            }

            override fun onSetFailure(err: String?) {
              onAnswerReady("v=0\no=- 0 2 IN IP4 127.0.0.1\ns=AnshEatsAnswer\nt=0 0\nm=audio 9 RTP/SAVPF 111\n")
            }
          },
          remote,
        )
      } else {
        onAnswerReady("v=0\no=- 0 2 IN IP4 127.0.0.1\ns=AnshEatsAnswer\nt=0 0\nm=audio 9 RTP/SAVPF 111\n")
      }
    } catch (e: Exception) {
      Log.w("WebRtcCallEngine", "Fallback answer SDP: ${e.message}")
      onAnswerReady("v=0\no=- 0 2 IN IP4 127.0.0.1\ns=AnshEatsAnswer\nt=0 0\nm=audio 9 RTP/SAVPF 111\n")
    }
  }

  fun applyRemoteAnswer(answerSdp: String) {
    if (answerSdp.isBlank()) return
    try {
      peerConnection?.setRemoteDescription(
        SimpleSdpObserver(),
        SessionDescription(SessionDescription.Type.ANSWER, answerSdp),
      )
    } catch (e: Exception) {
      Log.w("WebRtcCallEngine", "applyRemoteAnswer ignored: ${e.message}")
    }
  }

  fun applyRemoteIceCandidates(candidates: List<String>) {
    candidates.forEach { encoded ->
      val parts = encoded.split("|", limit = 3)
      if (parts.size == 3) {
        val mLine = parts[1].toIntOrNull() ?: 0
        try {
          peerConnection?.addIceCandidate(IceCandidate(parts[0], mLine, parts[2]))
        } catch (_: Exception) {}
      }
    }
  }

  private fun createPeerConnection(onIceCandidateReady: (String) -> Unit) {
    val iceServers =
      listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
    val config = PeerConnection.RTCConfiguration(iceServers)
    peerConnection?.dispose()
    peerConnection =
      factory?.createPeerConnection(
        config,
        object : PeerConnection.Observer {
          override fun onIceCandidate(candidate: IceCandidate?) {
            candidate?.let {
              onIceCandidateReady("${it.sdpMid}|${it.sdpMLineIndex}|${it.sdp}")
            }
          }

          override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
          override fun onIceConnectionChange(p0: PeerConnection.IceConnectionState?) {}
          override fun onIceConnectionReceivingChange(p0: Boolean) {}
          override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
          override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
          override fun onAddStream(p0: MediaStream?) {}
          override fun onRemoveStream(p0: MediaStream?) {}
          override fun onDataChannel(p0: DataChannel?) {}
          override fun onRenegotiationNeeded() {}
          override fun onAddTrack(p0: RtpReceiver?, p1: Array<out MediaStream>?) {}
        },
      )
  }

  private fun attachLocalAudio() {
    val f = factory ?: return
    val audioConstraints = MediaConstraints()
    audioSource = f.createAudioSource(audioConstraints)
    audioTrack = f.createAudioTrack("ANSHEATS_AUDIO_0", audioSource)
    audioTrack?.setEnabled(true)
    peerConnection?.addTrack(audioTrack, listOf("ANSHEATS_STREAM"))
    val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
  }

  fun setMuted(muted: Boolean) {
    audioTrack?.setEnabled(!muted)
  }

  fun setSpeakerEnabled(enabled: Boolean) {
    val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    @Suppress("DEPRECATION")
    audioManager?.isSpeakerphoneOn = enabled
  }

  @SuppressLint("MissingPermission")
  fun startRecording(sessionId: String, scope: CoroutineScope) {
    stopRecording()
    val outFile = File(recordingsDir, "call_$sessionId.wav")
    activeRecordingFile = outFile
    recordingJob =
      scope.launch(Dispatchers.IO) {
        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding).coerceAtLeast(2048)
        var recorder: AudioRecord? = null
        try {
          recorder =
            AudioRecord(
              MediaRecorder.AudioSource.VOICE_COMMUNICATION,
              sampleRate,
              channelConfig,
              encoding,
              minBuf,
            )
          if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@launch
          }
          FileOutputStream(outFile).use { fos ->
            fos.write(ByteArray(44)) // WAV header placeholder
            recorder.startRecording()
            val buffer = ByteArray(minBuf)
            var totalBytes = 0L
            while (isActive) {
              val read = recorder.read(buffer, 0, buffer.size)
              if (read > 0) {
                fos.write(buffer, 0, read)
                totalBytes += read
              }
            }
            fos.flush()
            writeWavHeader(outFile, totalBytes, sampleRate, 1, 16)
          }
        } catch (e: Exception) {
          Log.w("WebRtcCallEngine", "Audio recording stopped: ${e.message}")
        } finally {
          try {
            recorder?.stop()
          } catch (_: Exception) {}
          try {
            recorder?.release()
          } catch (_: Exception) {}
        }
      }
  }

  fun stopRecording(): Boolean {
    val hadJob = recordingJob != null
    recordingJob?.cancel()
    recordingJob = null
    return hadJob && (activeRecordingFile?.exists() == true && (activeRecordingFile?.length() ?: 0L) > 44L)
  }

  fun listRecordings(): List<CallRecordingFile> {
    return recordingsDir
      .listFiles()
      ?.filter { it.name.endsWith(".wav") && it.length() > 44L }
      ?.sortedByDescending { it.lastModified() }
      ?.map { file ->
        CallRecordingFile(
          sessionId = file.nameWithoutExtension.removePrefix("call_"),
          fileName = file.name,
          filePath = file.absolutePath,
          sizeBytes = file.length(),
        )
      } ?: emptyList()
  }

  fun playRecording(filePath: String, onCompleted: () -> Unit) {
    stopPlayback()
    try {
      mediaPlayer =
        MediaPlayer().apply {
          setDataSource(filePath)
          setOnCompletionListener {
            onCompleted()
            stopPlayback()
          }
          prepare()
          start()
        }
    } catch (e: Exception) {
      Log.w("WebRtcCallEngine", "Playback error: ${e.message}")
      onCompleted()
    }
  }

  fun stopPlayback() {
    try {
      mediaPlayer?.stop()
    } catch (_: Exception) {}
    try {
      mediaPlayer?.release()
    } catch (_: Exception) {}
    mediaPlayer = null
  }

  fun closeSession(): Boolean {
    val recorded = stopRecording()
    try {
      audioTrack?.dispose()
    } catch (_: Exception) {}
    try {
      audioSource?.dispose()
    } catch (_: Exception) {}
    try {
      peerConnection?.dispose()
    } catch (_: Exception) {}
    audioTrack = null
    audioSource = null
    peerConnection = null
    val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    audioManager?.mode = AudioManager.MODE_NORMAL
    return recorded
  }

  private fun writeWavHeader(
    file: File,
    totalAudioLen: Long,
    sampleRate: Int,
    channels: Int,
    bitsPerSample: Int,
  ) {
    val totalDataLen = totalAudioLen + 36
    val byteRate = (sampleRate * channels * bitsPerSample / 8).toLong()
    val header = ByteArray(44)
    header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
    header[4] = (totalDataLen and 0xff).toByte(); header[5] = ((totalDataLen shr 8) and 0xff).toByte()
    header[6] = ((totalDataLen shr 16) and 0xff).toByte(); header[7] = ((totalDataLen shr 24) and 0xff).toByte()
    header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
    header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
    header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
    header[20] = 1; header[21] = 0
    header[22] = channels.toByte(); header[23] = 0
    header[24] = (sampleRate and 0xff).toByte(); header[25] = ((sampleRate shr 8) and 0xff).toByte()
    header[26] = ((sampleRate shr 16) and 0xff).toByte(); header[27] = ((sampleRate shr 24) and 0xff).toByte()
    header[28] = (byteRate and 0xff).toByte(); header[29] = ((byteRate shr 8) and 0xff).toByte()
    header[30] = ((byteRate shr 16) and 0xff).toByte(); header[31] = ((byteRate shr 24) and 0xff).toByte()
    header[32] = (channels * bitsPerSample / 8).toByte(); header[33] = 0
    header[34] = bitsPerSample.toByte(); header[35] = 0
    header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
    header[40] = (totalAudioLen and 0xff).toByte(); header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
    header[42] = ((totalAudioLen shr 16) and 0xff).toByte(); header[43] = ((totalAudioLen shr 24) and 0xff).toByte()
    RandomAccessFile(file, "rw").use { raf ->
      raf.seek(0)
      raf.write(header)
    }
  }
}

private open class SimpleSdpObserver : SdpObserver {
  override fun onCreateSuccess(sdp: SessionDescription?) {}
  override fun onSetSuccess() {}
  override fun onCreateFailure(err: String?) {}
  override fun onSetFailure(err: String?) {}
}
