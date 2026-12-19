package com.resano.rasana.core

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.random.Random

private var checks = 0

private fun check(cond: Boolean, msg: String) {
    checks++
    if (!cond) throw AssertionError("FAIL: $msg")
    println("ok - $msg")
}

private fun checkEq(actual: Any?, expected: Any?, msg: String) =
    check(actual == expected, "$msg (expected=$expected actual=$actual)")

fun main() {
    /* ── برنامه‌ریز چانک ─────────────────────────────── */
    checkEq(ChunkPlanner.plan(0), listOf(ChunkRef(0, 0, 0)), "empty file plan")
    checkEq(ChunkPlanner.plan(10, 1024), listOf(ChunkRef(0, 0, 10)), "single chunk plan")
    val p = ChunkPlanner.plan(2_500_000, 256 * 1024)
    check(p.sumOf { it.length } == 2_500_000, "chunks sum to file size")
    check(p.zipWithNext().all { (a, b) -> a.offset + a.length == b.offset }, "chunks contiguous, no gaps/overlaps")
    check(p.indices.all { p[it].index == it }, "chunk indexes sequential")

    /* ── امنیت: نام فایل و مسیر ZIP ──────────────────── */
    checkEq(Safety.sanitizeDisplayName("../../etc/passwd"), "passwd", "traversal name cut to basename")
    checkEq(Safety.sanitizeDisplayName("C:\\temp\\evil.exe"), "evil.exe", "windows path cut")
    checkEq(Safety.sanitizeDisplayName(""), "file", "empty name fallback")
    checkEq(Safety.sanitizeDisplayName(".."), "file", "dotdot fallback")
    val bidiName = Safety.sanitizeDisplayName("گزارش\u202Epdf.exe")
    check(!bidiName.contains('\u202E') && bidiName.endsWith(".exe"), "bidi controls stripped: $bidiName")
    check(Safety.isSafeEntryPath("photos/cat.jpg"), "safe zip path accepted")
    check(!Safety.isSafeEntryPath("../evil.txt"), "zip ../ rejected")
    check(!Safety.isSafeEntryPath("a/../../evil.txt"), "zip nested traversal rejected")
    check(!Safety.isSafeEntryPath("/abs/path.txt"), "absolute path rejected")
    check(!Safety.isSafeEntryPath("a\\..\\evil.txt"), "backslash traversal rejected")
    check(!Safety.isSafeEntryPath("a//b.txt"), "empty segment rejected")
    checkEq(Safety.sanitizeRelativePath("پوشه/زیر/فایل.jpg"), "پوشه/زیر/فایل.jpg", "relative folder path kept")
    check(Safety.sanitizeRelativePath("../evil.txt") == null, "relative traversal rejected")
    check(Safety.sanitizeRelativePath("/abs.txt") == null, "relative absolute rejected")
    check(Safety.sanitizeRelativePath("a/../../b.txt") == null, "relative nested traversal rejected")
    checkEq(Safety.sanitizeRelativePath("a//b.txt"), "a/b.txt", "relative empty segment dropped")
    val tokenBytes = ByteArray(32) { it.toByte() }
    val tokenHex = Hashing.bytesToHex(tokenBytes)
    check(Hashing.hexToBytes(tokenHex)!!.contentEquals(tokenBytes), "qr token hex round trip")
    check(Hashing.hexToBytes("xyz") == null, "qr token garbage rejected")
    check(Hashing.hexToBytes("abcd") == null, "qr token short rejected")

    /* ── نرمال‌سازی ارقام/حروف ────────────────────────── */
    checkEq(Safety.normalizeDigits("کد ۱۲۳ و يك ٤٥٦"), "کد 123 و یک 456", "persian/arabic digits normalized")

    /* ── هش و اثر انگشت امضا ─────────────────────────── */
    val fp = Hashing.signerFingerprint(Hashing.sha256Hex("test".toByteArray()))
    check(fp.length == 95 && fp.count { it == ':' } == 31, "signer fingerprint format: $fp")
    val badThrew = try {
        Hashing.signerFingerprint("xyz"); false
    } catch (e: IllegalArgumentException) {
        true
    }
    check(badThrew, "invalid signer hash rejected")

    /* ── جفت‌سازی: کد، اثر انگشت، انقضا، محدودیت تلاش ── */
    val token = ByteArray(32) { it.toByte() }
    val session = PairingSession(PairMode.QR, token, createdAtEpochMs = 1_000L)
    check(Regex("\\d{6}").matches(session.code6()), "code6 format: ${session.code6()}")
    check(Regex("[0-9A-F]{4}( [0-9A-F]{4}){3}").matches(session.fingerprint()), "session fingerprint format: ${session.fingerprint()}")
    check(!session.isExpired(1_000L + 59_000L), "not expired inside ttl")
    check(session.isExpired(1_000L + 61_000L), "expired after ttl")
    val limiter = AttemptLimiter(maxAttempts = 5, windowMs = 60_000L)
    val five = (1..5).all { limiter.tryAcquire(10_000L) }
    check(five && !limiter.tryAcquire(10_000L), "attempt limiter blocks 6th try")
    check(limiter.tryAcquire(10_000L + 61_000L), "attempt limiter window resets")

    /* ── پایان‌به‌پایان: قطع وسط انتقال + resume ─────── */
    val dir = Files.createTempDirectory("rasana-core-test").toFile()
    try {
        val size = 2_500_000
        val rnd = Random(42)
        val src = File(dir, "source.bin")
        src.writeBytes(ByteArray(size).also { rnd.nextBytes(it) })
        val sha = Hashing.sha256HexOfFile(src)
        val meta = FileItemMeta("f1", "source.bin", size.toLong(), sha)
        val chunkBytes = 256 * 1024
        val planList = ChunkPlanner.plan(size.toLong(), chunkBytes)

        fun readChunk(ref: ChunkRef): ByteArray =
            RandomAccessFile(src, "r").use { raf ->
                raf.seek(ref.offset)
                ByteArray(ref.length).also { raf.readFully(it) }
            }

        val dest = File(dir, "dest.bin")
        val writer = PositionalFileWriter(dest)
        writer.preallocate(size.toLong())
        var state = FileReceiverState(meta, chunkBytes)

        // فاز ۱: فقط چانک‌های زوج، وارونه رسیده‌اند (خارج از ترتیب)
        val phase1 = planList.filterIndexed { i, _ -> i % 2 == 0 }.reversed()
        for (ref in phase1) {
            writer.writeAt(ref.offset, readChunk(ref))
            state.applyChunk(ref)
        }
        check(!state.isComplete, "not complete after phase 1")
        check(!state.applyChunk(phase1.first()), "duplicate chunk is a no-op (returns false)")

        // مرگ فرایند شبیه‌سازی‌شده: وضعیت از رشته‌ی سریال‌شده برمی‌گردد
        val savedState = state.serializeState()
        state = FileReceiverState.deserialize(meta, chunkBytes, savedState)
        checkEq(state.receivedChunkCount, phase1.size, "state restored after process death")

        // فاز ۲: بقیه‌ی چانک‌ها
        for (ref in state.missingChunks()) {
            writer.writeAt(ref.offset, readChunk(ref))
            state.applyChunk(ref)
        }
        check(state.isComplete, "complete after resume")
        check(writer.verifyAgainst(sha), "sha256 matches after resume")
        writer.close()

        // چانک با آفست غلط باید رد شود
        val probe = FileReceiverState(meta, chunkBytes)
        val threw = try {
            probe.applyChunk(ChunkRef(0, 999L, planList[0].length)); false
        } catch (e: IllegalArgumentException) {
            true
        }
        check(threw, "wrong-offset chunk rejected")

        // خرابی یک بایت در انتقال: هش نهایی باید عدم تطابق را بگیرد
        val dest2 = File(dir, "dest2.bin")
        val w2 = PositionalFileWriter(dest2)
        w2.preallocate(size.toLong())
        for (ref in planList) {
            val bytes = readChunk(ref)
            if (ref.index == 0 && bytes.isNotEmpty()) bytes[0] = (bytes[0] + 1).toByte()
            w2.writeAt(ref.offset, bytes)
        }
        check(!w2.verifyAgainst(sha), "corrupted byte caught by sha256 verify")
        w2.close()
    } finally {
        dir.deleteRecursively()
    }

    // ── قلم ویژهٔ پوشهٔ خالی (DIRECTORY_MIME): هش خالی + قابل‌ساختن در FileItemMeta ──
    checkEq(DIRECTORY_MIME, "inode/directory", "DIRECTORY_MIME protocol constant")
    checkEq(
        Hashing.sha256Hex(ByteArray(0)),
        "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        "sha256 of empty content is the well-known constant"
    )
    val dirMarkerMeta = FileItemMeta(
        id = "dir-marker-1",
        name = "game-data/pkg/data/empty-dir",
        sizeBytes = 0L,
        sha256Hex = Hashing.sha256Hex(ByteArray(0)),
        mime = DIRECTORY_MIME
    )
    check(dirMarkerMeta.mime == DIRECTORY_MIME, "directory marker meta accepted (size 0, empty sha)")

    // ── پیمایش امن: symlink تشخیص داده می‌شود و چرخه با guard تمام می‌شود ──
    val symDir = Files.createTempDirectory("rasana-symlink").toFile()
    try {
        val sub = File(symDir, "sub").apply { mkdirs() }
        File(sub, "a.txt").writeText("x")
        check(!Safety.isSymlink(sub), "real dir is not a symlink")
        check(!Safety.isSymlink(File(sub, "a.txt")), "real file is not a symlink")
        try {
            val cycle = File(symDir, "cycle")
            Files.createSymbolicLink(cycle.toPath(), symDir.toPath())
            check(Safety.isSymlink(cycle), "symlink detected")

            // الگوی guard سمت اپ (onEnter + فیلتر فایل): بدون پیروی از لینک، درخت جمع می‌شود
            val seen = mutableListOf<String>()
            symDir.walkTopDown()
                .onEnter { d -> !Safety.isSymlink(d) }
                .forEach { f -> if (!Safety.isSymlink(f) && f.isFile) seen.add(f.name) }
            checkEq(seen, listOf("a.txt"), "guarded walk skips symlink cycle, keeps real file")
        } catch (e: UnsupportedOperationException) {
            // فسیستم بدون symlink — تست رد می‌شود
        }
    } finally {
        symDir.deleteRecursively()
    }

    /* ── انتشار اتمی: نتیجهٔ صفرِ finalize و حفظ staged (P0) ── */
    run {
        val dir = Files.createTempDirectory("rasana-pub").toFile()
        val staged = File(dir, "src.bin").apply { writeBytes(byteArrayOf(10, 20, 30, 40)) }
        fun fakeStore(
            finalizeRows: Int,
            deleteOk: Boolean = true,
            failOutput: Boolean = false,
            onDelete: () -> Unit = {}
        ): PublishStore = object : PublishStore {
            private var created = 0
            override fun createPending(safeName: String, mime: String, relativePath: String): String {
                created += 1
                return "row-$created"
            }
            override fun openOutput(key: String): java.io.OutputStream =
                if (failOutput) object : java.io.OutputStream() {
                    override fun write(b: Int) { throw java.io.IOException("disk full") }
                    override fun write(b: ByteArray, off: Int, len: Int) { throw java.io.IOException("disk full mid-copy") }
                } else java.io.ByteArrayOutputStream()
            override fun finalizePending(key: String): Int = finalizeRows
            override fun deleteCreated(key: String): Boolean { onDelete(); return deleteOk }
        }

        // ۱) finalize=0 → شکست + پاک‌سازی ردیف همین عملیات + حفظ staged
        var deletes1 = 0
        val ex1 = runCatching {
            publishAtomically(fakeStore(0, onDelete = { deletes1 += 1 }), staged, "f.bin", "application/octet-stream", "Download/Rasana")
        }.exceptionOrNull()
        check(ex1 is PublishFailedException, "finalize=0 must fail publish with PublishFailedException (got=$ex1)")
        checkEq(deletes1, 1, "finalize=0 must clean this operation's incomplete row")
        check(staged.exists() && staged.length() == 4L, "failed publish must keep staged intact for retry")

        // ۲) finalize=1 → موفقیت واقعی
        val key2 = publishAtomically(fakeStore(1), staged, "f.bin", "application/octet-stream", "Download/Rasana")
        checkEq(key2, "row-1", "finalize success returns the row key")
        check(staged.exists(), "success path never deletes staged (caller owns deletion)")

        // ۳) شکست نوشتن در میانهٔ کپی → پاک‌سازی + پرتاب خطای اصلی + حفظ staged
        var deletes3 = 0
        val ex3 = runCatching {
            publishAtomically(fakeStore(1, failOutput = true, onDelete = { deletes3 += 1 }), staged, "f.bin", "application/octet-stream", "Download/Rasana")
        }.exceptionOrNull()
        check(ex3 is java.io.IOException && ex3 !is PublishFailedException, "mid-copy failure rethrows the original error (got=$ex3)")
        checkEq(deletes3, 1, "mid-copy failure cleans the incomplete row")
        check(staged.exists(), "mid-copy failure keeps staged intact")

        // ۴) پاک‌سازیِ تأییدنشده باید در پیام خطا دیده شود
        val ex4 = runCatching {
            publishAtomically(fakeStore(0, deleteOk = false), staged, "f.bin", "application/octet-stream", "Download/Rasana")
        }.exceptionOrNull()
        check(ex4 is PublishFailedException && (ex4.message ?: "").contains("پاک‌سازی"),
            "unconfirmed cleanup must be visible in the error message (got=${ex4?.message})")
    }

    /* ── انتشار درختی SAF: پاک‌سازی سند تازه هنگام شکست (P1-A) ── */
    run {
        val dir = Files.createTempDirectory("rasana-tree").toFile()
        val staged = File(dir, "src.bin").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        fun fakeTree(
            failOutput: Boolean = false,
            deleteOk: Boolean = true,
            onDelete: (String) -> Unit = {}
        ): TreePublishStore = object : TreePublishStore {
            override fun createDocument(relativeParts: List<String>, mime: String): String = "new-doc"
            override fun openOutput(key: String): java.io.OutputStream =
                if (failOutput) object : java.io.OutputStream() {
                    override fun write(b: Int) { throw java.io.IOException("write failed mid-copy") }
                    override fun write(b: ByteArray, off: Int, len: Int) { throw java.io.IOException("write failed mid-copy") }
                } else java.io.ByteArrayOutputStream()
            override fun deleteDocument(key: String): Boolean { onDelete(key); return deleteOk }
        }

        // ۱) شکست openOutput (شامل لغو دسترسی SAF) → حذف سند تازه + حفظ staged
        var del1: String? = null
        val ex1 = runCatching {
            publishTreeAtomically(fakeTree(failOutput = true, onDelete = { del1 = it }), staged, "a/f.bin", "application/octet-stream")
        }.exceptionOrNull()
        check(ex1 != null && ex1 !is PublishFailedException, "tree openOutput failure rethrows original error (got=$ex1)")
        checkEq(del1, "new-doc", "tree openOutput failure deletes the newly created document")
        check(staged.exists(), "tree failure keeps staged intact for retry")

        // ۲) موفقیت → هیچ پاک‌سازی‌ای رخ نمی‌دهد
        var del2: String? = null
        val key2 = publishTreeAtomically(fakeTree(onDelete = { del2 = it }), staged, "a/f.bin", "application/octet-stream")
        checkEq(key2, "new-doc", "tree success returns document key")
        check(del2 == null, "tree success never deletes anything")

        // ۳) پاک‌سازیِ تأییدنشده در پیام خطا دیده می‌شود
        val ex3 = runCatching {
            publishTreeAtomically(fakeTree(failOutput = true, deleteOk = false), staged, "a/f.bin", "application/octet-stream")
        }.exceptionOrNull()
        check(ex3 is java.io.IOException && (ex3.message ?: "").contains("پاک‌سازی"),
            "tree unconfirmed cleanup visible in error message (got=${ex3?.message})")

        // ۴) فقط سند تازه‌ساخته‌شده به پاک‌سازی می‌رود — فایل قبلی کاربر هرگز لمس نمی‌شود
        val deleted = mutableListOf<String>()
        runCatching {
            publishTreeAtomically(fakeTree(failOutput = true, onDelete = { deleted.add(it) }), staged, "a/f.bin", "application/octet-stream")
        }
        check(deleted.all { it == "new-doc" }, "only the newly created doc is ever deleted (got=$deleted)")
    }

    /* ── دریافت استریم: کنترل ظرفیت، resume و مرز قطعه (P1-B) ── */
    run {
        fun bytes(n: Int, seed: Int = 7) = ByteArray(n) { ((it * 31 + seed) and 0xFF).toByte() }
        val tmpDir = Files.createTempDirectory("rasana-recv").toFile()

        // ۱) طول صفر: استریم خالی → verified با هش خالی
        run {
            val staged = File(tmpDir, "e1.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(ByteArray(0)), staged, 0, Hashing.sha256Hex(ByteArray(0)))
            check(r.verified && r.transferred == 0L && !r.overflow, "zero-length empty stream verified")
            check(!staged.exists() || staged.length() == 0L, "zero-length leaves no garbage")
        }
        // ۲) طول صفر با دادهٔ اضافی → overflow بدون نوشتن قطعهٔ زائد
        run {
            val staged = File(tmpDir, "e2.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(byteArrayOf(1, 2)), staged, 0, Hashing.sha256Hex(ByteArray(0)))
            check(!r.verified && r.overflow, "zero-length with data must overflow (got=$r)")
            check(!staged.exists() || staged.length() == 0L, "overflow must never write the extra chunk")
        }
        // ۳) قطع در مرز قطعه: استریم دقیقاً مضربی از بافر → verified
        run {
            val data = bytes(256 * 1024)
            val staged = File(tmpDir, "e3.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, data.size.toLong(), Hashing.sha256Hex(data))
            check(r.verified && !r.overflow && staged.length() == data.size.toLong(), "exact chunk-boundary stream verified")
        }
        // ۴) استیج کامل + استریم خالی (مسیر retry بعد از شکست انتشار) → verified
        run {
            val data = bytes(2048)
            val staged = File(tmpDir, "e4.bin"); staged.writeBytes(data)
            val r = receiveToStaged(java.io.ByteArrayInputStream(ByteArray(0)), staged, data.size.toLong(), Hashing.sha256Hex(data))
            check(r.verified && r.transferred == data.size.toLong(), "complete staged + empty remainder verified")
        }
        // ۵) یک بایت بیشتر از ظرفیت اعلام‌شده → overflow
        run {
            val data = bytes(10)
            val staged = File(tmpDir, "e5.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(data + byteArrayOf(99)), staged, 10, Hashing.sha256Hex(data))
            check(!r.verified && r.overflow, "one extra byte must overflow (got=$r)")
            check(staged.length() == 0L, "overflow chunk must not be written (got len=${staged.length()})")
        }
        // ۶) پیشوند خراب: طول درست، هش غلط → verified=false
        run {
            val data = bytes(3000)
            val corrupt = data.copyOf().also { it[10] = (it[10] + 1).toByte() }
            val staged = File(tmpDir, "e6.bin"); staged.writeBytes(corrupt.copyOfRange(0, 1500))
            val r = receiveToStaged(java.io.ByteArrayInputStream(data.copyOfRange(1500, 3000)), staged, 3000, Hashing.sha256Hex(data))
            check(!r.verified && !r.overflow && r.transferred == 3000L, "corrupt prefix → hash mismatch, not verified (got=$r)")
            check(staged.length() == 3000L, "content kept for caller to discard")
        }
        // ۷) ادامه از آخرین بایت: پیشوند درست + بقیه از استریم → کامل و verified
        run {
            val data = bytes(3000)
            val staged = File(tmpDir, "e7.bin"); staged.writeBytes(data.copyOfRange(0, 1234))
            val r = receiveToStaged(java.io.ByteArrayInputStream(data.copyOfRange(1234, 3000)), staged, 3000, Hashing.sha256Hex(data))
            check(r.verified && r.transferred == 3000L, "resume from last byte verifies")
            check(staged.readBytes().contentEquals(data), "resumed file bytes complete")
        }
        // ۸) استریم ناقص (EOF زودتر) → verified=false بدون exception
        run {
            val data = bytes(2000)
            val staged = File(tmpDir, "e8.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(data.copyOfRange(0, 1000)), staged, 2000, Hashing.sha256Hex(data))
            check(!r.verified && !r.overflow && r.transferred == 1000L, "truncated stream → not verified, no throw (got=$r)")
        }
        // ۹) استیج بزرگ‌تر از ظرفیت → ریست و دریافت تازه
        run {
            val data = bytes(500)
            val staged = File(tmpDir, "e9.bin"); staged.writeBytes(bytes(900, seed = 3))
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, 500, Hashing.sha256Hex(data))
            check(r.verified, "oversized staged reset then fresh receive verifies")
        }
        // ۱۰) پیشرفت فقط صعودی و حداقل هر ۱MB
        run {
            val data = bytes(3 * 1024 * 1024)
            val staged = File(tmpDir, "e10.bin")
            val seen = mutableListOf<Long>()
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, data.size.toLong(), Hashing.sha256Hex(data), onProgress = { seen.add(it) })
            check(r.verified, "3MB stream verifies")
            check(seen.size >= 2 && seen == seen.sorted(), "progress monotonic with >=2 posts (got=$seen)")
        }
    }

    /* ── تسویهٔ نشست: «ارسال شد» ≠ «ذخیره شد» (یافتهٔ ۱) ──────────── */
    run {
        fun acks(vararg pairs: Pair<String, SessionSettlement.Ack>): Map<String, SessionSettlement.Ack> =
            pairs.toMap()

        fun decide(
            total: Int,
            acked: Map<String, SessionSettlement.Ack>,
            done: Boolean,
            acksSeen: Boolean,
            disconnected: Boolean,
            now: Long = 10_000L,
            doneAt: Long = 9_000L,
            timeout: Long = 300_000L,
        ) = SessionSettlement.decide(total, acked, done, acksSeen, disconnected, now, doneAt, timeout)

        // ۱) همه ذخیره شد → موفقیت کامل
        val d1 = decide(3, acks("f1" to SessionSettlement.Ack.SAVED, "f2" to SessionSettlement.Ack.SAVED, "f3" to SessionSettlement.Ack.SAVED), true, true, false)
        check(d1 is SessionSettlement.Decision.Finish && d1.success &&
            d1.kind == SessionSettlement.FinishKind.ALL_SAVED && d1.saved == 3 && d1.unconfirmed == 0,
            "all saved → ALL_SAVED success (got=$d1)")

        // ۲) پذیرش گزارش: دو ذخیره + یک ناموفق ⇒ دو موفقیت و یک مورد پیگیری، نه موفقیت کل سبد
        val d2 = decide(3, acks("f1" to SessionSettlement.Ack.SAVED, "f2" to SessionSettlement.Ack.SAVED, "f3" to SessionSettlement.Ack.FAILED), true, true, false)
        check(d2 is SessionSettlement.Decision.Finish && !d2.success &&
            d2.kind == SessionSettlement.FinishKind.PARTIAL_FAILURE && d2.saved == 2 && d2.failed == 1,
            "2 saved + 1 failed → PARTIAL_FAILURE not basket success (got=$d2)")

        // ۳) ارسال کامل، ack نرسیده، مهلت نگذشته → صبر
        val d3 = decide(2, acks(), true, false, false, now = 10_000L, doneAt = 9_000L, timeout = 300_000L)
        check(d3 is SessionSettlement.Decision.Wait, "acks pending inside timeout → Wait (got=$d3)")

        // ۴) مهلت گذشته و ack دیده شده ولی ناقص → تأییدنشده
        val d4 = decide(2, acks("f1" to SessionSettlement.Ack.SAVED), true, true, false,
            now = 9_000L + 300_000L, doneAt = 9_000L, timeout = 300_000L)
        check(d4 is SessionSettlement.Decision.Finish && !d4.success &&
            d4.kind == SessionSettlement.FinishKind.UNCONFIRMED && d4.unconfirmed == 1,
            "timeout with partial acks → UNCONFIRMED (got=$d4)")

        // ۵) مهلت گذشته، هیچ ack (گیرندهٔ قدیمی) → رفتار قبلی: موفقیت ارسال
        val d5 = decide(2, acks(), true, false, false,
            now = 9_000L + 300_001L, doneAt = 9_000L, timeout = 300_000L)
        check(d5 is SessionSettlement.Decision.Finish && d5.success &&
            d5.kind == SessionSettlement.FinishKind.LEGACY_SUCCESS,
            "legacy peer timeout → LEGACY_SUCCESS (got=$d5)")

        // ۶) قطع ارتباط با ack ناقص → تأییدنشده (پیش از مهلت، حتی بدون هیچ ack)
        val d6 = decide(3, acks("f1" to SessionSettlement.Ack.SAVED), true, true, disconnected = true)
        check(d6 is SessionSettlement.Decision.Finish && !d6.success &&
            d6.kind == SessionSettlement.FinishKind.UNCONFIRMED && d6.unconfirmed == 2,
            "disconnect with pending acks → UNCONFIRMED (got=$d6)")

        // ۷) ارسال نیمه‌تمام → صبر (قابل ادامه با resume؛ تسویه نکن)
        val d7 = decide(3, acks("f1" to SessionSettlement.Ack.SAVED), done = false, acksSeen = true, disconnected = false)
        check(d7 is SessionSettlement.Decision.Wait, "mid-payload → Wait even with acks (got=$d7)")

        // ۸) همهٔ ackها رسیده باشد قطع ارتباط مانع نیست
        val d8 = decide(2, acks("f1" to SessionSettlement.Ack.SAVED, "f2" to SessionSettlement.Ack.SAVED), true, true, disconnected = true)
        check(d8 is SessionSettlement.Decision.Finish && d8.success &&
            d8.kind == SessionSettlement.FinishKind.ALL_SAVED, "all acked before disconnect → success (got=$d8)")

        // ۹) ack تکراری/ناشناس شمرده نمی‌شود: فقط تعداد قلم‌های basket مبناست
        val d9 = decide(1, acks("f1" to SessionSettlement.Ack.SAVED), true, true, false)
        check(d9 is SessionSettlement.Decision.Finish && d9.success && d9.saved == 1,
            "single-item basket settles (got=$d9)")
    }

    println("ALL $checks CORE CHECKS PASSED")
}
