package com.example.runninglog

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = RunDb(app)

    var runs by mutableStateOf(db.all())
        private set
    var tab by mutableStateOf(0)

    /** null이 아니면 확인/수정 화면을 보여준다. */
    var draft by mutableStateOf<Draft?>(null)
    var photo by mutableStateOf<Bitmap?>(null)
        private set
    var reading by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null) // 잠깐 보여주는 알림
    var error by mutableStateOf<String?>(null) // 확인을 눌러야 닫히는 안내
    var comment by mutableStateOf<String?>(null)
        private set
    var commenting by mutableStateOf(false)
        private set
    var commentError by mutableStateOf<String?>(null) // 코멘트 카드에 남는 실패 이유
        private set

    private var readJob: Job? = null
    private var commentJob: Job? = null

    fun readScreenshot(uri: Uri) {
        readJob?.cancel()
        readJob = viewModelScope.launch {
            reading = true
            try {
                val bitmap = withContext(Dispatchers.IO) { load(uri) }
                photo = bitmap
                val result = withContext(Dispatchers.IO) {
                    val jpeg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    Gemini.extract(jpeg.toByteArray())
                }
                ensureActive() // 읽는 중에 취소했으면 화면을 열지 않는다.
                draft = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiError) {
                photo = null
                error = e.message
            } catch (e: Exception) {
                photo = null
                error = "사진을 열지 못했습니다."
            }
            reading = false
        }
    }

    /** 긴 변이 2048px을 넘지 않게 줄여서 연다. */
    private fun load(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(getApplication<Application>().contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > 2048) {
                decoder.setTargetSize(info.size.width * 2048 / longest, info.size.height * 2048 / longest)
            }
        }
    }

    fun cancelReading() {
        readJob?.cancel()
        reading = false
        photo = null
    }

    fun edit(run: Run) {
        photo = null
        draft = run.toDraft()
    }

    fun close() {
        draft = null
        photo = null
    }

    fun save() {
        val current = draft ?: return
        try {
            db.save(current.toRun(LocalDate.now()))
        } catch (e: IllegalArgumentException) {
            error = e.message
            return
        }
        changed()
        message = "저장했습니다."
    }

    fun delete(id: Long) {
        db.delete(id)
        changed()
        message = "삭제했습니다."
    }

    /** 기록이 바뀌면 예전 코멘트는 버린다. */
    private fun changed() {
        commentJob?.cancel()
        commenting = false
        comment = null
        commentError = null
        runs = db.all()
        close()
    }

    fun requestComment() {
        Log.d(TAG, "button: runs=${runs.size} commenting=$commenting")
        if (commenting) return
        commentError = null
        if (runs.isEmpty()) {
            commentError = "저장된 기록이 없어 코멘트를 만들 수 없습니다."
            return
        }
        val snapshot = runs
        commenting = true
        commentJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { Gemini.comment(snapshot, LocalDate.now()) }
                ensureActive()
                comment = result
                Log.d(TAG, "done: length=${result.length}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 예외 내용은 남기지 않고 종류만 남긴다.
                Log.w(TAG, "failed: ${e.javaClass.simpleName}")
                comment = null
                commentError = (e as? GeminiError)?.message ?: "알 수 없는 오류입니다. (${e.javaClass.simpleName})"
            }
            commenting = false
        }
    }

    private companion object {
        const val TAG = "RunningLog"
    }
}
