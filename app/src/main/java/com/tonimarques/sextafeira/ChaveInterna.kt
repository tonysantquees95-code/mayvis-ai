package com.tonimarques.sextafeira

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Carimbo que prova que uma intenção saiu da própria Mayvis.
 *
 * A MainActivity e a PopupActivity são exportadas (abrem pelo ícone, pelo compartilhar e pelo assistente),
 * então qualquer app do celular consegue mandar uma intenção para elas. As ações que fazem algo de verdade
 * (pedido falado, publicar post, story, resultado de instalação, ativar o orbe) só são aceitas com esta chave,
 * que nasce aleatória em cada instalação, mora em "segredos" (fora do backup) e nunca sai do app.
 * Ouvir (atalho do ícone) e o assistente do Android continuam abertos: só mostram o orbe e esperam a sua voz.
 */
object ChaveInterna {
    const val EXTRA = "com.tonimarques.sextafeira.CHAVE_INTERNA"
    private const val PREF = "chave_interna"

    /** Ações que só a própria Mayvis pode pedir. */
    val ACOES_PROTEGIDAS = setOf(
        MainActivity.ACAO_PEDIDO,
        MainActivity.ACAO_ATIVAR,
        Postagens.ACAO_POSTAR,
        StoriesDoDia.ACAO_INTERATIVO,
        Atualizador.ACAO_INSTALAR,
    )

    @Volatile private var cache: String? = null

    /** A chave desta instalação; cria na primeira vez. */
    fun da(ctx: Context): String {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val prefs = ctx.applicationContext.getSharedPreferences("segredos", Context.MODE_PRIVATE)
            val chave = prefs.getString(PREF, null)?.takeIf { it.length >= 32 } ?: nova().also {
                prefs.edit().putString(PREF, it).commit()
            }
            cache = chave
            return chave
        }
    }

    /** Põe a chave numa intenção que a Mayvis manda para ela mesma. */
    fun carimbar(ctx: Context, intent: Intent): Intent = intent.putExtra(EXTRA, da(ctx))

    /** A intenção pode ser atendida? Ações protegidas exigem a chave certa; as demais passam. */
    fun aceita(acao: String?, esperada: String, recebida: String?): Boolean =
        acao !in ACOES_PROTEGIDAS || confere(esperada, recebida)

    /** Comparação em tempo constante, para não vazar a chave por tempo de resposta. */
    fun confere(esperada: String, recebida: String?): Boolean {
        if (recebida.isNullOrEmpty() || esperada.isEmpty()) return false
        return MessageDigest.isEqual(esperada.toByteArray(), recebida.toByteArray())
    }

    /** Anexo vindo de fora só por content://. file:// deixaria outro app apontar para arquivos internos da Mayvis. */
    fun anexoAceito(esquema: String?): Boolean = esquema == "content"

    fun anexoAceito(uri: Uri?): Boolean = uri != null && anexoAceito(uri.scheme)

    /** Nome de arquivo simples, sem pasta nem "..", para não sair da pasta de fotos. */
    fun nomeSimples(nome: String): Boolean =
        nome.isNotBlank() && nome != "." && nome != ".." && !nome.contains('/') && !nome.contains('\\') && !nome.contains('\u0000')

    private fun nova(): String {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
