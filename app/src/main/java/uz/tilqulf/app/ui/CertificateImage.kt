package uz.tilqulf.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import uz.tilqulf.app.core.Certificate
import uz.tilqulf.app.core.Course
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Sertifikatni rasm (PNG) sifatida chizish va ulashish. */
object CertificateImage {
    private const val W = 1600
    private const val H = 1130

    fun render(c: Certificate): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), intArrayOf(0xFF3D5AFE.toInt(), 0xFF3949AB.toInt(), 0xFF5E35B1.toInt()), null, Shader.TileMode.CLAMP)
        }
        cv.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        val card = RectF(60f, 60f, W - 60f, H - 60f)
        cv.drawRoundRect(card, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        cv.drawRoundRect(RectF(90f, 90f, W - 90f, H - 90f), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 6f; color = 0xFFFFB300.toInt()
        })
        fun text(s: String, y: Float, size: Float, color: Int, bold: Boolean = false) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color; textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            cv.drawText(s, W / 2f, y, p)
        }
        val ink = 0xFF181A26.toInt()
        val muted = 0xFF4A4E62.toInt()
        text("NowEnglish", 200f, 52f, 0xFF3949AB.toInt(), bold = true)
        text("SERTIFIKAT", 300f, 96f, ink, bold = true)
        text("Ushbu sertifikat", 390f, 40f, muted)
        text(c.name.ifBlank { "NowEnglish oʻquvchisi" }, 490f, 80f, 0xFF5E35B1.toInt(), bold = true)
        text("ingliz tili ${Course.levelTitle(c.level)} darajasi", 580f, 44f, ink)
        text("yakuniy imtihonini muvaffaqiyatli topshirgani uchun beriladi", 640f, 40f, muted)
        // Daraja belgisi
        val cx = W / 2f
        cv.drawCircle(cx, 790f, 88f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFB300.toInt() })
        text(c.level, 815f, 76f, 0xFFFFFFFF.toInt(), bold = true)
        text("Natija: ${c.correct}/${c.total} (${c.percent}%)", 950f, 40f, ink, bold = true)
        val date = LocalDate.ofEpochDay(c.day).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        text("Sana: $date  ·  Kod: ${c.code}", 1010f, 32f, muted)
        return bmp
    }

    fun share(context: Context, c: Certificate) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "NowEnglish-${c.level}-sertifikat.png")
        file.outputStream().use { render(c).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, "🎓 NowEnglish: ingliz tili ${c.level} darajasi sertifikati (${c.percent}%)")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Sertifikatni ulashish").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
