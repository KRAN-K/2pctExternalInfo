package app.pct.sdinfo

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.*
import kotlin.concurrent.thread

class CellView(c: Context) : View(c) {
    var cells: Array<String> = emptyArray()
    private val p = Paint()
    private val col = mapOf("pend" to "#8a8f98", "work" to "#3b82c4", "ok" to "#2e9e4f", "bad" to "#d33a3a", "wrap" to "#e08a1e", "slow" to "#d6c21f")
    override fun onDraw(c: Canvas) {
        val n = cells.size
        if (n == 0) return
        val w = width.toFloat(); val h = height.toFloat()
        val cols = maxOf(1, Math.sqrt(w * n / h.toDouble()).toInt())
        val rows = (n + cols - 1) / cols
        val cw = w / cols; val ch = h / rows
        for (i in 0 until n) {
            p.color = Color.parseColor(col[cells[i]] ?: "#888888")
            val x = (i % cols) * cw; val y = (i / cols) * ch
            c.drawRect(x + 1, y + 1, x + cw - 1, y + ch - 1, p)
        }
    }
}

class MainActivity : Activity() {
    private val sh = RootShell()
    private val ui = Handler(Looper.getMainLooper())
    private var devs: List<Dev> = emptyList()
    private lateinit var spinner: Spinner
    private lateinit var log: TextView
    private lateinit var bar: ProgressBar
    private lateinit var verdict: TextView
    private lateinit var cellView: CellView
    private lateinit var info: TextView
    private lateinit var speedOut: TextView
    private lateinit var sampleSpin: Spinner
    private lateinit var imgPath: EditText
    private val panels = ArrayList<View>()
    @Volatile private var stopFlag = false
    @Volatile private var busy = false
    private var lastReport = ""

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun say(m: String) = ui.post { log.append(m + "\n") }
    private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }
    private fun cur(): Dev? = devs.getOrNull(spinner.selectedItemPosition)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8)) }
        root.addView(TextView(this).apply { text = "2%SDinfo  -  needs root"; textSize = 18f })
        val top = LinearLayout(this)
        spinner = Spinner(this)
        top.addView(spinner, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(btn("Refresh") { refresh() })
        root.addView(top)
        val tabs = LinearLayout(this)
        root.addView(tabs)
        val frame = FrameLayout(this)
        root.addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        root.addView(bar)
        log = TextView(this).apply { textSize = 11f; typeface = android.graphics.Typeface.MONOSPACE }
        val sc = ScrollView(this).apply { addView(log) }
        root.addView(sc, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)))
        sc.viewTreeObserver.addOnGlobalLayoutListener { sc.fullScroll(View.FOCUS_DOWN) }

        // --- Info
        info = TextView(this).apply { textSize = 14f }
        val pInfo = ScrollView(this).apply { addView(info) }
        // --- Validate
        val pVal = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pVal.addView(TextView(this).apply {
            text = "Checks that the drive really holds what it claims. Unmount it in Android's storage settings first. Original data is saved, then restored."
            textSize = 12f
        })
        sampleSpin = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Fast - 576 spots", "Thorough - 2304 spots", "Extreme - 9216 spots"))
        }
        pVal.addView(sampleSpin)
        val vb = LinearLayout(this)
        vb.addView(btn("Start") { startValidate() })
        vb.addView(btn("Stop") { stopFlag = true })
        vb.addView(btn("Restore") { restoreBackup() })
        vb.addView(btn("Share report") { shareReport() })
        pVal.addView(vb)
        cellView = CellView(this)
        pVal.addView(cellView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        verdict = TextView(this).apply { textSize = 16f; text = "Pick a removable drive and press Start." }
        pVal.addView(verdict)
        pVal.addView(TextView(this).apply { text = "grey wait / blue work / green good / red bad / orange overwritten / yellow slow"; textSize = 10f })
        // --- Speed
        val pSpeed = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pSpeed.addView(btn("Run read-speed test") { speedTest() })
        speedOut = TextView(this).apply { textSize = 14f }
        pSpeed.addView(speedOut)
        // --- Image
        val pImg = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pImg.addView(TextView(this).apply { text = "Image file (e.g. /sdcard/Download/raspios.img - already unzipped):" })
        imgPath = EditText(this).apply { setText("/sdcard/Download/") }
        pImg.addView(imgPath)
        pImg.addView(btn("Write image to drive (ERASES IT)") { writeImage() })
        pImg.addView(btn("Verify drive against image") { verifyImage() })
        pImg.addView(btn("Read drive into an image file") { readImage() })

        val names = listOf("Info", "Validate", "Speed", "Image")
        val views = listOf(pInfo, pVal, pSpeed, pImg)
        for ((i, v) in views.withIndex()) { frame.addView(v); panels.add(v); v.visibility = if (i == 0) View.VISIBLE else View.GONE }
        for ((i, n) in names.withIndex()) tabs.addView(btn(n) { panels.forEachIndexed { k, p -> p.visibility = if (k == i) View.VISIBLE else View.GONE } },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        setContentView(root)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { showInfo() }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        refresh()
    }

    private fun refresh() {
        thread {
            if (!sh.open()) { say("No root access. Allow it in your root manager (Magisk / KernelSU) and press Refresh."); return@thread }
            val l = listDevices(sh)
            ui.post {
                devs = l.sortedByDescending { it.safe }
                spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, devs.map { it.toString() })
                if (devs.isEmpty()) say("No drives found.")
                showInfo()
            }
        }
    }

    private fun showInfo() {
        val d = cur() ?: return
        info.text = "Device: ${d.path}\nModel: ${d.model}\nSize: ${fmt(d.sizeBytes)} (${d.sizeBytes} bytes)\nBus type: ${d.type.ifBlank { "n/a" }}\n" +
            "Removable: ${d.removable}\nStatus: " + if (d.safe) "removable - can be tested" else "PROTECTED (internal or in use by Android)"
        thread {
            val parts = sh.exec("ls /sys/block/${d.name} | grep '^${d.name}' ; cat /proc/mounts | grep /dev/block/${d.name}")
            ui.post { info.append("\n\nPartitions / mounts:\n$parts") }
        }
    }

    private fun begin(): Dev? {
        if (busy) { say("Busy - wait or press Stop."); return null }
        val d = cur() ?: run { say("No drive selected."); return null }
        if (!d.safe) { say("Refusing: ${d.name} is not a removable drive."); return null }
        return d
    }

    private fun confirm(msg: String, expect: String?, then: () -> Unit) {
        val et = EditText(this)
        val b = AlertDialog.Builder(this).setTitle("Confirm").setMessage(msg + if (expect != null) "\n\nType  $expect  to continue:" else "")
        if (expect != null) b.setView(et)
        b.setPositiveButton("OK") { _, _ -> if (expect == null || et.text.toString().trim() == expect) then() else say("Cancelled - text did not match.") }
        b.setNegativeButton("Cancel", null).show()
    }

    private fun job(fn: () -> Unit) {
        busy = true; stopFlag = false
        thread {
            try { fn() } catch (e: Exception) { say("ERROR: ${e.message}") }
            busy = false
            ui.post { bar.progress = 0 }
        }
    }

    private fun validator(d: Dev) = Validator(sh, d, filesDir, ::say,
        { f, _ -> ui.post { bar.progress = (f * 100).toInt() } },
        { i, s -> ui.post { if (i < cellView.cells.size) { cellView.cells[i] = s; cellView.invalidate() } } },
        { stopFlag })

    private fun startValidate() {
        val d = begin() ?: return
        if (java.io.File(filesDir, "validate_backup.bin").exists()) { say("An earlier run did not finish. Press Restore first."); return }
        val n = listOf(576, 2304, 9216)[sampleSpin.selectedItemPosition]
        confirm("Test ${d.name} (${fmt(d.sizeBytes)})? Random data is written temporarily and your data is put back. Do not unplug the drive.", null) {
            job {
                val v = validator(d)
                ui.post { cellView.cells = Array(n) { "pend" }; cellView.invalidate(); verdict.text = "Working..." }
                val r = v.run(n)
                lastReport = valReport(r, d.toString())
                ui.post { cellView.cells = r.st; cellView.invalidate(); verdict.text = r.verdict }
                say(lastReport)
            }
        }
    }

    private fun restoreBackup() {
        val d = begin() ?: return
        job { val ok = validator(d).restore(); ui.post { verdict.text = if (ok) "Original data restored." else "Restore incomplete - see log." } }
    }

    private fun shareReport() {
        if (lastReport.isEmpty()) { say("No report yet."); return }
        startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, lastReport) }, "Share report"))
    }

    private fun speedTest() {
        val d = begin() ?: return
        job {
            val mb = 64
            val sb = StringBuilder()
            for ((label, frac) in listOf("start" to 0.0, "middle" to 0.5, "end" to 0.98)) {
                sh.run("sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null")
                val skip = ((d.sizeBytes * frac) / (1 shl 20)).toLong()
                val t0 = System.nanoTime()
                sh.run("dd if=${d.path} of=/dev/null bs=1M skip=$skip count=$mb 2>/dev/null")
                val s = (System.nanoTime() - t0) / 1e9
                sb.append("Read at $label: %.1f MB/s\n".format(mb / s))
                ui.post { speedOut.text = sb.toString() }
                ui.post { bar.progress = (frac * 100).toInt() }
            }
        }
    }

    private fun writeImage() {
        val d = begin() ?: return
        val img = imgPath.text.toString().trim()
        confirm("ERASE ${d.name} (${fmt(d.sizeBytes)}) and write $img to it?", d.name) {
            job {
                val sizeStr = sh.exec("stat -c %s '$img' 2>/dev/null").trim()
                val size = sizeStr.toLongOrNull() ?: throw IllegalStateException("Cannot read $img")
                if (size > d.sizeBytes) throw IllegalStateException("Image is larger than the drive")
                say("Writing ${fmt(size)} ...")
                sh.run("umount ${d.path}* 2>/dev/null")
                val chunk = 4L shl 20
                var done = 0L; var i = 0L
                while (done < size) {
                    if (stopFlag) { say("Stopped."); return@job }
                    val (_, rc) = sh.run("dd if='$img' of=${d.path} bs=4M skip=$i seek=$i count=1 conv=notrunc 2>/dev/null")
                    if (rc != 0) throw IllegalStateException("Write error at ${fmt(done)}")
                    done += chunk; i++
                    ui.post { bar.progress = (minOf(done, size) * 100 / size).toInt() }
                }
                sh.run("sync; blockdev --rereadpt ${d.path} 2>/dev/null")
                say("Written. Verifying...")
                val ok = sh.run("cmp -n $size '$img' ${d.path}").second == 0
                say(if (ok) "DONE: verified OK." else "VERIFY FAILED - the drive does not match the image.")
            }
        }
    }

    private fun verifyImage() {
        val d = begin() ?: return
        val img = imgPath.text.toString().trim()
        job {
            val size = sh.exec("stat -c %s '$img' 2>/dev/null").trim().toLongOrNull() ?: throw IllegalStateException("Cannot read $img")
            sh.run("echo 3 > /proc/sys/vm/drop_caches 2>/dev/null")
            say(if (sh.run("cmp -n $size '$img' ${d.path}").second == 0) "Drive matches the image." else "Drive does NOT match the image.")
        }
    }

    private fun readImage() {
        val d = begin() ?: return
        val out = imgPath.text.toString().trim().let { if (it.endsWith("/")) it + d.name + ".img" else it }
        confirm("Copy all of ${d.name} (${fmt(d.sizeBytes)}) to $out ? Needs that much free space.", null) {
            job {
                val chunk = 4L shl 20
                val total = (d.sizeBytes + chunk - 1) / chunk
                sh.run("rm -f '$out'")
                for (i in 0 until total) {
                    if (stopFlag) { say("Stopped."); return@job }
                    val (_, rc) = sh.run("dd if=${d.path} of='$out' bs=4M skip=$i seek=$i count=1 conv=notrunc 2>/dev/null")
                    if (rc != 0) throw IllegalStateException("Read error at chunk $i")
                    if (i % 8L == 0L) ui.post { bar.progress = (i * 100 / total).toInt() }
                }
                say("DONE: $out")
            }
        }
    }

    override fun onDestroy() { super.onDestroy(); sh.close() }
}
