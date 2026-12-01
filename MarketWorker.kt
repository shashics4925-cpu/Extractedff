package com.dailyalarm.marketwatch

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalTime
import java.time.ZoneId
import org.json.JSONObject

class MarketWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val zone = ZoneId.of("Asia/Kolkata")
        val now = java.time.ZonedDateTime.now(zone)
        val date = now.toLocalDate().toString()
        val time = now.toLocalTime()
        if (now.dayOfWeek.value > 5) return Result.success()

        val prefs = applicationContext.getSharedPreferences("marketwatch", Context.MODE_PRIVATE)
        val slot = when {
            time >= LocalTime.of(9, 15) && time < LocalTime.of(10, 15) -> "0915"
            time >= LocalTime.of(13, 15) && time < LocalTime.of(14, 15) -> "1315"
            prefs.getBoolean("closing_enabled", true) && time >= LocalTime.of(15, 30) && time < LocalTime.of(16, 15) -> "1530"
            else -> null
        } ?: return Result.success()
        if (prefs.getString("sent_$slot", "") == date) return Result.success()

        val symbols = mutableListOf("^NSEI", "^NSEBANK", "NIFTY_FIN_SERVICE.NS", "NIFTYALPHA50.NS", "^INDIAVIX", "^BSESN", "BTC-USD")
        symbols.addAll((1..5).mapNotNull { prefs.getString("stock$it", "")?.trim()?.takeIf { it.isNotBlank() } })
        val report = StringBuilder("Market Watch • ${slot} IST\n\n")
        symbols.forEach { report.append(fetchSummary(it)).append("\n\n") }
        Notifier.show(applicationContext, if (slot == "0915") 101 else if (slot == "1315") 102 else 103, "Market Watch report", report.toString())
        prefs.edit().putString("sent_$slot", date).apply()
        return Result.success()
    }

    private fun fetchSummary(symbol: String): String {
        return try {
            val safe = java.net.URLEncoder.encode(symbol, "UTF-8")
            val c = URL("https://query1.finance.yahoo.com/v8/finance/chart/$safe?range=5d&interval=1h").openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "Mozilla/5.0")
            c.connect()
            try {
                val json = JSONObject(c.inputStream.bufferedReader().readText()).getJSONObject("chart").getJSONArray("result").getJSONObject(0)
                val q = json.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0)
                val closes = q.getJSONArray("close")
                val highs = q.getJSONArray("high")
                val lows = q.getJSONArray("low")
                val close = mutableListOf<Double>(); val hi = mutableListOf<Double>(); val lo = mutableListOf<Double>()
                for (i in 0 until closes.length()) {
                    if (!closes.isNull(i) && !highs.isNull(i) && !lows.isNull(i)) {
                        close.add(closes.getDouble(i)); hi.add(highs.getDouble(i)); lo.add(lows.getDouble(i))
                    }
                }
                if (close.size < 15) return "$symbol: Data unavailable (not enough history for RSI/Ichimoku calculations)"
                val meta = json.getJSONObject("meta")
                val last = meta.optDouble("regularMarketPrice", close.last()).takeIf { it.isFinite() && it > 0 } ?: close.last()
                val prev = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", close[close.size - 2])).takeIf { it.isFinite() && it > 0 } ?: close[close.size - 2]
                val delta = last - prev; val pct = delta / prev * 100.0
                val rsi = Indicators.rsi(close); val (tenkan, kijun, cloud) = Indicators.ichimoku(hi, lo)
                val trend = if (tenkan != null && kijun != null && cloud != null) {
                    when { last > cloud && tenkan > kijun -> "BULLISH"; last < cloud && tenkan < kijun -> "BEARISH"; else -> "NEUTRAL" }
                } else "NEUTRAL"
                "$symbol  ${"%.2f".format(last)} (${if (delta >= 0) "+" else ""}${"%.2f".format(delta)}, ${"%.2f".format(pct)}% vs prev close)\nRSI14: ${rsi?.let { "%.1f".format(it) } ?: "n/a"} | Tenkan: ${tenkan?.let { "%.2f".format(it) } ?: "n/a"} | Kijun: ${kijun?.let { "%.2f".format(it) } ?: "n/a"} | Cloud mid: ${cloud?.let { "%.2f".format(it) } ?: "n/a"} | $trend"
            } finally { c.disconnect() }
        } catch (e: Exception) { "$symbol: Feed error (${e.javaClass.simpleName})" }
    }
}
