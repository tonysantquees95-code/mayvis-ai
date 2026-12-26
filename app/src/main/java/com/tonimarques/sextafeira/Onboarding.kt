package com.tonimarques.sextafeira

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.tonimarques.sextafeira.vetorialkit.GuardaPreferencias
import com.tonimarques.sextafeira.vetorialkit.PassoDoGuia
import com.tonimarques.sextafeira.vetorialkit.PermissaoDoPasso
import com.tonimarques.sextafeira.vetorialkit.RegistroDoGuia
import com.tonimarques.sextafeira.vetorialkit.VkTelas

/**
 * Guia do primeiro acesso no padrão da suíte (vetorial-kit): até 5 passos, cada permissão explicada antes de pedir,
 * com "Agora não" e "Permitir". Tudo é opcional e dá para refazer em Menu › Guia do primeiro acesso.
 * A chave continua a mesma (onboarding_visto, Boolean), então quem já viu o guia não vê de novo.
 */
internal object Onboarding {
    const val PREF_VISTO = "onboarding_visto"

    fun passos(n: String, a: MainActivity): List<PassoDoGuia> = listOf(
        PassoDoGuia(
            "Bem-vindo à $n",
            "Em poucos passos você libera o que eu preciso para ouvir os seus pedidos e avisar das vendas. Tudo é opcional e dá para refazer no menu.",
        ),
        PassoDoGuia(
            "Microfone",
            "Para falar comigo em vez de escrever.",
            PermissaoDoPasso("Microfone", "Eu só ouço quando você toca no orbe. Sem ele, você ainda pode escrever.") {
                a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 21)
            },
        ),
        PassoDoGuia(
            "Notificações",
            "Para eu avisar de pedidos, estoque baixo e clientes esperando.",
            PermissaoDoPasso("Notificações", "No Android 13 ou mais novo aparece um pedido do sistema; nos outros, abre a tela de avisos do app.") {
                if (android.os.Build.VERSION.SDK_INT >= 33) a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 22)
                else abrir(a, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName))
            },
        ),
        PassoDoGuia(
            "Contatos e ligações",
            "Para eu achar o número pelo nome e ligar: \"ligar para a Maria\".",
            PermissaoDoPasso("Contatos e ligações", "Eu sempre pergunto antes de ligar, e você responde sim ou não.") {
                a.requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE), Ferramentas.PEDIDO_CONTATOS)
            },
        ),
        PassoDoGuia(
            "Bateria sem limite",
            "Para os avisos da loja chegarem na hora mesmo com o celular parado. Depois é só tocar no orbe para falar ou escrever.",
            PermissaoDoPasso("Bateria", "Na tela que abrir, escolha \"Sem restrições\" ou \"Permitir\".") {
                abrir(a, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${a.packageName}")),
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            },
        ),
    )

    private fun abrir(a: MainActivity, vararg tentativas: Intent) {
        for (i in tentativas) {
            try { a.startActivity(i); return } catch (e: Exception) { }
        }
    }

    /** [indice] fica pela compatibilidade com as chamadas antigas: o guia sempre começa do primeiro passo. */
    @Suppress("UNUSED_PARAMETER")
    fun mostrar(a: MainActivity, indice: Int = 0, aoFechar: () -> Unit = {}) {
        if (a.isFinishing) return
        val registro = RegistroDoGuia(PREF_VISTO, 1, GuardaPreferencias(a.prefs, setOf(PREF_VISTO)))
        VkTelas.guia(a, TemaDoKit.atual(), passos(Marca.nome, a)) {
            registro.concluir()
            aoFechar()
        }
    }
}
