package cn.portrait.guide

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.widget.Button
import android.widget.Toast
import java.util.Locale

internal class SpokenGuide(private val context: Context, private val button: Button) {
    private var engine: TextToSpeech? = null
    private var active: Boolean = false
    private var candidate: String = ""
    private var spoken: String = ""
    private var since: Long = 0L
    private var last: Long = 0L

    init {
        button.setOnClickListener {
            if (engine != null) close() else enable()
        }
    }

    private fun enable() {
        button.isEnabled = false
        engine = TextToSpeech(context) { status ->
            val speech: TextToSpeech = engine ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                fail("系统语音引擎启动失败")
                return@TextToSpeech
            }
            val voice: Voice? = speech.voices?.firstOrNull {
                it.locale.language == Locale.CHINESE.language && it.locale.country == "CN" &&
                    !it.isNetworkConnectionRequired && !it.features.contains("notInstalled")
            }
            if (voice == null) {
                close()
                AlertDialog.Builder(context).setTitle("缺少离线普通话语音")
                    .setMessage("请在系统语音数据中安装中文（中国大陆），返回后再点语音。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("管理语音数据") { _, _ ->
                        try {
                            context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
                        } catch (error: ActivityNotFoundException) {
                            fail("系统未提供语音数据管理入口，请检查文字转语音设置")
                        }
                    }.show()
            } else if (speech.setVoice(voice) != TextToSpeech.SUCCESS) {
                fail("系统未能加载普通话语音")
            } else {
                speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String) {
                        Log.d("SpokenGuide", "event=speech_started")
                    }

                    override fun onDone(utteranceId: String) {
                        Log.d("SpokenGuide", "event=speech_completed")
                    }

                    @Deprecated("系统旧版语音错误回调")
                    override fun onError(utteranceId: String) {
                        onError(utteranceId, TextToSpeech.ERROR)
                    }

                    override fun onError(utteranceId: String, errorCode: Int) {
                        button.post {
                            if (engine === speech) fail("普通话播报失败，错误码 $errorCode")
                        }
                    }
                })
                active = true
                button.isEnabled = true
                button.text = "语音 ✓"
            }
        }
    }

    fun observe(message: String) {
        if (!active) return
        val now: Long = SystemClock.elapsedRealtime()
        if (candidate != message) {
            if (spoken == READY_MESSAGE) {
                engine?.stop()
                spoken = ""
            }
            candidate = message
            since = now
        }
        if (now - since < 350L || message == spoken || now - last < 2200L) return
        if (engine?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "guide") != TextToSpeech.SUCCESS) {
            fail("系统语音播报失败，请检查语音设置")
            return
        }
        last = now
        spoken = message
    }

    private fun fail(message: String) {
        close()
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun reset() {
        engine?.stop()
        spoken = ""
        candidate = ""
    }

    fun close() {
        reset()
        engine?.shutdown()
        engine = null
        active = false
        button.isEnabled = true
        button.text = "语音"
    }
}
