package com.example.wapianifica

import android.app.Activity
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager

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
                PowerManager.ON_AFTER_RELEASE, "wapianifica:invio").acquire(30_000)

        // Prima apre una schermata dell'app che toglie lo scorrimento, poi WhatsApp
        ctx.startActivity(Intent(ctx, LaunchActivity::class.java)
            .putExtra("id", m.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

        if (m.repeat == 0) Store.update(ctx, m.copy(enabled = false))
        else {
            val step = if (m.repeat == 1) 86_400_000L else 7 * 86_400_000L
            var t = m.nextAfterNow()
            if (t <= System.currentTimeMillis() + 1000) t += step
            val n = m.copy(time = t)
            Store.update(ctx, n); Scheduler.schedule(ctx, n)
        }
    }
}

class LaunchActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        val m = Store.get(this, intent.getIntExtra("id", -1))
        if (m == null) { finish(); return }
        val kg = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (kg.isKeyguardLocked) {
            kg.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = openWa(m)
                override fun onDismissError() = openWa(m)
                override fun onDismissCancelled() = openWa(m)
            })
        } else openWa(m)
    }

    private fun openWa(m: Msg) {
        val url = "https://wa.me/${m.cleanPhone()}?text=${Uri.encode(m.finalText())}"
        val wa = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        val pkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull {
            try { packageManager.getPackageInfo(it, 0); true } catch (e: Exception) { false }
        }
        if (pkg != null) wa.setPackage(pkg)
        startActivity(wa)
        finish()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) = Scheduler.rescheduleAll(ctx)
}
