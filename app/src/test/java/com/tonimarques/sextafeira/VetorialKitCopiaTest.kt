package com.tonimarques.sextafeira

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

// Vai junto para o app (o scripts/levar.mjs --kotlin escreve este arquivo): falha se a cópia do vetorial-kit foi editada à mão.
// Mesma conta do kit.json: caminho com "/", quebra de linha LF, nome e conteúdo separados por \0.
class VetorialKitCopiaTest {
    @Test fun aCopiaDoVetorialKitNaoFoiEditadaAMao() {
        val pasta = File("src/main/java/com/tonimarques/sextafeira/vetorialkit")
        val info = File(pasta, "kit.json").readText()
        val esperado = Regex("\"sha256\"\\s*:\\s*\"([0-9a-f]{64})\"").find(info)!!.groupValues[1]
        val arquivos = pasta.walkTopDown().filter { it.isFile && !it.name.endsWith("kit.json") }
            .map { it.relativeTo(pasta).invariantSeparatorsPath to it }.sortedBy { it.first }.toList()
        val h = MessageDigest.getInstance("SHA-256")
        for ((rel, f) in arquivos) {
            h.update(rel.toByteArray(Charsets.UTF_8)); h.update(0)
            val b = f.readBytes()
            val sem = java.io.ByteArrayOutputStream(b.size)
            var i = 0
            while (i < b.size) {
                if (b[i] == '\r'.code.toByte() && i + 1 < b.size && b[i + 1] == '\n'.code.toByte()) { i++; continue }
                sem.write(b[i].toInt()); i++
            }
            h.update(sem.toByteArray()); h.update(0)
        }
        assertEquals("A cópia do vetorial-kit em ${pasta.path} foi editada à mão. Mude no repositório vetorial-kit e leve de novo.",
            esperado, h.digest().joinToString("") { "%02x".format(it) })
    }
}
