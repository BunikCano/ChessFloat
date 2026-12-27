package com.chessfloat

import android.content.Context
import android.os.Build
import java.io.*

data class EngineResult(val bestMove: String, val info: String)

class StockfishEngine(context: Context) {
    private val binary = File(context.filesDir, "stockfish")
    private val process: Process
    private val input: BufferedWriter
    private val output: BufferedReader

    init {
        val assetName = when {
            Build.SUPPORTED_ABIS.any { it == "arm64-v8a" } -> "stockfish-arm64"
            Build.SUPPORTED_ABIS.any { it == "armeabi-v7a" } -> "stockfish-armv7"
            else -> throw IOException("Bu telefonun işlemci mimarisi desteklenmiyor: ${Build.SUPPORTED_ABIS.joinToString()}")
        }
        context.assets.open(assetName).use { src ->
            FileOutputStream(binary).use { dst -> src.copyTo(dst) }
        }
        check(binary.setExecutable(true, true)) { "Motor dosyası çalıştırılabilir yapılamadı" }
        process = ProcessBuilder(binary.absolutePath).directory(context.filesDir).redirectErrorStream(true).start()
        input = BufferedWriter(OutputStreamWriter(process.outputStream))
        output = BufferedReader(InputStreamReader(process.inputStream))
        send("uci"); waitFor("uciok", 15000)
        send("isready"); waitFor("readyok", 15000)
        send("setoption name Threads value 1")
        send("setoption name Hash value 64")
    }

    @Synchronized fun analyze(fen: String, depth: Int): EngineResult {
        send("position fen $fen")
        send("go depth $depth")
        var best = ""
        var info = "Analiz tamamlandı"
        val deadline = System.currentTimeMillis() + 90000
        while (System.currentTimeMillis() < deadline) {
            val line = output.readLine() ?: throw IOException("Stockfish bağlantısı kesildi")
            if (line.startsWith("info ")) {
                val d = Regex("\\bdepth (\\d+)").find(line)?.groupValues?.get(1)
                val score = Regex("\\bscore (cp|mate) (-?\\d+)").find(line)
                val pv = Regex("\\bpv (.+)$").find(line)?.groupValues?.get(1)
                if (d != null) {
                    val scoreText = score?.let {
                        if (it.groupValues[1] == "mate") "Mat ${it.groupValues[2]}"
                        else "Değerlendirme %.2f".format(it.groupValues[2].toInt() / 100.0)
                    } ?: ""
                    info = "Derinlik $d · $scoreText" + (pv?.let { " · Devam: $it" } ?: "")
                }
            } else if (line.startsWith("bestmove ")) {
                best = line.split(" ").getOrNull(1) ?: ""
                break
            }
        }
        if (best.isBlank()) throw IOException("Motor zamanında yanıt vermedi")
        return EngineResult(best, info)
    }

    private fun send(s: String) { input.write(s); input.newLine(); input.flush() }
    private fun waitFor(token: String, timeout: Long) {
        val end = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < end) {
            if (output.readLine()?.contains(token) == true) return
        }
        throw IOException("Motor zaman aşımı: $token")
    }
    @Synchronized fun close() {
        try { send("quit") } catch (_: Exception) {}
        try { process.destroy() } catch (_: Exception) {}
    }
}
