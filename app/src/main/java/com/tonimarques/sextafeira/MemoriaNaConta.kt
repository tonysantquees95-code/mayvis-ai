package com.tonimarques.sextafeira

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

/**
 * Memória da Mayvis na conta Vetorial ID: o que a pessoa pediu para lembrar (nome, cidade, favoritos, fatos)
 * fica igual no celular, na web, no Windows e no Mac. Mesmo formato e mesma mescla de venus-apps/.../ia/memoria.ts.
 * Documento "mayvis-memoria": { v: 1, itens: [{ t, c, q }], apagados: [{ k, q }] }
 *   t = texto, c = categoria, q = quando (ms); apagados guardam o que foi esquecido, para não voltar de outro aparelho.
 */
object MemoriaNaConta {
    const val CHAVE = "mayvis-memoria"
    const val MAX_ITENS = 300
    const val MAX_APAGADOS = 300
    const val MAX_TEXTO = 300
    /** Categorias que guardam vários itens; as outras (apelido, cidade, favorito:x) guardam um valor só. */
    val CATEGORIAS_DE_LISTA = setOf("fato", "gosto", "ia")

    data class Item(val t: String, val c: String, val q: Long)
    data class Apagado(val k: String, val q: Long)
    data class Doc(val itens: List<Item> = emptyList(), val apagados: List<Apagado> = emptyList())

    private val ACENTOS = Regex("[\u0300-\u036f]")
    private val ESPACOS = Regex("\\s+")
    private val CATEGORIA_VALIDA = Regex("^[a-z0-9_:-]{1,40}$")

    fun normalizar(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(ACENTOS, "").lowercase().replace(ESPACOS, " ").trim()

    fun chave(t: String, c: String) = if (c in CATEGORIAS_DE_LISTA) "$c|${normalizar(t)}" else c
    fun chave(i: Item) = chave(i.t, i.c)

    /** Endereços e lugares marcados (eram funções pessoais, hoje do Marvin) não vão para a conta. */
    fun sincronizavel(c: String) = CATEGORIA_VALIDA.matches(c) && !c.startsWith("lugar:")

    fun arrumar(itens: List<Item>, apagados: List<Apagado>): Doc {
        val tumbas = HashMap<String, Long>()
        for (a in apagados) if (a.k.isNotEmpty() && a.q > (tumbas[a.k] ?: 0L)) tumbas[a.k] = a.q
        val porChave = LinkedHashMap<String, Item>()
        for (i in itens) {
            val k = chave(i)
            val atual = porChave[k]
            if (atual == null || i.q > atual.q || (i.q == atual.q && i.t > atual.t)) porChave[k] = i
        }
        val vivos = porChave.filter { (k, i) -> (tumbas[k] ?: 0L) < i.q }.values
            .sortedWith(compareBy<Item> { it.q }.thenBy { chave(it) })
        val lista = tumbas.map { (k, q) -> Apagado(k, q) }.sortedWith(compareBy<Apagado> { it.q }.thenBy { it.k })
        return Doc(vivos.takeLast(MAX_ITENS), lista.takeLast(MAX_APAGADOS))
    }

    /** Junta dois aparelhos: o mais novo de cada item vale, e o que foi esquecido depois não volta. */
    fun mesclar(a: Doc, b: Doc) = arrumar(a.itens + b.itens, a.apagados + b.apagados)

    fun ler(j: JSONObject?): Doc {
        if (j == null) return Doc()
        val itens = mutableListOf<Item>()
        val ji = j.optJSONArray("itens") ?: JSONArray()
        for (n in 0 until ji.length()) {
            val o = ji.optJSONObject(n) ?: continue
            val t = (o.opt("t") as? String)?.trim()?.take(MAX_TEXTO) ?: ""
            val c = o.opt("c") as? String ?: ""
            val q = (o.opt("q") as? Number)?.toDouble()?.takeIf { it.isFinite() && it > 0 }?.let { Math.round(it) } ?: 0L
            if (t.isNotEmpty() && q > 0 && sincronizavel(c)) itens += Item(t, c, q)
        }
        val apagados = mutableListOf<Apagado>()
        val ja = j.optJSONArray("apagados") ?: JSONArray()
        for (n in 0 until ja.length()) {
            val o = ja.optJSONObject(n) ?: continue
            val k = (o.opt("k") as? String)?.take(MAX_TEXTO + 50) ?: ""
            val q = (o.opt("q") as? Number)?.toDouble()?.takeIf { it.isFinite() && it > 0 }?.let { Math.round(it) } ?: 0L
            if (k.isNotEmpty() && q > 0) apagados += Apagado(k, q)
        }
        return arrumar(itens, apagados)
    }

    fun paraJson(d: Doc): JSONObject = JSONObject().put("v", 1)
        .put("itens", JSONArray().apply { d.itens.forEach { put(JSONObject().put("t", it.t).put("c", it.c).put("q", it.q)) } })
        .put("apagados", JSONArray().apply { d.apagados.forEach { put(JSONObject().put("k", it.k).put("q", it.q)) } })

    fun apagadosParaJson(lista: List<Apagado>): String =
        JSONArray().apply { lista.forEach { put(JSONObject().put("k", it.k).put("q", it.q)) } }.toString()

    fun apagadosDoJson(texto: String?): List<Apagado> = try {
        ler(JSONObject().put("apagados", JSONArray(texto ?: "[]"))).apagados
    } catch (e: Exception) { emptyList() }
}
