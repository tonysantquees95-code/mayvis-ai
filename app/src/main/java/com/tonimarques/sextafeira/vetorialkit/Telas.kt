package com.tonimarques.sextafeira.vetorialkit

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/** As telas padrão da suíte, prontas: "O que há de novo", guia de boas-vindas e aviso de atualização. */
object VkTelas {
    /**
     * "O que há de novo" com os selos Novo / Melhorou / Corrigido. Não mostra nada se [itens] estiver vazio.
     * [aoEntender] roda no "Entendi" (é ali que o app marca como visto).
     */
    fun novidades(ctx: Context, tema: VkTema, itens: List<ItemDeNovidade>, versao: String = "", aoEntender: () -> Unit = {}): VkCaixa? {
        if (itens.isEmpty()) return null
        val c = VkCaixa(ctx, tema)
        c.titulo("O que há de novo")
        c.subtitulo((if (versao.isNotBlank()) "$versao · " else "") + "o que mudou desde a última vez que você abriu")
        for (n in itens) {
            val cartao = c.cartao()
            val linha = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            linha.addView(c.selo(n.tipo))
            linha.addView(c.textoView(n.titulo, 15f, tema.texto, negrito = true).apply { setPadding(c.dp(8), 0, 0, 0) },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            cartao.addView(linha)
            cartao.addView(c.textoView(n.texto, 14f), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = c.dp(6) })
            c.conteudo(cartao)
        }
        c.botao("Entendi", primario = true) { aoEntender() }
        return c.mostrar()
    }

    /**
     * Guia de boas-vindas passo a passo (2 a 5 passos). Passo com permissão mostra o porquê e os botões
     * "Agora não" e "Permitir". [aoConcluir] roda no fim (é ali que o app marca o guia como visto).
     */
    fun guia(ctx: Context, tema: VkTema, passos: List<PassoDoGuia>, aoConcluir: () -> Unit): VkCaixa {
        val c = VkCaixa(ctx, tema)
        var i = 0
        var concluiu = false
        fun concluir() {
            if (concluiu) return
            concluiu = true
            c.fechar()
            aoConcluir()
        }
        lateinit var desenhar: () -> Unit
        fun avancar() {
            if (i >= passos.size - 1) concluir() else { i++; desenhar() }
        }
        desenhar = {
            val p = passos[i]
            c.limparCabeca(); c.limparCorpo(); c.limparBotoes()
            val tracos = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                contentDescription = "Passo ${i + 1} de ${passos.size}"
                for (k in passos.indices) addView(View(ctx).apply {
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(if (k <= i) tema.destaque else VkTema.comAlfa(tema.texto, 38)); cornerRadius = c.dpf(99)
                    }
                }, LinearLayout.LayoutParams(0, c.dp(5), 1f).apply { if (k > 0) marginStart = c.dp(6) })
            }
            c.titulo(p.titulo).topo(tracos)
            c.conteudo(c.textoView(p.texto, 15f))
            p.permissao?.let { perm ->
                c.conteudo(c.cartao().apply {
                    addView(c.textoView(perm.nome, 14f, tema.texto, negrito = true))
                    addView(c.textoView(perm.porque, 14f), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = c.dp(4) })
                })
                c.botao("Agora não", fecha = false) { avancar() }
                c.botao("Permitir", primario = true, fecha = false) {
                    try { perm.pedir() } catch (e: Exception) { /* recusou ou não deu: segue o guia */ }
                    avancar()
                }
            } ?: run {
                if (i > 0) c.botao("Voltar", fecha = false) { i--; desenhar() }
                c.botao(if (i == passos.size - 1) "Começar" else "Continuar", primario = true, fecha = false) { avancar() }
            }
        }
        if (passos.isEmpty()) { aoConcluir(); return c }
        desenhar()
        return c.mostrar()
    }

    /**
     * Aviso de atualização no padrão da suíte: verificar → barra de download → a pessoa toca em "Instalar agora".
     * [aoBaixar] começa o download (fora da thread da tela) e vai chamando [VkAvisoDeAtualizacao.progresso].
     */
    fun atualizacao(ctx: Context, tema: VkTema, versao: String, notas: String, tamanho: Long, aoBaixar: (VkAvisoDeAtualizacao) -> Unit): VkAvisoDeAtualizacao {
        val c = VkCaixa(ctx, tema)
        val aviso = VkAvisoDeAtualizacao(c, ctx, tema)
        c.titulo("Versão nova: $versao")
        if (tamanho > 0) c.subtitulo("Download de ${VkVersao.tamanhoLegivel(tamanho)}")
        if (notas.isNotBlank()) c.texto(notas)
        c.botao("Depois")
        c.botao("Baixar", primario = true, fecha = false) { aviso.progresso(0); aoBaixar(aviso) }
        c.cancelavel = true
        c.mostrar()
        return aviso
    }
}

/** Estado do aviso de atualização. Chame da thread da tela (runOnUiThread). */
class VkAvisoDeAtualizacao internal constructor(private val c: VkCaixa, private val ctx: Context, private val tema: VkTema) {
    private val barra = VkBarra(ctx, tema)
    private val legenda: TextView = c.textoView("", 13f)
    private var naTela = false

    fun progresso(pct: Int?) {
        if (!naTela) {
            naTela = true
            c.cancelavel = false
            c.limparCorpo(); c.limparBotoes()
            c.conteudo(barra)
            c.conteudo(legenda, 8)
            c.botao("Baixando…", fecha = false)
        }
        barra.pct = pct
        legenda.text = if (pct == null) "Baixando…" else "Baixando… $pct%"
    }

    /** Download conferido (SHA-256 ok): a pessoa toca para instalar. */
    fun pronto(aoInstalar: () -> Unit) {
        progresso(100)
        legenda.text = "Pronto. O arquivo confere com o publicado."
        c.limparBotoes()
        c.botao("Depois")
        c.botao("Instalar agora", primario = true) { aoInstalar() }
        c.cancelavel = true
    }

    fun erro(mensagem: String) {
        c.limparCorpo(); c.limparBotoes()
        c.texto(mensagem)
        c.botao("Fechar", primario = true)
        c.cancelavel = true
    }

    fun fechar() = c.fechar()
}
