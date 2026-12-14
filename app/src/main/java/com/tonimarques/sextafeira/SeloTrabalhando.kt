package com.tonimarques.sextafeira

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.provider.Settings
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Selo de "trabalhando": a esfera de pontos do ícone da Mayvis AI em miniatura, girando devagar,
 * "respirando" e com os pontos acendendo em sequência (como o indicador do Claude e do Muse).
 * Fica no cabeçalho, no lugar da linha pequena embaixo do nome, só enquanto ela pensa.
 * O desenho e o ritmo (ciclo de 1,6 s) são os mesmos do selo da web/Windows e das ilhas da suíte.
 * Com "remover animações" ligado no aparelho, fica parado (só os pontos, sem giro).
 */
class SeloTrabalhando(context: Context) : View(context) {

    /** Cor do tema (a mesma do título). */
    var cor: Int = Color.parseColor("#B98CFF")
        set(valor) { field = valor; invalidate() }

    var ativo = false
        set(valor) {
            if (field == valor) return
            field = valor
            if (valor) { inicio = System.nanoTime(); visibility = VISIBLE; invalidate() } else visibility = GONE
        }

    private val pPonto = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pBrilho = Paint(Paint.ANTI_ALIAS_FLAG)
    private var inicio = System.nanoTime()

    private val esfera = Array(N) { i ->
        val y = 1f - (i / (N - 1f)) * 2f
        val r = sqrt(1f - y * y)
        val t = i * 2.399963f
        floatArrayOf(cos(t) * r, y, sin(t) * r)
    }

    init {
        visibility = GONE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO // o texto ao lado já diz o que ela faz
    }

    private fun semMovimento(): Boolean = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (_: Exception) { false }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!ativo) return
        val parado = semMovimento()
        val t = if (parado) 0f else (System.nanoTime() - inicio) / 1e9f
        val fase = (t % CICLO) / CICLO // 0..1 a cada 1,6 s
        val respira = 0.9f + 0.1f * (0.5f - 0.5f * cos(fase * 2f * Math.PI.toFloat()))
        val giro = t * 1.4f
        val cx = width / 2f
        val cy = height / 2f
        val raio = min(width, height) * 0.36f * respira

        // brilho de fundo, mais forte no meio do ciclo
        pBrilho.color = cor
        pBrilho.alpha = (40 + 50 * (respira - 0.9f) * 10f).toInt().coerceIn(0, 255)
        canvas.drawCircle(cx, cy, raio * 1.35f, pBrilho)

        val cg = cos(giro); val sg = sin(giro)
        val ct = cos(0.45f); val st = sin(0.45f) // leve inclinação, como no ícone
        for ((i, p) in esfera.withIndex()) {
            val x1 = p[0] * cg + p[2] * sg
            val z1 = -p[0] * sg + p[2] * cg
            val y2 = p[1] * ct - z1 * st
            val z2 = p[1] * st + z1 * ct
            val prof = (z2 + 1f) / 2f // 0 atrás, 1 na frente
            // onda que acende os pontos em sequência
            val onda = if (parado) 0.5f else 0.5f + 0.5f * sin((fase - i / N.toFloat()) * 2f * Math.PI.toFloat())
            val alfa = (0.25f + 0.5f * prof + 0.25f * onda).coerceIn(0f, 1f)
            pPonto.color = cor
            pPonto.alpha = (alfa * 255).toInt()
            canvas.drawCircle(cx + x1 * raio, cy + y2 * raio, (0.55f + 0.75f * prof) * resources.displayMetrics.density, pPonto)
        }
        if (!parado && isShown) postInvalidateOnAnimation()
    }

    companion object {
        private const val N = 26
        const val CICLO = 1.6f
    }
}
