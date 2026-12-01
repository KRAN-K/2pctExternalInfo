package app.pct.sdinfo

import android.util.Base64
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom

const val BLK = 4096

class StopReq : Exception()

class ValResult(
    val size: Long, val pos: LongArray, val st: Array<String>, val why: Array<String>, val stopped: Boolean,
    val restoreBad: Int, val real: Long, val level: String, val verdict: String, val wAvg: Double, val rAvg: Double,
)

fun valPositions(size: Long, want: Int, rnd: SecureRandom = SecureRandom()): LongArray {
    val blocks = size / BLK
    require(blocks >= 4) { "Drive too small" }
    val low = List(3) { 1 + rnd.nextInt(minOf(blocks - 2, (16L shl 20) / BLK).toInt().coerceAtLeast(1)).toLong() }
    val extra = HashSet<Long>()
    for (k in 24..49) for (b in low) { val v = b + (1L shl k) / BLK; if (v < blocks) extra.add(v) }
    val n = maxOf(2, minOf(want.toLong(), blocks - 1).toInt() - extra.size - low.size)
    val span = (blocks - 2).toDouble() / n
    val s = java.util.TreeSet<Long>()
    for (i in 0 until n) s.add(1 + ((i + rnd.nextDouble()) * span).toLong())
    s.add(blocks - 1); s.addAll(low); s.addAll(extra)
    return s.map { it * BLK }.toLongArray()
}

class Validator(private val sh: RootShell, private val dev: Dev, private val files: File,
                private val log: (String) -> Unit, private val progress: (Float, String) -> Unit,
                private val cell: (Int, String) -> Unit, private val stop: () -> Boolean) {
    val backup = File(files, "validate_backup.bin")
    private val patFile = File(files, "pat.bin")

    private fun readBlk(off: Long): ByteArray {
        val (o, rc) = sh.run("dd if=${dev.path} bs=$BLK skip=${off / BLK} count=1 2>/dev/null | base64 -w0")
        val b = Base64.decode(o.trim(), Base64.DEFAULT)
        if (rc != 0 || b.size != BLK) throw java.io.IOException("short read")
        return b
    }

    private fun writeBlk(off: Long, data: ByteArray) {
        FileOutputStream(patFile).use { it.write(data); it.fd.sync() }
        sh.run("chmod 644 ${patFile.absolutePath}")
        var rc = sh.run("dd if=${patFile.absolutePath} of=${dev.path} bs=$BLK seek=${off / BLK} count=1 conv=notrunc,fsync 2>/dev/null").second
        if (rc != 0) rc = sh.run("dd if=${patFile.absolutePath} of=${dev.path} bs=$BLK seek=${off / BLK} count=1 conv=notrunc 2>/dev/null; sync").second
        if (rc != 0) throw java.io.IOException("write failed")
    }

    private fun dropCaches() {
        sh.run("sync; blockdev --flushbufs ${dev.path} 2>/dev/null; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null")
    }

    fun run(samples: Int): ValResult {
        if (!dev.safe) throw IllegalStateException("Refusing: ${dev.name} is not a removable drive")
        val size = dev.sizeBytes
        val pos = valPositions(size, samples)
        val n = pos.size
        val st = Array(n) { "pend" }
        val why = Array(n) { "" }
        val wms = DoubleArray(n) { -1.0 }
        val rms = DoubleArray(n) { -1.0 }
        val orig = HashMap<Int, ByteArray>()
        val pat = HashMap<Int, ByteArray>()
        val wrote = ArrayList<Int>()
        val pairs = ArrayList<Long>()
        var stopped = false
        var restoreBad = 0
        fun set(i: Int, s: String, w: String = "") { st[i] = s; if (w.isNotEmpty()) why[i] = w; cell(i, s) }
        log("Testing $n spots of $BLK bytes over ${fmt(size)}.")
        try {
            for (i in 0 until n) {
                if (stop()) throw StopReq()
                set(i, "work")
                try { orig[i] = readBlk(pos[i]); set(i, "pend") } catch (e: java.io.IOException) { set(i, "bad", "cannot be read") }
                progress(0.15f * (i + 1) / n, "Saving original data")
            }
            DataOutputStream(FileOutputStream(backup)).use { d ->
                d.writeUTF("VALIBK2"); d.writeUTF(dev.path); d.writeLong(size); d.writeInt(orig.size)
                for (i in orig.keys.sorted()) { d.writeLong(pos[i]); d.write(orig[i]!!) }
                d.flush()
            }
            val keys = orig.keys.sorted()
            for ((k, i) in keys.withIndex()) {
                if (stop()) throw StopReq()
                val p = ByteArray(BLK); SecureRandom().nextBytes(p); pat[i] = p
                set(i, "work")
                val t0 = System.nanoTime()
                wrote.add(i)
                try { writeBlk(pos[i], p) } catch (e: java.io.IOException) { set(i, "bad", "cannot be written"); continue }
                wms[i] = (System.nanoTime() - t0) / 1e6
                progress(0.15f + 0.3f * (k + 1) / keys.size, "Writing test data")
            }
            dropCaches()
            Thread.sleep(300)
            val order = keys.filter { st[it] != "bad" }.shuffled()
            val byPat = HashMap<String, Int>()
            for ((i, p) in pat) byPat[Base64.encodeToString(p, Base64.NO_WRAP)] = i
            val found = HashMap<Int, Int?>()
            for ((k, i) in order.withIndex()) {
                if (stop()) throw StopReq()
                val t0 = System.nanoTime()
                val b = try { readBlk(pos[i]) } catch (e: java.io.IOException) { set(i, "bad", "read back failed"); continue }
                rms[i] = (System.nanoTime() - t0) / 1e6
                if (b.contentEquals(pat[i]!!)) set(i, "ok")
                else { found[i] = byPat[Base64.encodeToString(b, Base64.NO_WRAP)]; set(i, "bad", "wrong data came back") }
                progress(0.45f + 0.4f * (k + 1) / order.size, "Reading back")
            }
            for ((i, j) in found) if (j != null && j != i) {
                pairs.add(Math.abs(pos[i] - pos[j]))
                set(i, "wrap", "overwritten by the data written to spot $j")
                if (st[j] == "ok" || st[j] == "slow") set(j, "bad", "its data landed on spot $i: the drive wraps around")
            }
        } catch (e: StopReq) {
            stopped = true
            log("Stopped - restoring the original data...")
        } finally {
            for ((k, i) in wrote.withIndex()) {
                try { writeBlk(pos[i], orig[i]!!) } catch (e: Exception) { restoreBad++ }
                progress(0.85f + 0.15f * (k + 1) / maxOf(1, wrote.size), "Restoring original data")
            }
            dropCaches()
            for (i in wrote) try {
                if (!readBlk(pos[i]).contentEquals(orig[i]!!) && st[i] != "bad" && st[i] != "wrap") restoreBad++
            } catch (_: Exception) {}
            if (restoreBad == 0) backup.delete()
            else log("WARNING: $restoreBad spot(s) could not be restored. Backup kept - use Restore from backup.")
            patFile.delete()
        }
        val lat = (wms.toList() + rms.toList()).filter { it >= 0 }.sorted()
        val med = if (lat.isEmpty()) 0.0 else lat[lat.size / 2]
        for (i in 0 until n) if (st[i] == "ok" && (wms[i] > maxOf(1000.0, 12 * med) || rms[i] > maxOf(1000.0, 12 * med))) set(i, "slow", "unusually slow")
        val bad = (0 until n).filter { st[it] == "bad" || st[it] == "wrap" }
        val avg = { a: DoubleArray -> a.filter { it >= 0 }.let { if (it.isEmpty()) 0.0 else it.average() } }
        val real: Long; val level: String; val verdict: String
        if (stopped) { real = size; level = "warn"; verdict = "STOPPED - result is incomplete" }
        else if (bad.isEmpty()) { real = size; level = "good"; verdict = "GENUINE - all $n spots passed" }
        else {
            real = (bad.filter { st[it] == "bad" && !why[it].contains("wraps around") }.map { pos[it] } + pairs + size).min()
            level = "bad"; verdict = "FAKE OR FAULTY - claims ${fmt(size)}, only about ${fmt(real)} works"
        }
        return ValResult(size, pos, st, why, stopped, restoreBad, real, level, verdict, avg(wms), avg(rms))
    }

    fun restore(): Boolean {
        if (!backup.exists()) throw IllegalStateException("No backup saved")
        DataInputStream(FileInputStream(backup)).use { d ->
            if (d.readUTF() != "VALIBK2") throw IllegalStateException("Not a Validate backup")
            val path = d.readUTF(); val size = d.readLong(); val cnt = d.readInt()
            if (path != dev.path || size != dev.sizeBytes) throw IllegalStateException("This is not the drive the backup was made from. Nothing written.")
            var bad = 0
            val items = ArrayList<Pair<Long, ByteArray>>()
            repeat(cnt) { val o = d.readLong(); val b = ByteArray(BLK); d.readFully(b); items.add(Pair(o, b)) }
            for ((k, it) in items.withIndex()) {
                try { writeBlk(it.first, it.second) } catch (e: Exception) { bad++ }
                progress((k + 1f) / items.size, "Restoring")
            }
            dropCaches()
            for (it in items) try { if (!readBlk(it.first).contentEquals(it.second)) bad++ } catch (_: Exception) { bad++ }
            if (bad == 0) { backup.delete(); log("Restored ${items.size} spots. Backup deleted."); return true }
            log("$bad spots could not be restored; backup kept."); return false
        }
    }
}

fun valReport(r: ValResult, name: String): String {
    val sb = StringBuilder()
    sb.appendLine("2%SDinfo (Android) - Validate report"); sb.appendLine("Drive: $name")
    sb.appendLine("Reported capacity: ${fmt(r.size)}"); sb.appendLine("Spots: ${r.pos.size} x $BLK bytes")
    sb.appendLine("Passed: ${r.st.count { it == "ok" || it == "slow" }}  Failed: ${r.st.count { it == "bad" }}  Overwritten: ${r.st.count { it == "wrap" }}  Slow: ${r.st.count { it == "slow" }}")
    sb.appendLine("Latency (incl. shell overhead): write %.1f ms, read %.1f ms".format(r.wAvg, r.rAvg))
    sb.appendLine("Original data: " + if (r.restoreBad > 0) "NOT fully restored (${r.restoreBad})" else "restored")
    sb.appendLine("VERDICT: ${r.verdict}")
    var c = 0
    for (i in r.pos.indices) if ((r.st[i] == "bad" || r.st[i] == "wrap") && c++ < 10) sb.appendLine("  at ${fmt(r.pos[i])}: ${r.why[i]}")
    return sb.toString()
}
