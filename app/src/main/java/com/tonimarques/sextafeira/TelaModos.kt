package com.tonimarques.sextafeira

/** Como usar a Mayvis AI: conversa direta, orbe por voz, bolha flutuante ou modo silencioso (só automações e alertas). */
internal object Modos {
    /** O que cada modo liga ou desliga (pura, testada): (escuta contínua com app aberto, escuta com app fechado/bolha). */
    fun efeito(modo: String): Pair<Boolean, Boolean> = when (modo) {
        "orbe" -> false to false // sem chamada por voz: o orbe abre ao tocar
        "bolha" -> false to true
        else -> false to false // conversacional e silencioso: nada ouvindo
    }

    fun descricao(modo: String) = when (modo) {
        "conversacional" -> "Chat tradicional: você escreve e a Mayvis AI responde por texto."
        "orbe" -> "Toque no orbe e fale: ela ouve o pedido e responde em voz alta."
        "bolha" -> "Uma bolinha flutuante sobre os outros apps, sem tomar a tela (precisa de \"Exibir sobre outros apps\")."
        else -> "Só automações da loja, webhooks e alertas. O app não abre o chat: ao tocar no ícone você vai direto para a Central da loja."
    }
}

internal fun MainActivity.abrirModos() {
    try {
        // A bolha flutuante saiu da lista: ela chamava a Mayvis por cima dos outros apps, e o assistente principal agora é o Marvin.
        val itens = VetorialId.MODOS.filter { it != "bolha" }.map { m ->
            TelaDeAjustes.Ajuste(VetorialId.ROTULOS_MODO[m] ?: m, { (if (VetorialId.modo(this) == m) "✓ Em uso. " else "") + Modos.descricao(m) }) { definirModo(m) }
        }
        TelaDeAjustes(this, versaoDoApp(), listOf(TelaDeAjustes.Secao("Escolha um modo", itens)), "COMO USAR A ${Marca.nomeMaiusculo}").show()
    } catch (e: Exception) {
        Registro.anotar(this, "modos", "abrir: ${e.javaClass.simpleName} ${e.message}")
        aviso("Não consegui abrir essa tela agora.")
    }
}

/** Cada passo roda separado: se um falhar (permissão, serviço), os outros e o app continuam. */
private fun MainActivity.passo(nome: String, f: () -> Unit) {
    try { f() } catch (e: Throwable) { Registro.anotar(this, "modos", "$nome: ${e.javaClass.simpleName} ${e.message}") }
}

internal fun MainActivity.definirModo(modo: String) {
    if (modo !in VetorialId.MODOS) return
    prefs.edit().putString(VetorialId.PREF_MODO, modo).apply()
    passo("diário") { Diario.anotar(this, "Modo de uso", "Modo \"${VetorialId.ROTULOS_MODO[modo]}\" escolhido.", "tela", true) }
    passo("estado") { mudarEstadoOcioso() }
    passo("tela") { ajustes?.atualizar() }
    aviso(if (modo == "silencioso") "Modo: silencioso. Ao abrir o app você vai direto para a Central da loja; para voltar ao chat, escolha \"Conversa direta\"."
          else "Modo: ${VetorialId.ROTULOS_MODO[modo]}.")
    passo("batimento") { BatimentoId.agora(this) }
}
