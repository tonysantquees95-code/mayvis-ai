package com.tonimarques.sextafeira.vetorialkit

import android.content.SharedPreferences

/**
 * A SharedPreferences do app como [Guarda], mantendo o TIPO que o app já usava em cada chave:
 * se a chave era Boolean (ex.: "onboarding_visto"), continua Boolean (true = visto), para o código antigo
 * que lê com getBoolean não quebrar. Chaves novas viram Int, a não ser que estejam em [chavesBooleanas].
 */
class GuardaPreferencias(private val prefs: SharedPreferences, private val chavesBooleanas: Set<String> = emptySet()) : Guarda {
    override fun lerInt(chave: String): Int? = when (val v = prefs.all[chave]) {
        null -> null
        is Int -> v
        is Long -> v.toInt()
        is Boolean -> if (v) 1 else 0
        is String -> v.trim().toIntOrNull()
        is Float -> v.toInt()
        else -> null
    }

    override fun gravarInt(chave: String, valor: Int) {
        val e = prefs.edit()
        when (val atual = prefs.all[chave]) {
            is Boolean -> e.putBoolean(chave, valor > 0)
            is Long -> e.putLong(chave, valor.toLong())
            is String -> e.putString(chave, valor.toString())
            else -> if (atual == null && chave in chavesBooleanas) e.putBoolean(chave, valor > 0) else e.putInt(chave, valor)
        }
        e.apply()
    }
}
