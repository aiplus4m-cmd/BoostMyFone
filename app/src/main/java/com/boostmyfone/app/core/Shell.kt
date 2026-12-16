package com.boostmyfone.app.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

/**
 * Runs shell commands with ADB (shell user) privileges through Shizuku.
 * This is what makes real optimisation possible without root: force-stop,
 * disable apps, per-app cache clearing, access to Android/data, etc.
 */
object Shell {
    const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
    const val REQUEST_CODE = 4242

    data class Result(val code: Int, val out: String, val err: String) {
        val ok: Boolean get() = code == 0
    }

    fun isInstalled(ctx: Context): Boolean = AppScanner.isInstalled(ctx, SHIZUKU_PKG)

    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun ready(): Boolean = try {
        isRunning() && !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission() {
        try {
            if (isRunning() && !Shizuku.isPreV11()) Shizuku.requestPermission(REQUEST_CODE)
        } catch (_: Throwable) {
        }
    }

    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        ).apply { isAccessible = true }
    }

    suspend fun run(cmd: String): Result = withContext(Dispatchers.IO) {
        if (!ready()) return@withContext Result(-1, "", "Shizuku not ready")
        try {
            val p = newProcess.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            coroutineScope {
                val out = async { p.inputStream.bufferedReader().readText() }
                val err = async { p.errorStream.bufferedReader().readText() }
                val code = p.waitFor()
                Result(code, out.await(), err.await())
            }
        } catch (e: Throwable) {
            Result(-1, "", e.toString())
        }
    }

    /** Single-quote a value for sh. */
    fun q(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    private val pkgRegex = Regex("^[A-Za-z0-9_.]+$")
    private fun safe(pkg: String): String {
        require(pkgRegex.matches(pkg)) { "bad package name" }
        return pkg
    }

    suspend fun forceStop(pkg: String) = run("am force-stop ${safe(pkg)}")
    suspend fun disable(pkg: String) = run("pm disable-user --user 0 ${safe(pkg)}")
    suspend fun enable(pkg: String) = run("pm enable --user 0 ${safe(pkg)}")
    suspend fun uninstall(pkg: String) = run("pm uninstall ${safe(pkg)}")
    suspend fun clearData(pkg: String) = run("pm clear ${safe(pkg)}")
    suspend fun killAll() = run("am kill-all")
    suspend fun trimCaches() = run("pm trim-caches 999999M")

    /** Per-app cache clearing exists in the shell from Android 14. */
    val canClearAppCache: Boolean get() = Build.VERSION.SDK_INT >= 34

    suspend fun clearCache(pkg: String): Result {
        val r = run("pm clear --cache-only ${safe(pkg)}")
        // Some ROMs print "Failed"/"Unknown option" with exit code 0
        val text = (r.out + r.err).lowercase()
        return if (r.ok && !text.contains("unknown") && !text.contains("fail") && !text.contains("error")) r
        else r.copy(code = if (r.code == 0) 1 else r.code)
    }
}
