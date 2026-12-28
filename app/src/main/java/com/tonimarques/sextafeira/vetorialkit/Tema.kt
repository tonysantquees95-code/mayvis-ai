package com.tonimarques.sextafeira.vetorialkit

import android.graphics.Color
import android.graphics.Typeface

/**
 * Cores das caixas do kit. Cada app passa as do PRÓPRIO tema (nada de cinza padrão do sistema),
 * igual às variáveis --vk-* do tema.css.
 */
data class VkTema(
    val fundo: Int = Color.parseColor("#08080F"),
    val painel: Int = Color.parseColor("#14141F"),
    val texto: Int = Color.parseColor("#F4F4FB"),
    val suave: Int = Color.parseColor("#B9B9D0"),
    val borda: Int = Color.argb(38, 255, 255, 255),
    val destaque: Int = Color.parseColor("#8B5CF6"),
    val sobreDestaque: Int = Color.WHITE,
    val novo: Int = destaque,
    val melhoria: Int = Color.parseColor("#EC6FD6"),
    val correcao: Int = Color.parseColor("#34D399"),
    /** segunda cor do botão principal (degradê); igual a [destaque] = cor lisa */
    val destaque2: Int = destaque,
    val raioDp: Int = 22,
    val fonte: Typeface? = null,
    val fonteTitulo: Typeface? = null,
    /** escurecimento atrás da caixa (0 a 1) */
    val veu: Float = 0.72f,
) {
    fun corDoSelo(tipo: String): Int = when (tipo) {
        "novo" -> novo
        "melhoria" -> melhoria
        "correcao" -> correcao
        else -> suave
    }

    companion object {
        /** Mesma cor com outra transparência (0 a 255). */
        fun comAlfa(cor: Int, alfa: Int): Int = Color.argb(alfa.coerceIn(0, 255), Color.red(cor), Color.green(cor), Color.blue(cor))

        /** Texto legível sobre [fundo] (fundo claro pede texto escuro). */
        fun textoSobre(fundo: Int): Int {
            val luz = (0.299 * Color.red(fundo) + 0.587 * Color.green(fundo) + 0.114 * Color.blue(fundo)) / 255.0
            return if (luz > 0.62) Color.parseColor("#12101C") else Color.WHITE
        }
    }
}
