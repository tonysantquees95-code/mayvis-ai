package com.tonimarques.sextafeira.vetorialkit

// "O que há de novo" (versão Kotlin de src/novidades.ts).
// REGRA: toda mudança que altere o que o app faz ganha uma linha na lista do app, com id = maior id + 1.
// A tela mostra só o que a pessoa ainda não viu, então não depende do número da versão.

/** Qualquer item de novidade do app serve (o app pode manter a própria classe, só precisa ter estes campos). */
interface ItemDeNovidade {
    val id: Int
    val data: String
    /** "novo", "melhoria" ou "correcao" */
    val tipo: String
    val titulo: String
    val texto: String
}

data class Novidade(
    override val id: Int, override val data: String, override val tipo: String, override val titulo: String, override val texto: String,
) : ItemDeNovidade

object VkNovidades {
    val ROTULO = mapOf("novo" to "Novo", "melhoria" to "Melhorou", "correcao" to "Corrigido")

    fun rotulo(tipo: String): String = ROTULO[tipo] ?: tipo

    fun ultimoId(lista: List<ItemDeNovidade>): Int = lista.maxOfOrNull { it.id } ?: 0

    /** O que a pessoa ainda não viu, da mais nova para a mais antiga. */
    fun <T : ItemDeNovidade> novasDesde(visto: Int, lista: List<T>): List<T> = lista.filter { it.id > visto }.sortedByDescending { it.id }

    /** Texto simples (para leitura em voz alta ou apps sem tela própria). */
    fun texto(itens: List<ItemDeNovidade>): String = itens.joinToString("\n\n") { "[${rotulo(it.tipo)}] ${it.titulo}\n${it.texto}" }

    /** Confere a lista do app: ids únicos e positivos, datas AAAA-MM-DD, título e texto preenchidos, tipo conhecido. */
    fun conferirLista(lista: List<ItemDeNovidade>): List<String> {
        val erros = mutableListOf<String>()
        val vistos = mutableSetOf<Int>()
        for (n in lista) {
            if (n.id <= 0) erros += "id inválido: ${n.id}"
            if (!vistos.add(n.id)) erros += "id repetido: ${n.id}"
            if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(n.data)) erros += "data inválida no id ${n.id}"
            if (n.titulo.isBlank() || n.texto.isBlank()) erros += "título ou texto vazio no id ${n.id}"
            if (n.tipo !in ROTULO) erros += "tipo inválido no id ${n.id}"
        }
        return erros
    }
}

/**
 * Registro do que já foi visto, por app ([chave], ex.: "novidades_vistas").
 * Primeira instalação (nada guardado, ou valor negativo): não mostra o histórico, porque o guia de boas-vindas já explica o app.
 */
class RegistroDeNovidades<T : ItemDeNovidade>(private val chave: String, private val lista: List<T>, private val guarda: Guarda) {
    fun lerVisto(): Int? = guarda.lerInt(chave)?.takeIf { it >= 0 }

    fun marcarVisto(id: Int = VkNovidades.ultimoId(lista)) = guarda.gravarInt(chave, id)

    /** O que mostrar agora. Na primeira vez marca tudo como visto e devolve vazio. */
    fun aMostrar(): List<T> {
        val visto = lerVisto()
        if (visto == null) {
            marcarVisto()
            return emptyList()
        }
        return VkNovidades.novasDesde(visto, lista)
    }

    /** Só consulta, sem marcar nada. */
    fun pendentes(): List<T> = lerVisto()?.let { VkNovidades.novasDesde(it, lista) } ?: emptyList()
}
