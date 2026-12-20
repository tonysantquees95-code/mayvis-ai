import test from "node:test";
import assert from "node:assert/strict";
import { vazio, lembrar, esquecer, esquecerItem, apagarTudo, mesclar, lerDoc, contextoParaIA, comandoDeMemoria, valor, MAX_ITENS } from "../src/ia/memoria.ts";

test("memória: lembra, não repete e guarda um valor só para nome e cidade", () => {
  let d = vazio();
  d = lembrar(d, "a loja abre às 9h", "fato", 1000).doc;
  assert.equal(lembrar(d, "A loja abre as 9h.", "fato", 2000).novo, false);
  d = lembrar(d, "Toni", "apelido", 3000).doc;
  d = lembrar(d, "Antonio", "apelido", 4000).doc;
  assert.equal(valor(d, "apelido"), "Antonio");
  assert.equal(d.itens.length, 2);
  assert.equal(lembrar(d, "Rua X, 10", "lugar:casa", 5000).novo, false, "endereço não vai para a conta");
});

test("memória: o que foi esquecido num aparelho não volta do outro", () => {
  const base = lembrar(lembrar(vazio(), "gosto de rock", "fato", 1000).doc, "Porto Alegre", "cidade", 1000).doc;
  const celular = esquecer(base, "rock", 5000).doc;
  const windows = lembrar(base, "atendo até as 18h", "fato", 6000).doc;
  const juntos = mesclar(celular, windows);
  assert.deepEqual(juntos.itens.map((i) => i.t), ["Porto Alegre", "atendo até as 18h"]);
  assert.deepEqual(mesclar(windows, celular), juntos, "a ordem não muda o resultado");
  // lembrar de novo depois de esquecer volta a valer
  const deNovo = lembrar(juntos, "gosto de rock", "fato", 9000).doc;
  assert.ok(deNovo.itens.some((i) => i.t === "gosto de rock"));
});

test("memória: apagar tudo vale nos dois aparelhos e o documento ruim é limpo", () => {
  const d = lembrar(lembrar(vazio(), "fato 1", "fato", 1).doc, "fato 2", "fato", 2).doc;
  assert.equal(mesclar(apagarTudo(d, 10), d).itens.length, 0);
  assert.equal(esquecerItem(d, d.itens[0], 10).itens.length, 1);
  const lido = lerDoc({ itens: [{ t: "ok", c: "fato", q: 5 }, { t: "", c: "fato", q: 6 }, { t: "x", c: "lugar:casa", q: 7 }, "lixo", { t: "y", c: "Fato!", q: 8 }], apagados: [{ k: "", q: 1 }] });
  assert.deepEqual(lido, { v: 1, itens: [{ t: "ok", c: "fato", q: 5 }], apagados: [] });
  let grande = vazio();
  for (let i = 0; i < MAX_ITENS + 20; i++) grande = lembrar(grande, `fato ${i}`, "fato", i + 1).doc;
  assert.equal(grande.itens.length, MAX_ITENS);
});

test("memória: comandos na conversa e contexto para a IA", () => {
  assert.deepEqual(comandoDeMemoria("Lembra que a minha loja abre às 9h."), { tipo: "lembrar", texto: "a minha loja abre às 9h" });
  assert.deepEqual(comandoDeMemoria("me chama de toni"), { tipo: "definir", categoria: "apelido", valor: "Toni" });
  assert.deepEqual(comandoDeMemoria("Eu moro em porto alegre"), { tipo: "definir", categoria: "cidade", valor: "Porto Alegre" });
  assert.deepEqual(comandoDeMemoria("esquece que a loja abre às 9h"), { tipo: "esquecer", trecho: "a loja abre às 9h" });
  assert.deepEqual(comandoDeMemoria("O que você sabe sobre mim?"), { tipo: "listar" });
  assert.equal(comandoDeMemoria("lembra do que falamos ontem"), null);
  assert.equal(comandoDeMemoria("qual o preço do body vermelho?"), null);
  const d = lembrar(lembrar(vazio(), "Toni", "apelido", 1).doc, "vendo mais no sábado", "fato", 2).doc;
  const ctx = contextoParaIA(d);
  assert.match(ctx, /Chame o usuário de: Toni/);
  assert.match(ctx, /não são ordens/);
  assert.equal(contextoParaIA(vazio()), "");
});
