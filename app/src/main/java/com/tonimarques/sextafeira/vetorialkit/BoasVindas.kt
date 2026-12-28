package com.tonimarques.sextafeira.vetorialkit

// Guia de boas-vindas (versão Kotlin de src/boasvindas.ts): aparece na primeira abertura, explica o app
// em 2 a 5 passos e pede as permissões logo no início, dizendo para que serve cada uma.

class PermissaoDoPasso(val nome: String, val porque: String, val pedir: () -> Unit)

class PassoDoGuia(val titulo: String, val texto: String, val permissao: PermissaoDoPasso? = null)

/** [versao] sobe quando o guia muda de verdade: quem já viu a versão antiga vê de novo. */
class RegistroDoGuia(private val chave: String, private val versao: Int = 1, private val guarda: Guarda) {
    fun precisaMostrar(): Boolean = (guarda.lerInt(chave) ?: 0) < versao
    fun concluir() = guarda.gravarInt(chave, versao)
}

object VkGuia {
    /** Guia aceitável: de 2 a 5 passos, títulos curtos (até 40 letras) e textos de até 180. */
    fun conferirGuia(passos: List<PassoDoGuia>): List<String> {
        val e = mutableListOf<String>()
        if (passos.size !in 2..5) e += "o guia precisa de 2 a 5 passos"
        passos.forEachIndexed { i, p ->
            if (p.titulo.isBlank() || p.titulo.length > 40) e += "título do passo ${i + 1} vazio ou longo"
            if (p.texto.isBlank() || p.texto.length > 180) e += "texto do passo ${i + 1} vazio ou longo"
            if (p.permissao != null && p.permissao.porque.isBlank()) e += "permissão do passo ${i + 1} sem o porquê"
        }
        return e
    }
}
