package com.tonimarques.sextafeira

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ChaveInternaTest {
    private val chave = "a".repeat(64)

    @Test fun outroAppNaoMandaPedidoNemPost() {
        // a brecha: qualquer app mandava PEDIDO/POSTAR/STORY/INSTALAR/ATIVAR e a Mayvis obedecia
        for (acao in listOf(
            MainActivity.ACAO_PEDIDO, MainActivity.ACAO_ATIVAR, Postagens.ACAO_POSTAR,
            StoriesDoDia.ACAO_INTERATIVO, Atualizador.ACAO_INSTALAR,
        )) {
            assertFalse(acao, ChaveInterna.aceita(acao, chave, null))
            assertFalse(acao, ChaveInterna.aceita(acao, chave, ""))
            assertFalse(acao, ChaveInterna.aceita(acao, chave, "b".repeat(64)))
            assertFalse(acao, ChaveInterna.aceita(acao, chave, chave.dropLast(1)))
            assertTrue(acao, ChaveInterna.aceita(acao, chave, chave))
        }
    }

    @Test fun portasPublicasContinuamAbertas() {
        for (acao in listOf(
            MainActivity.ACAO_OUVIR, "android.intent.action.ASSIST", "android.intent.action.SEND",
            "android.intent.action.SEND_MULTIPLE", "android.intent.action.VIEW", "android.intent.action.MAIN",
        )) assertTrue(acao, ChaveInterna.aceita(acao, chave, null))
    }

    @Test fun chaveVaziaNuncaConfere() {
        assertFalse(ChaveInterna.confere("", ""))
        assertFalse(ChaveInterna.confere("", null))
    }

    @Test fun anexoDeForaSoPorContent() {
        assertTrue(ChaveInterna.anexoAceito("content"))
        assertFalse(ChaveInterna.anexoAceito("file"))
        assertFalse(ChaveInterna.anexoAceito("http"))
        assertFalse(ChaveInterna.anexoAceito(null as String?))
    }

    @Test fun nomeDoStoryNaoSaiDaPasta() {
        assertTrue(ChaveInterna.nomeSimples("story-2026-12-14.jpg"))
        for (ruim in listOf("", " ", ".", "..", "../shared_prefs/segredos.xml", "a/b.jpg", "a\\b.jpg", "x\u0000.jpg")) {
            assertFalse(ruim, ChaveInterna.nomeSimples(ruim))
        }
    }

    @Test fun todoRemetenteInternoCarimba() {
        // quem manda ação protegida para a MainActivity/PopupActivity precisa carimbar com a chave
        val pasta = File("src/main/java/com/tonimarques/sextafeira")
        for (nome in listOf("VigiliaService.kt", "Postagens.kt", "StoriesDoDia.kt", "Atualizador.kt")) {
            assertTrue(nome, File(pasta, nome).readText().contains("ChaveInterna.carimbar("))
        }
        val main = File(pasta, "MainActivity.kt").readText()
        assertTrue(main.contains("ChaveInterna.aceita(acao"))
        assertFalse("anexo file:// voltou", main.contains("it.scheme == \"file\""))
    }
}
