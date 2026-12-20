package com.resano.rasana.core

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.random.Random
import kotlin.system.exitProcess

/* ── گزارش‌دهی گروه‌به‌گروه (یافتهٔ ۱۰ ممیزی) ─────────────────────────────
 * هر گروه یک سناریوی مستقل با نام مشخص است. شکست یک گروه اجرای بقیه را
 * متوقف نمی‌کند: خروجی نام همان چکِ شکست‌خورده و نتیجهٔ سایر گروه‌ها را
 * نشان می‌دهد و exit code صادقانه غیرصفر می‌شود (معیار پذیرش یافتهٔ ۱۰).
 * اجرا: java -jar tests.jar                 → همهٔ گروه‌ها
 *       java -jar tests.jar --only <گروه>    → فقط یک گروه (سریع برای CI)
 */

private class GroupAbort(val reason: String) : RuntimeException(reason)

private var checks = 0
private var group = "—"
private val failures = mutableListOf<String>()
private val groupResults = mutableListOf<Pair<String, Boolean>>()
private var onlyGroup: String? = null

private fun check(cond: Boolean, msg: String) {
    checks++
    if (!cond) {
        failures += "[$group] $msg"
        println("FAIL [$group] $msg")
        throw GroupAbort(msg)
    }
    println("ok - $msg")
}

private fun checkEq(actual: Any?, expected: Any?, msg: String) =
    check(actual == expected, "$msg (expected=$expected actual=$actual)")

private fun runGroup(name: String, block: () -> Unit) {
    if (onlyGroup != null && onlyGroup != name) return
    group = name
    val before = checks
    try {
        block()
        groupResults += name to true
        println("group-ok - $name (${checks - before} checks)")
    } catch (e: GroupAbort) {
        groupResults += name to false
        println("group-FAIL - $name (aborted after ${checks - before} checks): ${e.reason}")
    } catch (e: Throwable) {
        failures += "[$name] unexpected ${e::class.simpleName}: ${e.message}"
        groupResults += name to false
        println("group-FAIL - $name unexpected ${e::class.simpleName}: ${e.message}")
    }
}

fun main(args: Array<String>) {
    val onlyIdx = args.indexOf("--only")
    if (onlyIdx >= 0 && onlyIdx + 1 < args.size) onlyGroup = args[onlyIdx + 1]

    /* ── برنامه‌ریز چانک ─────────────────────────────── */
    runGroup("chunk-planner") {
        checkEq(ChunkPlanner.plan(0), listOf(ChunkRef(0, 0, 0)), "empty file plan")
        checkEq(ChunkPlanner.plan(10, 1024), listOf(ChunkRef(0, 0, 10)), "single chunk plan")
        val p = ChunkPlanner.plan(2_500_000, 256 * 1024)
        check(p.sumOf { it.length } == 2_500_000, "chunks sum to file size")
        check(p.zipWithNext().all { (a, b) -> a.offset + a.length == b.offset }, "chunks contiguous, no gaps/overlaps")
        check(p.indices.all { p[it].index == it }, "chunk indexes sequential")
    }

    /* ── امنیت: نام فایل و مسیر ZIP ──────────────────── */
    runGroup("safety") {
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
    }

    /* ── نرمال‌سازی ارقام/حروف ────────────────────────── */
    runGroup("normalize-digits") {
        checkEq(Safety.normalizeDigits("کد ۱۲۳ و يك ٤٥٦"), "کد 123 و یک 456", "persian/arabic digits normalized")
    }

    /* ── هش و اثر انگشت امضا ─────────────────────────── */
    runGroup("hashing") {
        val fp = Hashing.signerFingerprint(Hashing.sha256Hex("test".toByteArray()))
        check(fp.length == 95 && fp.count { it == ':' } == 31, "signer fingerprint format: $fp")
        val badThrew = try {
            Hashing.signerFingerprint("xyz"); false
        } catch (e: IllegalArgumentException) {
            true
        }
        check(badThrew, "invalid signer hash rejected")
    }

    /* ── جفت‌سازی: کد، اثر انگشت، انقضا، محدودیت تلاش ── */
    runGroup("pairing") {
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
    }

    /* ── پایان‌به‌پایان: قطع وسط انتقال + resume ─────── */
    runGroup("e2e-resume") {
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
    }

    // ── قلم ویژهٔ پوشهٔ خالی (DIRECTORY_MIME): هش خالی + قابل‌ساختن در FileItemMeta ──
    runGroup("directory-marker") {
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
    }

    // ── پیمایش امن: symlink تشخیص داده می‌شود و چرخه با guard تمام می‌شود ──
    runGroup("security-traversal") {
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
    }

    /* ── انتشار اتمی: نتیجهٔ صفرِ finalize و حفظ staged (P0) ── */
    runGroup("publish-atomic") {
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
    runGroup("publish-tree") {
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
    runGroup("receive-stream") {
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
        // ۱۰) پیشرفت فقط صعودی و حداقل هر 1MB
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
    runGroup("settlement") {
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

    /* ── پوشش Adversarial: مرزهای Safety ─────────────── */
    runGroup("safety-edges") {
        // نام بسیار بلند بریده می‌شود (سقف ۱۸۰ کاراکتر)
        val longName = "x".repeat(500) + ".jpg"
        checkEq(Safety.sanitizeDisplayName(longName).length, 180, "display name capped at 180")
        // فقط فاصله/نقطه → fallback به «file»
        checkEq(Safety.sanitizeDisplayName("   ... "), "file", "whitespace/dots-only falls back to file")
        // کاراکترهای کنترلی/جهت‌نما/NUL/DEL حذف می‌شوند
        checkEq(Safety.sanitizeDisplayName("a\u202Eb\uFEFFc\u0000d\u007Fe"), "abcde", "bidi/zero-width/control stripped")
        // کولون (drive letter) در مسیر نسبی رد می‌شود
        check(Safety.sanitizeRelativePath("C:/x.txt") == null, "colon path rejected")
        // حداکثر ۸ بخش: نهمی رد، هشتم پذیرفته
        check(Safety.sanitizeRelativePath((1..9).joinToString("/") { "d$it" }) == null, "9 segments rejected")
        check(Safety.sanitizeRelativePath((1..8).joinToString("/") { "d$it" }) != null, "8 segments accepted")
        // نام نمایشی فقط بخش پایه را نگه می‌دارد
        checkEq(Safety.sanitizeDisplayName("dir/sub/file.txt"), "file.txt", "display keeps basename")
        // اسکیپ کامل ارقام عربی/فارسی
        checkEq(Safety.normalizeDigits("٠١٢٣٤٥٦٧٨٩ ۰۱۲۳۴۵۶۷۸۹"), "0123456789 0123456789", "arabic+persian digits normalized")
        // اسلش متوالی در مسیر ZIP رد می‌شود (بخش خالی)؛ در مسیر نسبی جمع می‌شود
        check(!Safety.isSafeEntryPath("a//b"), "double slash rejected in zip entry")
        checkEq(Safety.sanitizeRelativePath("a//b"), "a/b", "double slash collapsed in relative path")
        // مسیر امن عمیق پذیرفته می‌شود
        check(Safety.isSafeEntryPath("a/b/c.bin"), "deep safe path accepted")
        // مسیر نسبی بیش از ۴۰۰ کاراکتر رد می‌شود
        val longSeg = "y".repeat(60)
        check(Safety.sanitizeRelativePath((1..8).joinToString("/") { longSeg }) == null, "overlong relative path rejected")
    }

    /* ── پوشش Adversarial: مرزهای Hashing ────────────── */
    runGroup("hashing-edges") {
        // hex با حروف بزرگ پذیرفته و نرمال می‌شود
        val upper = Hashing.bytesToHex(ByteArray(32) { 0xAB.toByte() }).uppercase()
        check(Hashing.hexToBytes(upper)!!.all { it == 0xAB.toByte() }, "uppercase hex accepted")
        // طول فرد و کاراکتر غیرhex رد می‌شود
        check(Hashing.hexToBytes("abc") == null, "odd length rejected")
        check(Hashing.hexToBytes("zz".repeat(16)) == null, "non-hex rejected")
        // roundtrip کامل روی هر ۲۵۶ مقدار بایت
        val all = ByteArray(256) { it.toByte() }
        check(Hashing.hexToBytes(Hashing.bytesToHex(all))!!.contentEquals(all), "byte roundtrip 0..255")
        // اثر انگشت امضا: حروف کوچک/بزرگ ورودی بی‌اثر است
        val h = Hashing.sha256Hex("t".toByteArray())
        checkEq(Hashing.signerFingerprint(h), Hashing.signerFingerprint(h.uppercase()), "signer fingerprint case-insensitive")
        // اثر انگشت نشست به توکن کوتاه‌تر از ۸ بایت نمی‌دهد
        val shortThrew = try { Hashing.sessionFingerprint(ByteArray(7)); false } catch (e: IllegalArgumentException) { true }
        check(shortThrew, "session fingerprint rejects <8 byte token")
        // فقط ۸ بایت اول در اثر انگشت نشست نقش دارند
        val t1 = ByteArray(32) { 1 }
        val t2 = ByteArray(32) { 1 }.also { it[20] = 9 }
        checkEq(Hashing.sessionFingerprint(t1), Hashing.sessionFingerprint(t2), "fingerprint uses first 8 bytes only")
        // قالب اثر انگشت نشست روی ورودی‌های متنوع
        repeat(5) { i ->
            val fp = Hashing.sessionFingerprint(ByteArray(32) { (it * 31 + i).toByte() })
            check(Regex("[0-9A-F]{4}( [0-9A-F]{4}){3}").matches(fp), "fingerprint format stable #$i")
        }
        // هش فایل با هش بایت‌هایش یکی است
        val tmp = Files.createTempFile("rasana-hash", ".bin").toFile()
        try {
            tmp.writeBytes(all)
            checkEq(Hashing.sha256HexOfFile(tmp), Hashing.sha256Hex(all), "file hash equals byte hash")
        } finally {
            tmp.delete()
        }
    }

    /* ── پوشش Adversarial: مرزهای جفت‌سازی ───────────── */
    runGroup("pairing-edges") {
        // code6 روی توکن‌های متنوع: همیشه دقیقاً ۶ رقم ascii
        repeat(15) { i ->
            val s = PairingSession(PairMode.QR, ByteArray(32) { (it + i).toByte() }, 0L)
            check(Regex("\\d{6}").matches(s.code6()), "code6 6 digits #$i")
        }
        // توکن کوتاه‌تر از ۱۶ بایت رد می‌شود
        val shortThrew = try { PairingSession(PairMode.QR, ByteArray(15), 0L); false } catch (e: IllegalArgumentException) { true }
        check(shortThrew, "short token rejected")
        // کد همان توکن همیشه پایدار است
        val tok = ByteArray(32) { 3 }
        checkEq(PairingSession(PairMode.QR, tok, 0L).code6(), PairingSession(PairMode.QR, tok.copyOf(), 0L).code6(), "code6 deterministic per token")
        // محدودکنندهٔ تلاش با پنجرهٔ سفارشی
        val l2 = AttemptLimiter(maxAttempts = 2, windowMs = 1_000L)
        check(l2.tryAcquire(0L) && l2.tryAcquire(999L), "two attempts inside custom window")
        check(!l2.tryAcquire(1_000L), "third attempt blocked inside window")
        check(l2.tryAcquire(1_001L), "window resets right after windowMs")
        // انقضای جلسه دقیقاً روی مرز
        val s2 = PairingSession(PairMode.NEARBY, ByteArray(32), 100L, ttlMs = 50L)
        check(!s2.isExpired(150L), "not expired exactly at ttl boundary")
        check(s2.isExpired(151L), "expired just past ttl")
        // کارخانه با ورودی تصادفی تزریقی
        val made = PairingFactory.create(PairMode.QR, nowEpochMs = 5_000L, randomBytes = { n -> ByteArray(n) { 7 } })
        check(made.token.size == 32 && made.createdAtEpochMs == 5_000L, "factory builds session from injected bytes")
        checkEq(made.fingerprint(), Hashing.sessionFingerprint(made.token), "factory fingerprint delegates to Hashing")
    }

    /* ── پوشش Adversarial: مرزهای ChunkPlanner ───────── */
    runGroup("chunk-edges") {
        checkEq(ChunkPlanner.plan(1, 1024), listOf(ChunkRef(0, 0, 1)), "1-byte single chunk")
        checkEq(ChunkPlanner.plan(4 * 1024 * 1024, 4 * 1024 * 1024), listOf(ChunkRef(0, 0, 4 * 1024 * 1024)), "exact multiple = one chunk")
        val threw = try { ChunkPlanner.plan(10, 512); false } catch (e: IllegalArgumentException) { true }
        check(threw, "chunkBytes < 1024 rejected")
        val neg = try { ChunkPlanner.plan(-1); false } catch (e: IllegalArgumentException) { true }
        check(neg, "negative size rejected")
        val big = ChunkPlanner.plan(10L * 1024 * 1024, 1024 * 1024)
        check(big.size == 10 && big.sumOf { it.length } == 10 * 1024 * 1024, "10MB/1MB = 10 contiguous chunks")
        val odd = ChunkPlanner.plan(12_345_678, 4 * 1024 * 1024)
        check(odd.zipWithNext().all { (a, b) -> a.offset + a.length == b.offset }, "odd size contiguous")
        check(odd.sumOf { it.length } == 12_345_678, "odd size exact sum")
        // پیش‌فرض chunkBytes (۴ مگابایت)
        val def = ChunkPlanner.plan(10_000_000L)
        check(def.size == 3 && def.all { it.length <= ChunkPlanner.DEFAULT_CHUNK_BYTES }, "default chunk size honored (got=${def.size} chunks)")
    }

    /* ── پوشش Adversarial: دریافت با ورودی‌های خصمانه ── */
    runGroup("receive-adversarial") {
        // expectedSize منفی: بلافاصله overflow و بدون نوشتن
        run {
            val staged = File(Files.createTempDirectory("rasana-neg").toFile(), "n.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(byteArrayOf(1, 2)), staged, -5, Hashing.sha256Hex(ByteArray(0)))
            check(!r.verified && r.overflow, "negative expected overflows (got=$r)")
            check(!staged.exists() || staged.length() == 0L, "nothing written for negative expected")
        }
        // یک بایت بیشتر از ظرفیت بافر پیش‌فرض (128KB): overflow پس از پر شدن بافر
        run {
            val expected = 128 * 1024
            val data = ByteArray(expected + 1) { 7 }
            val staged = File(Files.createTempDirectory("rasana-bnd").toFile(), "b.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, expected.toLong(), Hashing.sha256Hex(ByteArray(expected) { 7 }))
            check(!r.verified && r.overflow, "one byte past capacity overflows (got=$r)")
            check(staged.length() == expected.toLong(), "overflow byte never written (len=${staged.length()})")
        }
        // هش غلط با طول درست: فقط hash-mismatch، نه overflow
        run {
            val data = ByteArray(2048) { 9 }
            val staged = File(Files.createTempDirectory("rasana-hm").toFile(), "h.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, 2048, "00".repeat(32))
            check(!r.verified && !r.overflow && r.transferred == 2048L, "wrong hash at exact size → mismatch only (got=$r)")
        }
        // رشتهٔ هش کوتاه/معیوب: بدون exception، فقط عدم تأیید
        run {
            val data = ByteArray(64) { 5 }
            val staged = File(Files.createTempDirectory("rasana-sh").toFile(), "s.bin")
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, 64, "00")
            check(!r.verified && !r.overflow && r.transferred == 64L, "short hash string → not verified, no throw (got=$r)")
        }
        // تک‌خواندن کوچک‌تر از 1MB: بدون رویداد پیشرفت (قرارداد حداقل 1MB)
        run {
            val data = ByteArray(500) { 1 }
            val staged = File(Files.createTempDirectory("rasana-pr").toFile(), "p.bin")
            val seen = mutableListOf<Long>()
            val r = receiveToStaged(java.io.ByteArrayInputStream(data), staged, 500, Hashing.sha256Hex(data), onProgress = { seen.add(it) })
            check(r.verified && seen.isEmpty(), "sub-1MB single read posts no progress (got=$seen)")
        }
        // پیشوند موجود + پیشرفت: digest پیشوند خوانده می‌شود و پست‌ها از مقدار موجود شروع می‌شوند
        run {
            val dir = Files.createTempDirectory("rasana-pre").toFile()
            val data = ByteArray(4 * 1024 * 1024) { (it % 251).toByte() }
            val staged = File(dir, "pre.bin")
            staged.writeBytes(data.copyOfRange(0, 2 * 1024 * 1024))
            val seen = mutableListOf<Long>()
            val r = receiveToStaged(java.io.ByteArrayInputStream(data, 2 * 1024 * 1024, 2 * 1024 * 1024), staged, data.size.toLong(), Hashing.sha256Hex(data), onProgress = { seen.add(it) })
            check(r.verified && seen.isNotEmpty() && seen.first() >= 3L * 1024 * 1024, "prefix digest + progress from existing (got=$seen)")
        }
    }

    /* ── پوشش Adversarial: مرزهای تسویه ─────────────── */
    runGroup("settlement-edges") {
        val emptyThrew = try {
            SessionSettlement.decide(0, emptyMap(), true, false, false, 0, 0); false
        } catch (e: IllegalArgumentException) { true }
        check(emptyThrew, "empty basket rejected")
        // شناسهٔ ناشناس در map شمرده نمی‌شود و سبد واقعی را تسویه نمی‌کند
        val d = SessionSettlement.decide(2, mapOf("ghost" to SessionSettlement.Ack.SAVED), true, true, false, 10_000, 9_000, 300_000)
        check(d is SessionSettlement.Decision.Wait, "unknown ack ids don't settle a real basket (got=$d)")
        // تایم‌اوت صفر با گیرندهٔ قدیمی: تسویهٔ فوری موفق
        val d2 = SessionSettlement.decide(1, emptyMap(), true, false, false, 9_000, 9_000, 0)
        check(d2 is SessionSettlement.Decision.Finish && d2.success && d2.kind == SessionSettlement.FinishKind.LEGACY_SUCCESS, "zero timeout settles legacy immediately (got=$d2)")
        // همهٔ ack ها منفی رسیده باشد: قطع ارتباط هم PARTIAL است نه unconfirmed
        val d3 = SessionSettlement.decide(2, mapOf("f1" to SessionSettlement.Ack.FAILED, "f2" to SessionSettlement.Ack.FAILED), true, true, disconnected = true, nowMs = 0, payloadsDoneAtMs = 0)
        check(d3 is SessionSettlement.Decision.Finish && !d3.success && d3.kind == SessionSettlement.FinishKind.PARTIAL_FAILURE, "all-acked failures → PARTIAL even on disconnect (got=$d3)")
        // شمارش‌های دقیق روی سبد ۴تایی
        val d4 = SessionSettlement.decide(4, mapOf("a" to SessionSettlement.Ack.SAVED, "b" to SessionSettlement.Ack.SAVED, "c" to SessionSettlement.Ack.FAILED, "d" to SessionSettlement.Ack.SAVED), true, true, false, 0, 0, 300_000)
        check(d4 is SessionSettlement.Decision.Finish && d4.saved == 3 && d4.failed == 1 && d4.unconfirmed == 0, "counts exact (got=$d4)")
        // پایداری پروتکل ack: دقیقاً دو وضعیت (دلیل شکست در پیام کنترلی file-failed است، نه در enum)
        checkEq(SessionSettlement.Ack.values().size, 2, "ack protocol has exactly two states")
        check(SessionSettlement.Ack.values().toSet() == setOf(SessionSettlement.Ack.SAVED, SessionSettlement.Ack.FAILED),
            "ack states are SAVED/FAILED")
    }

    /* ── پوشش Adversarial: بازسازی وضعیت گیرنده ─────── */
    runGroup("receiver-state") {
        val meta = FileItemMeta("f1", "x.bin", 1_000L, "00".repeat(32))
        // متادیتای نامعتبر رد می‌شود
        val negSize = try { FileItemMeta("f2", "y.bin", -1L, "00".repeat(32)); false } catch (e: IllegalArgumentException) { true }
        check(negSize, "negative size meta rejected")
        val badSha = try { FileItemMeta("f3", "z.bin", 1L, "abc"); false } catch (e: IllegalArgumentException) { true }
        check(badSha, "malformed sha meta rejected")
        val blankId = try { FileItemMeta(" ", "z.bin", 1L, "00".repeat(32)); false } catch (e: IllegalArgumentException) { true }
        check(blankId, "blank id meta rejected")
        // serialize ←→ deserialize چرخهٔ کامل
        val st = FileReceiverState(meta, chunkBytes = 256 * 1024)
        val plan = ChunkPlanner.plan(1_000L, 256 * 1024)
        st.applyChunk(plan[0])
        val round = FileReceiverState.deserialize(meta, 256 * 1024, st.serializeState())
        checkEq(round.receivedChunkCount, 1, "serialize roundtrip keeps count")
        check(round.missingChunks() == plan.drop(1), "missing chunks after roundtrip correct")
        // ایندکس خارج از محدوده در بازسازی رد می‌شود
        val oor = try { FileReceiverState.deserialize(meta, 256 * 1024, "999"); false } catch (e: IllegalArgumentException) { true }
        check(oor, "out-of-range restore index rejected")
        // رشتهٔ خراب (غیرعددی) crash نمی‌کند و به IAE تبدیل می‌شود
        val garbage = try { FileReceiverState.deserialize(meta, 256 * 1024, "abc"); false } catch (e: IllegalArgumentException) { true }
        check(garbage, "garbage state string rejected as IAE")
        // بازسازی خالی → هیچ چانکی دریافت نشده
        val empty = FileReceiverState.deserialize(meta, 256 * 1024, "")
        checkEq(empty.receivedChunkCount, 0, "empty state → zero received")
    }

    /* ── جریان ذخیره بدون Activity (یافتهٔ #7 — معیار پذیرش) ── */
    runGroup("save-attempt-flow") {
        val dir = Files.createTempDirectory("rasana-flow").toFile()
        try {
            val data = ByteArray(4096) { 42 }
            val meta = FileItemMeta("f1", "doc/report.bin", data.size.toLong(), Hashing.sha256Hex(data))
            val staged = File(dir, "report.bin")
            // (۱) دریافت + تأیید هش — receiveToStaged همان مرحلهٔ تأیید است
            val rr = receiveToStaged(java.io.ByteArrayInputStream(data), staged, data.size.toLong(), meta.sha256Hex)
            check(rr.verified && staged.exists(), "receive + confirm verified (got=$rr)")
            // (۲) شکست ذخیره → استیج سالم می‌ماند + دلیل ack = publish
            val fail1 = SaveAttempt.run(staged) { throw java.io.IOException("disk full") }
            check(fail1 is SaveAttempt.Result.Failed && fail1.reason == "publish" && fail1.stagedRetained,
                "save failure keeps staged with publish reason (got=$fail1)")
            check(staged.exists() && staged.length() == data.size.toLong(), "staged bytes intact after failure")
            // (۳) تلاش مجدد با انتشار سالم → موفق + حذف استیج
            val ok = SaveAttempt.run(staged) { "content://saved/1" }
            check(ok is SaveAttempt.Result.Saved && ok.value == "content://saved/1", "retry succeeds (got=$ok)")
            check(!staged.exists(), "staged removed only after success")
            // (۴) تلاش روی استیجِ حذف‌شده → شکست صادقانه با retained=false
            val gone = SaveAttempt.run(staged) { throw java.io.IOException("missing") }
            check(gone is SaveAttempt.Result.Failed && !gone.stagedRetained,
                "missing staged reported honestly (got=$gone)")
            // (۵) مسیر پوشهٔ خالی: شکست ساخت → حفظ نشانگر استیج
            val marker = File(dir, "emptydir.marker").apply { writeBytes(ByteArray(0)) }
            val dirFail = SaveAttempt.run(marker) { throw java.io.IOException("permission denied") }
            check(dirFail is SaveAttempt.Result.Failed && marker.exists(), "directory failure keeps staged marker")
        } finally {
            dir.deleteRecursively()
        }
    }

    // ── جمع‌بندی گزارش (یافتهٔ ۱۰): نتیجهٔ هر گروه + لیست شکست‌ها + exit code صادق ──
    println()
    groupResults.forEach { (n, ok) -> println(if (ok) "GROUP OK   - $n" else "GROUP FAIL - $n") }
    if (failures.isNotEmpty()) {
        println("---- failures ----")
        failures.forEach { println(it) }
        val failedGroups = groupResults.filter { !it.second }.map { it.first }
        println("FAILED: ${failures.size} check failure(s) in group(s): ${failedGroups.joinToString(", ")} - after $checks checks in ${groupResults.size} groups")
        exitProcess(1)
    }
    println("ALL $checks CORE CHECKS PASSED (${groupResults.size} groups)")
}
