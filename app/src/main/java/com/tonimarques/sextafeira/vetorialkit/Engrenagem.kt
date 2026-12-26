package com.tonimarques.sextafeira.vetorialkit

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Regra do Toni: o ícone de Ajustes é uma engrenagem de verdade (8 dentes e furo no meio), nunca parecida com um sol.
// Geometria em 24x24 (igual a ICONES.engrenagem do kit TypeScript); o desenho Android fica em android/Icones.kt.
object VkEngrenagem {
    const val DENTES = 8
    const val RAIO_DENTE = 9.6f
    const val RAIO_CORPO = 7.2f
    const val RAIO_FURO = 3f

    /**
     * Contorno fechado (x, y) em 24x24: cada dente tem 2 pontos no alto (RAIO_DENTE) e 2 na base (RAIO_CORPO).
     * Dentes largos e retos, para não virar raio de sol.
     */
    fun contorno(dentes: Int = DENTES): List<Pair<Float, Float>> {
        val passo = 2 * PI / dentes
        val pts = mutableListOf<Pair<Float, Float>>()
        fun p(r: Float, a: Double) = Pair((12 + r * cos(a)).toFloat(), (12 + r * sin(a)).toFloat())
        for (i in 0 until dentes) {
            val c = i * passo - PI / 2
            pts += p(RAIO_CORPO, c - passo * 0.32)
            pts += p(RAIO_DENTE, c - passo * 0.2)
            pts += p(RAIO_DENTE, c + passo * 0.2)
            pts += p(RAIO_CORPO, c + passo * 0.32)
        }
        return pts
    }
}
