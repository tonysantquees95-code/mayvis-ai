package com.tonimarques.sextafeira.vetorialkit

// Guarda pequena no aparelho. No Android é a SharedPreferences do app (GuardaPreferencias, na pasta android/):
// assim o kit usa as MESMAS chaves que o app já tinha, sem a pessoa perder o que já viu.
interface Guarda {
    fun lerInt(chave: String): Int?
    fun gravarInt(chave: String, valor: Int)
}

/** Guarda em memória, para testes. */
class GuardaEmMemoria(inicial: Map<String, Int> = emptyMap()) : Guarda {
    private val m = inicial.toMutableMap()
    override fun lerInt(chave: String): Int? = m[chave]
    override fun gravarInt(chave: String, valor: Int) {
        m[chave] = valor
    }
}
