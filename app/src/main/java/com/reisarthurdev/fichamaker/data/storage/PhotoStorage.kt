package com.reisarthurdev.fichamaker.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Copia fotos escolhidas pelo usuário para o armazenamento interno do app.
 * A imagem é reduzida (lado maior ≤ [MAX_SIDE]px) para não ocupar espaço à toa,
 * e a referência na ficha é só o nome do arquivo.
 */
class PhotoStorage(context: Context) {
    private val dir = photosDir(context).apply { mkdirs() }

    fun fileFor(name: String): File = File(dir, name)

    /** Importa a foto do [uri] e devolve o nome do arquivo criado, ou null se falhar. */
    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                // Software para poder comprimir; o decoder já respeita a rotação EXIF.
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > MAX_SIDE) {
                    val scale = MAX_SIDE.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt(),
                        (info.size.height * scale).roundToInt(),
                    )
                }
            }
            val name = "${UUID.randomUUID()}.jpg"
            fileFor(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            bitmap.recycle()
            name
        }.getOrNull()
    }

    /** Salva uma foto recebida como bytes (ficha importada). Só aceita se for imagem de verdade. */
    fun importBytes(bytes: ByteArray): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val name = "${UUID.randomUUID()}.jpg"
        fileFor(name).writeBytes(bytes)
        return name
    }

    /** Duplica uma foto existente (usado ao duplicar uma ficha). */
    fun copy(name: String?): String? {
        if (name == null) return null
        val source = fileFor(name)
        if (!source.exists()) return null
        val copyName = "${UUID.randomUUID()}.jpg"
        source.copyTo(fileFor(copyName))
        return copyName
    }

    fun delete(name: String?) {
        if (name != null) fileFor(name).delete()
    }

    companion object {
        private const val MAX_SIDE = 1024

        fun photosDir(context: Context) = File(context.filesDir, "photos")
    }
}
