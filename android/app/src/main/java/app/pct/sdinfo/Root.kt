package app.pct.sdinfo

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/** One persistent root shell. Everything goes through text (binary data is moved with base64). */
class RootShell {
    private var proc: Process? = null
    private var out: OutputStreamWriter? = null
    private var inp: BufferedReader? = null

    @Synchronized
    fun open(): Boolean {
        if (proc != null) return true
        return try {
            val p = ProcessBuilder("su").redirectErrorStream(true).start()
            proc = p
            out = OutputStreamWriter(p.outputStream)
            inp = BufferedReader(InputStreamReader(p.inputStream), 1 shl 16)
            exec("id").contains("uid=0")
        } catch (e: Exception) {
            proc = null
            false
        }
    }

    /** Runs a command line and returns its output and exit code. */
    @Synchronized
    fun run(cmd: String): Pair<String, Int> {
        val o = out ?: return Pair("", -1)
        val i = inp ?: return Pair("", -1)
        val mark = "__END_" + System.nanoTime()
        o.write("$cmd\necho \"$mark\$?\"\n")
        o.flush()
        val sb = StringBuilder()
        while (true) {
            val line = i.readLine() ?: return Pair(sb.toString(), -1)
            if (line.startsWith(mark)) return Pair(sb.toString().trimEnd(), line.substring(mark.length).toIntOrNull() ?: -1)
            sb.append(line).append('\n')
        }
    }

    fun exec(cmd: String): String = run(cmd).first

    fun close() {
        try { out?.write("exit\n"); out?.flush() } catch (_: Exception) {}
        proc?.destroy()
        proc = null
    }
}

data class Dev(val name: String, val sizeBytes: Long, val model: String, val removable: Boolean, val type: String,
               val mountedSystem: Boolean) {
    val path get() = "/dev/block/$name"
    val safe get() = (removable || type == "SD") && !mountedSystem
    override fun toString() = "$name  ${model.ifBlank { "(unknown)" }}  ${fmt(sizeBytes)}" + if (safe) "" else "  [protected]"
}

fun fmt(b: Long): String {
    val u = arrayOf("B", "KB", "MB", "GB", "TB")
    var v = b.toDouble(); var i = 0
    while (v >= 1024 && i < u.size - 1) { v /= 1024; i++ }
    return if (i == 0) "$b B" else String.format("%.2f %s", v, u[i])
}

fun listDevices(sh: RootShell): List<Dev> {
    val mounts = sh.exec("cat /proc/mounts")
    val sys = mounts.lines().filter { l ->
        val f = l.split(" ")
        f.size > 1 && f[1] in setOf("/", "/data", "/system", "/vendor", "/product", "/system_ext", "/metadata")
    }.map { it.split(" ")[0] }
    val txt = sh.exec(
        "for d in /sys/block/*; do n=\${d##*/}; case \$n in loop*|ram*|dm-*|zram*|mtdblock*|*boot*|*rpmb*) continue;; esac; " +
            "echo \"\$n|\$(cat \$d/size 2>/dev/null)|\$(cat \$d/removable 2>/dev/null)|\$(cat \$d/device/model 2>/dev/null)|\$(cat \$d/device/type 2>/dev/null)\"; done"
    )
    val res = ArrayList<Dev>()
    for (l in txt.lines()) {
        val f = l.split("|")
        if (f.size < 5 || f[1].isBlank()) continue
        val size = (f[1].trim().toLongOrNull() ?: 0L) * 512
        if (size <= 0) continue
        val n = f[0]
        val sysMounted = sys.any { it.startsWith("/dev/block/$n") || it.contains("/$n") }
        res.add(Dev(n, size, f[3].trim(), f[2].trim() == "1", f[4].trim(), sysMounted))
    }
    return res
}
