package com.tonimarques.sextafeira.vetorialkit

// Atualização interna (padrão da suíte), versão Kotlin de src/versao.ts: mesmas regras, mesmos testes.
// O app pergunta qual é a versão mais nova, confere o endereço e o SHA-256, mostra a barra do download
// e a pessoa toca em "Instalar agora". Aqui só se decide se a versão é confiável e se é mais nova.

import java.net.URI
import java.net.URLDecoder

data class InfoVersao(val numero: Int, val tag: String, val notas: String, val tamanho: Long, val sha256: String, val url: String)

data class RegrasVersao(
    /** repositórios aceitos (sem o dono), ex.: listOf("mayvis-ai") */
    val repos: List<String>,
    /** nomes de arquivo aceitos; sem isto, qualquer instalador (.apk, .exe, .deb, .msi, .AppImage) */
    val arquivos: List<String>? = null,
    /** sem lista de arquivos, aceitar só .apk (Android) */
    val soApk: Boolean = false,
    /** repositório privado: o servidor entrega o endereço assinado do GitHub (objects/release-assets.githubusercontent.com) */
    val enderecoAssinado: Boolean = false,
)

object VkVersao {
    const val DONO = "tonysantquees95-code"

    /** Únicos endereços assinados que o GitHub usa para entregar arquivo de release. */
    val HOSTS_ASSINADOS = setOf("objects.githubusercontent.com", "release-assets.githubusercontent.com")

    private val SHA = Regex("^[0-9a-fA-F]{64}$")
    private val ARQUIVO_PADRAO = Regex("\\.(apk|exe|deb|msi|appimage)$", RegexOption.IGNORE_CASE)
    private val SO_APK = Regex("\\.apk$", RegexOption.IGNORE_CASE)
    private val NOME_NA_QUERY = Regex("filename\\*?=(?:UTF-8'')?\"?([^\";&]+)", RegexOption.IGNORE_CASE)

    /** Só é nova se a instalada for conhecida (build > 0) e a do servidor for maior. */
    fun haNovaVersao(instalada: Int, nova: Int?): Boolean = instalada > 0 && nova != null && nova > instalada

    /** Confere de novo a cada [horas] (padrão 6) ou se o relógio voltou para trás. */
    fun precisaConferir(ultimo: Long, agora: Long, horas: Int = 6): Boolean =
        ultimo <= 0L || agora < ultimo || agora - ultimo >= horas * 3_600_000L

    /** SHA-256 em hexadecimal (64 letras). Sem isso, nada instala. */
    fun shaValido(sha: String?): Boolean = sha != null && SHA.matches(sha.trim())

    /** O arquivo baixado é exatamente o publicado? (exige SHA-256 válido do lado publicado) */
    fun conferirSha(esperado: String?, baixado: String?): Boolean =
        shaValido(esperado) && baixado != null && esperado!!.trim().equals(baixado.trim(), ignoreCase = true)

    /** O GitHub informa "digest": "sha256:…" em cada arquivo publicado. */
    fun shaDoDigest(digest: String?): String {
        val d = digest.orEmpty().trim()
        return if (d.startsWith("sha256:", ignoreCase = true)) d.substring(7).trim().lowercase() else ""
    }

    /** "v1.38", "1.38", "android-1.38" (com [prefixo] = "android-") → 38. */
    fun numeroDaTag(tag: String?, prefixo: String = ""): Int? {
        val t = tag.orEmpty().trim()
        if (!t.startsWith(prefixo)) return null
        return Regex("^v?1\\.(\\d+)$").find(t.substring(prefixo.length))?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun decodificar(parte: String): String = try {
        URLDecoder.decode(parte.replace("+", "%2B"), "UTF-8")
    } catch (e: Exception) {
        parte
    }

    private fun arquivoAceito(arquivo: String, regras: RegrasVersao): Boolean =
        regras.arquivos?.any { it.equals(arquivo, ignoreCase = true) }
            ?: (if (regras.soApk) SO_APK else ARQUIVO_PADRAO).containsMatchIn(arquivo)

    /**
     * Só aceita https://github.com/tonysantquees95-code/<repo aceito>/releases/download/<tag>/<arquivo aceito>
     * ou, quando [RegrasVersao.enderecoAssinado], o endereço assinado do GitHub (objects/release-assets.githubusercontent.com).
     * No endereço assinado o nome do arquivo vem no parâmetro do download (response-content-disposition ou rscd);
     * quando vem, precisa ser um arquivo aceito. Quem amarra o conteúdo é o SHA-256 obrigatório.
     */
    fun enderecoAceito(url: String?, regras: RegrasVersao): Boolean {
        if (url.isNullOrBlank()) return false
        val u = try {
            URI(url.trim()).normalize()
        } catch (e: Exception) {
            return false
        }
        if (!"https".equals(u.scheme, ignoreCase = true) || u.rawUserInfo != null || u.port != -1) return false
        val host = u.host?.lowercase() ?: return false
        val partes = u.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }.map { decodificar(it) }
        val ultimo = partes.lastOrNull().orEmpty()
        if (regras.enderecoAssinado && host in HOSTS_ASSINADOS) {
            if (u.rawFragment != null) return false
            val nome = u.rawQuery?.let { q -> NOME_NA_QUERY.find(decodificar(q))?.groupValues?.get(1)?.trim() }
            return when {
                nome != null -> arquivoAceito(nome, regras)
                ultimo.contains('.') -> arquivoAceito(ultimo, regras)
                else -> true
            }
        }
        if (host != "github.com" || u.rawQuery != null || u.rawFragment != null || partes.size != 6) return false
        val (dono, repo, releases, download, tag) = partes
        if (dono != DONO || regras.repos.none { it.equals(repo, ignoreCase = true) }) return false
        if (releases != "releases" || download != "download" || tag.isEmpty()) return false
        return arquivoAceito(ultimo, regras)
    }

    /** Valida o que veio do servidor antes de usar. Sem SHA-256, recusa. */
    fun validarVersao(dados: Map<String, Any?>, regras: RegrasVersao): InfoVersao? {
        val numero = dados["numero"]
        if (numero !is Number || numero.toDouble() != numero.toLong().toDouble() || numero.toLong() <= 0 || numero.toLong() > Int.MAX_VALUE) return null
        val url = dados["url"] as? String ?: return null
        val sha = dados["sha256"] as? String ?: return null
        if (!shaValido(sha) || !enderecoAceito(url, regras)) return null
        return InfoVersao(
            numero = numero.toInt(),
            tag = dados["tag"]?.toString().orEmpty(),
            notas = dados["notas"]?.toString().orEmpty().take(600),
            tamanho = ((dados["tamanho"] as? Number)?.toLong() ?: dados["tamanho"]?.toString()?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
            sha256 = sha.trim().lowercase(),
            url = url.trim(),
        )
    }

    /** Lê uma release do GitHub (plano B quando o servidor não responde). Tag v1.N, 1.N ou <prefixo>1.N. */
    fun versaoDaRelease(
        tagName: String?, corpo: String?, assets: List<Map<String, Any?>>, arquivosAceitos: List<String>, regras: RegrasVersao, prefixo: String = "",
    ): InfoVersao? {
        val numero = numeroDaTag(tagName, prefixo) ?: return null
        val arq = assets.firstOrNull { a -> arquivosAceitos.any { it == a["name"] } } ?: return null
        return validarVersao(
            mapOf(
                "numero" to numero, "tag" to tagName, "notas" to corpo, "tamanho" to arq["size"],
                "sha256" to shaDoDigest(arq["digest"]?.toString()), "url" to arq["browser_download_url"],
            ),
            regras,
        )
    }

    /** Porcentagem para a barra (null = tamanho desconhecido, a barra fica em movimento). */
    fun porcentagem(feitos: Long, total: Long, pronta: Boolean = false): Int? = when {
        pronta -> 100
        total > 0 -> Math.round(feitos * 100.0 / total).toInt().coerceIn(0, 100)
        else -> null
    }

    /** 1572864 → "1,5 MB" */
    fun tamanhoLegivel(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val u = listOf("B", "KB", "MB", "GB")
        var i = 0
        var n = bytes.toDouble()
        while (n >= 1024 && i < u.size - 1) {
            n /= 1024
            i++
        }
        return if (i == 0) "${bytes} B" else "${String.format(java.util.Locale.ROOT, "%.1f", n).replace('.', ',')} ${u[i]}"
    }
}
