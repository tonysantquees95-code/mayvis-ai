package com.tonimarques.sextafeira.vetorialkit

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/**
 * Engrenagem de Ajustes no traço da suíte (24x24, traço 2, cantos redondos): 8 dentes e furo no meio.
 * Use no lugar de qualquer ícone que pareça sol. Ex.: botao.setImageDrawable(VkIconeEngrenagem(cor))
 */
class VkIconeEngrenagem(private var cor: Int, private val traco: Float = 2f) : Drawable() {
    private val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val contorno = Path().apply {
        VkEngrenagem.contorno().forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
        close()
        addCircle(12f, 12f, VkEngrenagem.RAIO_FURO, Path.Direction.CW)
    }

    fun mudarCor(nova: Int) {
        cor = nova
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val escala = minOf(b.width(), b.height()) / 24f
        if (escala <= 0f) return
        canvas.save()
        canvas.translate(b.left + (b.width() - 24f * escala) / 2f, b.top + (b.height() - 24f * escala) / 2f)
        canvas.scale(escala, escala)
        tinta.color = cor
        tinta.strokeWidth = traco
        canvas.drawPath(contorno, tinta)
        canvas.restore()
    }

    override fun getIntrinsicWidth() = -1
    override fun getIntrinsicHeight() = -1
    override fun setAlpha(alpha: Int) {
        tinta.alpha = alpha
        invalidateSelf()
    }
    override fun setColorFilter(colorFilter: ColorFilter?) {
        tinta.colorFilter = colorFilter
        invalidateSelf()
    }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
