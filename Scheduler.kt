package com.example.wapianifica

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.*
import android.net.Uri
import android.os.PowerManager

object Scheduler {
    private fun pi(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id, Intent(c, SendReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT)

    fun schedule(c: Context, m: Msg) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pi(c, m.id))
        if (!m.enabled) return
        val t = m.nextAfterNow()
        if (t <= System.currentTimeMillis()) return
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi(c, m.id))
    }

    fun cancel(c: Context, id: Int) =
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(c, id))

    fun rescheduleAll(c: Context) = Store.all(c).forEach { schedule(c, it) }
}

class SendReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(ctx: Context, i: Intent) {
        val m = Store.get(ctx, i.getIntExtra("id", -1)) ?: return
        if (!m.enabled) return

        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE, "wapianifica:invio").acquire(20_000)

        val url = "https://wa.me/${m.cleanPhone()}?text=${Uri.encode(m.finalText())}"
        val wa = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull {
            try { ctx.packageManager.getPackageInfo(it, 0); true } catch (e: Exception) { false }
        }
        if (pkg != null) wa.setPackage(pkg)
        ctx.startActivity(wa)

        // Ripianifica se ripetuto, altrimenti disattiva
        if (m.repeat == 0) Store.update(ctx, m.copy(enabled = false))
        else {
            val n = m.copy(time = m.nextAfterNow().let { if (it <= System.currentTimeMillis() + 1000) it + (if (m.repeat == 1) 86_400_000L else 7 * 86_400_000L) else it })
            Store.update(ctx, n); Scheduler.schedule(ctx, n)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) = Scheduler.rescheduleAll(ctx)
}
