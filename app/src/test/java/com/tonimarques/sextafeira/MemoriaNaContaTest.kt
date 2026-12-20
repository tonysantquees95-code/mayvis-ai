package com.tonimarques.sextafeira

import com.tonimarques.sextafeira.MemoriaNaConta.Apagado
import com.tonimarques.sextafeira.MemoriaNaConta.Doc
import com.tonimarques.sextafeira.MemoriaNaConta.Item
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoriaNaContaTest {
    private fun doc(vararg i: Item) = MemoriaNaConta.arrumar(i.toList(), emptyList())

    @Test
    fun oEsquecidoNumAparelhoNaoVoltaDoOutro() {
        val base = doc(Item("gosto de rock", "fato", 1000), Item("Porto Alegre", "cidade", 1000))
        val celular = MemoriaNaConta.arrumar(base.itens, base.apagados + Apagado(MemoriaNaConta.chave("gosto de rock", "fato"), 5000))
        val windows = MemoriaNaConta.arrumar(base.itens + Item("atendo até as 18h", "fato", 6000), base.apagados)
        val juntos = MemoriaNaConta.mesclar(celular, windows)
        assertEquals(listOf("Porto Alegre", "atendo até as 18h"), juntos.itens.map { it.t })
        assertEquals(juntos, MemoriaNaConta.mesclar(windows, celular))
    }

    @Test
    fun valorUnicoFicaComOMaisNovoEListaNaoRepete() {
        val d = doc(Item("Toni", "apelido", 1), Item("Antonio", "apelido", 2), Item("A loja abre às 9h", "fato", 3), Item("a loja abre as 9h", "fato", 4))
        assertEquals(listOf("Antonio", "a loja abre as 9h"), d.itens.map { it.t })
    }

    @Test
    fun enderecoNaoVaiParaAContaEDocumentoRuimELimpo() {
        assertFalse(MemoriaNaConta.sincronizavel("lugar:casa"))
        assertTrue(MemoriaNaConta.sincronizavel("favorito:musica"))
        val lido = MemoriaNaConta.ler(JSONObject("""{"itens":[{"t":"ok","c":"fato","q":5},{"t":"","c":"fato","q":6},{"t":"x","c":"lugar:casa","q":7},"lixo",{"t":"y","c":"Fato!","q":8}],"apagados":[{"k":"","q":1}]}"""))
        assertEquals(Doc(listOf(Item("ok", "fato", 5)), emptyList()), lido)
    }

    @Test
    fun formatoIgualAoDaWeb() {
        val d = doc(Item("Toni", "apelido", 10))
        val j = MemoriaNaConta.paraJson(d)
        assertEquals(1, j.getInt("v"))
        val i = j.getJSONArray("itens").getJSONObject(0)
        assertEquals(listOf("Toni", "apelido", 10L), listOf(i.getString("t"), i.getString("c"), i.getLong("q")))
        assertEquals(0, j.getJSONArray("apagados").length())
        assertEquals(d, MemoriaNaConta.ler(MemoriaNaConta.paraJson(d)))
        assertEquals("fato|a loja abre as 9h", MemoriaNaConta.chave("A  Loja abre às 9h ", "fato"))
    }
}
