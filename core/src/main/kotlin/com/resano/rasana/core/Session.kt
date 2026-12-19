package com.resano.rasana.core

/** روش شروع نشست: کشف مستقیم Nearby (پیش‌فرض) یا QR (راه دوم). موتور انتقال بعد از جفت‌سازی یکی است. */
enum class PairMode { NEARBY, QR }

/**
 * MIME قلم‌های «پوشهٔ خالی» در سبد ارسال: گیرنده به‌جای انتشار فایل، همین مسیر را پوشه می‌سازد.
 * قلم صفربایت با هش خالی می‌آید تا از فایل واقعیِ صفربایت قابل‌تفکیک باشد؛
 * در ترافیک شبکه همان ساختار پیام فایل را دارد (manifest + stream صفربایت).
 */
const val DIRECTORY_MIME: String = "inode/directory"

data class FileItemMeta(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val sha256Hex: String,
    val mime: String = "application/octet-stream"
) {
    init {
        require(id.isNotBlank()) { "id blank" }
        require(sizeBytes >= 0) { "negative size" }
        require(sha256Hex.length == 64) { "sha256 must be 64 hex chars" }
    }
}

data class SessionManifest(
    val sessionId: String,
    val mode: PairMode,
    val items: List<FileItemMeta>,
    val createdAtEpochMs: Long
)

data class ChunkRef(val index: Int, val offset: Long, val length: Int)

/** برنامه‌ریزی چانک با آفست مطلق؛ مبنای resume موقعیت‌مند. */
object ChunkPlanner {

    const val DEFAULT_CHUNK_BYTES: Int = 4 * 1024 * 1024

    fun plan(sizeBytes: Long, chunkBytes: Int = DEFAULT_CHUNK_BYTES): List<ChunkRef> {
        require(sizeBytes >= 0) { "negative size" }
        require(chunkBytes >= 1024) { "chunk too small" }
        if (sizeBytes == 0L) return listOf(ChunkRef(0, 0, 0))
        val out = ArrayList<ChunkRef>()
        var offset = 0L
        var idx = 0
        while (offset < sizeBytes) {
            val len = minOf(chunkBytes.toLong(), sizeBytes - offset).toInt()
            out.add(ChunkRef(idx, offset, len))
            offset += len
            idx++
        }
        return out
    }
}

/**
 * وضعیت گیرنده برای یک فایل: کدام چانک‌ها رسیده‌اند.
 * نوشتن با آفست مطلق انجام می‌شود، پس چانک تکراری یا خارج از ترتیب خرابی ایجاد نمی‌کند.
 * وضعیت با یک رشته‌ی ساده سریال می‌شود تا بین نشست‌ها (resume روی دیسک) زنده بماند.
 */
class FileReceiverState(
    val meta: FileItemMeta,
    val chunkBytes: Int = ChunkPlanner.DEFAULT_CHUNK_BYTES
) {
    val chunks: List<ChunkRef> = ChunkPlanner.plan(meta.sizeBytes, chunkBytes)
    private val received = sortedSetOf<Int>()

    val receivedChunkCount: Int get() = received.size
    val isComplete: Boolean get() = received.size == chunks.size

    fun missingChunks(): List<ChunkRef> = chunks.filter { it.index !in received }

    /** @return true اگر تازه اضافه شد، false اگر تکراری بود. آفست/طول ناهمخوان پرتاب می‌کند. */
    fun applyChunk(ref: ChunkRef): Boolean {
        if (ref.index !in chunks.indices) throw IllegalArgumentException("chunk index out of range: ${ref.index}")
        val expected = chunks[ref.index]
        require(ref.offset == expected.offset && ref.length == expected.length) {
            "chunk mismatch for index ${ref.index}"
        }
        return received.add(ref.index)
    }

    fun restore(indices: Collection<Int>) {
        for (i in indices) {
            require(i in chunks.indices) { "restore index out of range: $i" }
            received.add(i)
        }
    }

    fun serializeState(): String = received.joinToString(",")

    companion object {
        fun deserialize(meta: FileItemMeta, chunkBytes: Int, state: String): FileReceiverState {
            val st = FileReceiverState(meta, chunkBytes)
            if (state.isNotBlank()) {
                st.restore(state.split(',').map { it.trim().toInt() })
            }
            return st
        }
    }
}
