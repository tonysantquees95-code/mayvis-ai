package com.tonimarques.sextafeira

import android.graphics.Color
import com.tonimarques.sextafeira.vetorialkit.VkTema

/** As caixas do vetorial-kit com as cores da Mayvis AI (a cor que a pessoa escolheu, o vidro escuro e os cantos dos cartões). */
internal object TemaDoKit {
    fun atual(): VkTema {
        val destaque = Aparencia.destaque or 0xFF000000.toInt()
        return VkTema(
            fundo = Color.parseColor("#090D1F"),
            painel = Color.parseColor("#F2090D1F"),
            texto = Color.parseColor("#F2F3FA"),
            suave = Color.parseColor("#D7DAEE"),
            borda = Aparencia.comAlfa(95),
            destaque = destaque,
            destaque2 = Aparencia.par(),
            sobreDestaque = Caixa.textoSobre(destaque),
            novo = destaque,
            raioDp = 20,
            veu = 0.62f,
        )
    }
}
