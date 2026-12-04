package ru.allisighs.funpaytools

import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch

/**
 * Шрифты цветных ников. На Android они лежат в res/font, на iOS ресурсов нет, поэтому файлы
 * один раз скачиваются из репозитория Android-приложения и хранятся на устройстве.
 * Пока шрифт не скачан, ник рисуется обычным жирным, а как только файл появится, перерисуется сам.
 */
object NickFonts {
    private const val BASE = "https://cdn.jsdelivr.net/gh/XaviersDev/FunPay-Tools-Android@main/app/src/main/res/font/"
    private val names = mapOf(
        R.font.nick_pixel to "nick_pixel",
        R.font.nick_round to "nick_round",
        R.font.nick_hand to "nick_hand",
        R.font.nick_gothic to "nick_gothic",
        R.font.nick_wide to "nick_wide",
    )
    private val ready = mutableStateMapOf<Int, ByteArray>()
    private val loading = HashSet<Int>()
    private val lock = Any()

    private fun file(id: Int): File? = names[id]?.let { File(File(PlatformBridge.filesDir, "nick_fonts"), "$it.ttf") }

    /** Байты шрифта или null, если он ещё качается (тогда вызов запускает загрузку). */
    fun data(id: Int): ByteArray? {
        ready[id]?.let { return it }
        val f = file(id) ?: return null
        val start = synchronized(lock) { loading.add(id) }
        if (!start) return null
        appScope.launch(Dispatchers.IO) {
            try {
                var bytes = if (f.exists() && f.length() > 1000) f.readBytes() else null
                if (bytes == null) {
                    val resp = ApiFactory.shared.newCall(Request.Builder().url(BASE + f.name).build()).execute()
                    resp.use { r -> if (r.isSuccessful) bytes = r.body?.bytes() }
                    val b = bytes
                    if (b != null && b.size > 1000) {
                        f.parentFile?.mkdirs()
                        f.writeBytes(b)
                    }
                }
                val b = bytes
                if (b != null && b.size > 1000) PlatformBridge.runOnMain { ready[id] = b }
            } catch (_: Exception) {
            } finally {
                synchronized(lock) { loading.remove(id) }
            }
        }
        return null
    }

    /** Typeface для отрисовки в Bitmap (огонь ника), когда файл уже скачан. */
    fun typeface(id: Int): Typeface? {
        if (data(id) == null) return null
        val f = file(id) ?: return null
        return if (f.exists()) Typeface.createFromFile(f.path) else null
    }
}

/** androidx.core ResourcesCompat: шрифты ников берутся из NickFonts. */
object ResourcesCompat {
    fun getFont(context: Context, id: Int): Typeface? = NickFonts.typeface(id)
}
