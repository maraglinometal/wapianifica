package com.example.wapianifica

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** repeat: 0 = una volta, 1 = ogni giorno, 2 = ogni settimana */
data class Msg(
    val id: Int, val name: String, val nick: String, val phone: String,
    val text: String, val time: Long, val repeat: Int, val enabled: Boolean = true
) {
    /** {nome} diventa il soprannome (es. Lello); se vuoto, il nome completo */
    fun finalText() = text.replace("{nome}", nick.ifBlank { name })

    fun cleanPhone(): String {
        var p = phone.filter { it.isDigit() }
        if (p.startsWith("00")) p = p.substring(2)
        if (p.length == 10 && p.startsWith("3")) p = "39$p"
        return p
    }

    fun nextAfterNow(): Long {
        var t = time
        val step = if (repeat == 1) 86_400_000L else 7 * 86_400_000L
        if (repeat == 0) return t
        while (t <= System.currentTimeMillis()) t += step
        return t
    }
}

object Store {
    private fun sp(c: Context) = c.getSharedPreferences("msgs", Context.MODE_PRIVATE)

    fun all(c: Context): List<Msg> {
        val a = JSONArray(sp(c).getString("l", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Msg(o.getInt("id"), o.getString("name"), o.getString("nick"), o.getString("phone"),
                o.getString("text"), o.getLong("time"), o.getInt("repeat"), o.getBoolean("on"))
        }.sortedBy { it.time }
    }

    fun save(c: Context, l: List<Msg>) {
        val a = JSONArray()
        l.forEach {
            a.put(JSONObject().put("id", it.id).put("name", it.name).put("nick", it.nick)
                .put("phone", it.phone).put("text", it.text).put("time", it.time)
                .put("repeat", it.repeat).put("on", it.enabled))
        }
        sp(c).edit().putString("l", a.toString()).apply()
    }

    fun get(c: Context, id: Int) = all(c).firstOrNull { it.id == id }
    fun update(c: Context, m: Msg) = save(c, all(c).filter { it.id != m.id } + m)
    fun delete(c: Context, id: Int) = save(c, all(c).filter { it.id != id })
    fun newId(c: Context) = (all(c).maxOfOrNull { it.id } ?: 0) + 1
}
