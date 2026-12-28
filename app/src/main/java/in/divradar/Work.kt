package `in`.divradar

import android.app.*
import android.content.*
import `in`.divradar.R
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.time.*

fun schedule(c: Context) {
    val now = ZonedDateTime.now(IST)
    val next = (0L..7L).asSequence().map { now.toLocalDate().plusDays(it) }
        .filter { it.dayOfWeek.value <= 5 }
        .flatMap { d -> (9..15).asSequence().map { d.atTime(it, 30).atZone(IST) } }
        .first { it.isAfter(now) }
    val am = c.getSystemService(AlarmManager::class.java)
    val pi = PendingIntent.getBroadcast(c, 1, Intent(c, Tick::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val at = next.toInstant().toEpochMilli()
    if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
}

class Tick : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) WorkManager.getInstance(c).enqueue(
            OneTimeWorkRequestBuilder<ScanWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        schedule(c)
    }
}

class ScanWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result = try {
        val old = load(applicationContext).associate { it.symbol to (it.score < 0) }
        val fresh = scan(applicationContext).filter { old[it.symbol] == null || (it.score < 0 && old[it.symbol] == false) }
        if (fresh.isNotEmpty()) notify(applicationContext, fresh)
        Result.success()
    } catch (e: Exception) { if (runAttemptCount < 2) Result.retry() else Result.failure() }
}

fun notify(c: Context, list: List<Pick>) {
    val nm = c.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("picks", "Stock alerts", NotificationManager.IMPORTANCE_DEFAULT))
    val body = list.take(6).joinToString("\n") { "${it.symbol} ${"%.1f".format(it.yld)}% · ${it.verdict}" }
    val open = Intent(c, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val tap = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    runCatching {
        nm.notify(1, NotificationCompat.Builder(c, "picks").setSmallIcon(R.drawable.fg)
            .setContentTitle("DivRadar: ${list.size} new alert(s)").setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(tap).setAutoCancel(true).build())
    }
}
