package com.tonimarques.sextafeira.vetorialkit

import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Caixa (diálogo) no visual do próprio app: cores do [VkTema], cantos arredondados, botões da suíte.
 * Nunca o cinza padrão do sistema. Fica dentro das barras do Android (a janela do diálogo não passa por baixo delas).
 *
 *   VkCaixa(this, tema).titulo("Sair?").texto("…").botao("Cancelar").botao("Sair", primario = true) { sair() }.mostrar()
 */
class VkCaixa(private val ctx: Context, val tema: VkTema) {
    private val dens = ctx.resources.displayMetrics.density
    fun dp(v: Int): Int = (v * dens).toInt()
    fun dpf(v: Int): Float = v * dens

    private val dialogo = Dialog(ctx).apply { requestWindowFeature(Window.FEATURE_NO_TITLE) }
    private var aoFecharAcao: (() -> Unit)? = null
    private var fechou = false

    private val cabeca = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    val corpo: LinearLayout = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val rolagem = LimiteDeAltura(ctx, (ctx.resources.displayMetrics.heightPixels * 0.6f).toInt()).apply {
        addView(ScrollView(ctx).apply { isFillViewport = false; overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS; addView(corpo) })
    }
    private val rodape = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }

    val raiz: LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(18))
        background = GradientDrawable().apply {
            setColor(tema.painel)
            setStroke(dp(1).coerceAtLeast(1), tema.borda)
            cornerRadius = dpf(tema.raioDp)
        }
        addView(cabeca)
        addView(rolagem, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        addView(rodape, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
    }

    var cancelavel: Boolean = false
        set(v) {
            field = v
            dialogo.setCancelable(v)
            dialogo.setCanceledOnTouchOutside(v)
        }

    init {
        cancelavel = false
        dialogo.setOnDismissListener { if (!fechou) { fechou = true; aoFecharAcao?.invoke() } }
    }

    fun textoView(t: CharSequence, tamanhoSp: Float = 15f, cor: Int = tema.suave, negrito: Boolean = false): TextView = TextView(ctx).apply {
        text = t
        setTextColor(cor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanhoSp)
        setLineSpacing(0f, 1.25f)
        typeface = if (negrito) Typeface.create(tema.fonteTitulo ?: tema.fonte ?: Typeface.DEFAULT, Typeface.BOLD) else (tema.fonte ?: Typeface.DEFAULT)
    }

    fun titulo(t: CharSequence): VkCaixa = apply {
        cabeca.addView(textoView(t, 20f, tema.texto, negrito = true))
    }

    fun subtitulo(t: CharSequence): VkCaixa = apply {
        cabeca.addView(textoView(t, 13f), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
    }

    /** Elemento por cima do título (ex.: os tracinhos dos passos do guia). */
    fun topo(v: View): VkCaixa = apply {
        cabeca.addView(v, 0, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) })
    }

    fun texto(t: CharSequence): VkCaixa = apply { conteudo(textoView(t)) }

    fun conteudo(v: View, espacoAcima: Int = 10): VkCaixa = apply {
        corpo.addView(v, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            if (corpo.childCount > 0) topMargin = dp(espacoAcima)
        })
    }

    /** Botão da suíte: principal (cor de destaque) ou de contorno. [fecha] = fecha a caixa ao tocar. */
    fun botao(texto: String, primario: Boolean = false, fecha: Boolean = true, acao: (VkCaixa) -> Unit = {}): VkCaixa = apply {
        val b = Button(ctx).apply {
            text = texto
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create(tema.fonte ?: Typeface.DEFAULT, Typeface.BOLD)
            minHeight = dp(48); minimumHeight = dp(48)
            setPadding(dp(18), 0, dp(18), 0)
            stateListAnimator = null
            background = if (primario) {
                GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(tema.destaque, tema.destaque2)).apply { cornerRadius = dpf(14) }
            } else {
                GradientDrawable().apply { setColor(Color.TRANSPARENT); setStroke(dp(1).coerceAtLeast(1), tema.borda); cornerRadius = dpf(14) }
            }
            setTextColor(if (primario) tema.sobreDestaque else tema.texto)
            setOnClickListener {
                acao(this@VkCaixa)
                if (fecha) fechar()
            }
        }
        rodape.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            if (rodape.childCount > 0) marginStart = dp(10)
        })
    }

    fun limparCorpo(): VkCaixa = apply { corpo.removeAllViews() }
    fun limparCabeca(): VkCaixa = apply { cabeca.removeAllViews() }
    fun limparBotoes(): VkCaixa = apply { rodape.removeAllViews() }

    fun aoFechar(f: () -> Unit): VkCaixa = apply { aoFecharAcao = f }

    fun mostrar(): VkCaixa = apply {
        val moldura = FrameLayout(ctx).apply { setPadding(dp(16), dp(16), dp(16), dp(16)) }
        moldura.addView(raiz, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            // no tablet e no PC a caixa não estica demais (igual ao max-width de 440px do tema.css)
            width = minOf(ctx.resources.displayMetrics.widthPixels - dp(32), dp(440))
        })
        dialogo.setContentView(moldura)
        dialogo.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(tema.veu)
        }
        dialogo.show()
    }

    val aberta: Boolean get() = dialogo.isShowing

    fun fechar() {
        try {
            if (dialogo.isShowing) dialogo.dismiss()
        } catch (e: Exception) {
            // a tela já fechou
        }
    }

    /** Selo Novo / Melhorou / Corrigido. */
    fun selo(tipo: String): TextView = TextView(ctx).apply {
        val cor = tema.corDoSelo(tipo)
        text = VkNovidades.rotulo(tipo).uppercase()
        setTextColor(cor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        letterSpacing = 0.06f
        typeface = Typeface.create(tema.fonte ?: Typeface.DEFAULT, Typeface.BOLD)
        setPadding(dp(8), dp(2), dp(8), dp(2))
        background = GradientDrawable().apply { setColor(VkTema.comAlfa(cor, 46)); cornerRadius = dpf(99) }
    }

    /** Cartão de um item (borda fina, cantos 14). */
    fun cartao(): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(12), dp(12), dp(12))
        background = GradientDrawable().apply { setStroke(dp(1).coerceAtLeast(1), tema.borda); cornerRadius = dpf(14) }
    }
}

/** Segura a altura máxima do miolo da caixa (o resto rola), para os botões nunca saírem da tela. */
internal class LimiteDeAltura(ctx: Context, private val maximo: Int) : FrameLayout(ctx) {
    override fun onMeasure(larguraSpec: Int, alturaSpec: Int) {
        super.onMeasure(larguraSpec, View.MeasureSpec.makeMeasureSpec(maximo, View.MeasureSpec.AT_MOST))
    }
}

/** Barra de download no tema do app. [pct] null = tamanho desconhecido (a barra fica em movimento). */
class VkBarra(ctx: Context, private val tema: VkTema) : View(ctx) {
    private val dens = ctx.resources.displayMetrics.density
    private val trilho = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VkTema.comAlfa(tema.texto, 31) }
    private val cheio = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tema.destaque }
    private val r = RectF()

    var pct: Int? = 0
        set(v) {
            field = v?.coerceIn(0, 100)
            invalidate()
        }

    override fun onMeasure(larguraSpec: Int, alturaSpec: Int) {
        setMeasuredDimension(View.MeasureSpec.getSize(larguraSpec), (8 * dens).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        r.set(0f, 0f, w, h)
        canvas.drawRoundRect(r, h / 2, h / 2, trilho)
        val p = pct
        if (p != null) {
            r.set(0f, 0f, w * p / 100f, h)
            canvas.drawRoundRect(r, h / 2, h / 2, cheio)
        } else {
            val fase = (SystemClock.uptimeMillis() % 1200L) / 1200f
            val pedaco = w / 3
            val x = -pedaco + fase * (w + pedaco)
            r.set(x.coerceAtLeast(0f), 0f, (x + pedaco).coerceAtMost(w), h)
            canvas.drawRoundRect(r, h / 2, h / 2, cheio)
            postInvalidateOnAnimation()
        }
    }
}
