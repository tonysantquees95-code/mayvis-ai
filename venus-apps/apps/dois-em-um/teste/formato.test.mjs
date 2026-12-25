import test from "node:test";
import assert from "node:assert/strict";
import { detectar, lerPreferencia, lerResposta, resolver, OPCOES } from "../src/formato/formato.ts";

const pc = { largura: 1366, mouse: true, apk: false };
const celular = { largura: 390, mouse: false, apk: false };
const tabletDeitado = { largura: 1180, mouse: false, apk: false };
const janelaEstreita = { largura: 900, mouse: true, apk: false };

test("detecta pela largura e pelo mouse", () => {
  assert.equal(detectar(pc), "painel");
  assert.equal(detectar(celular), "app");
  assert.equal(detectar({ largura: 320, mouse: true, apk: false }), "app");
  assert.equal(detectar(tabletDeitado), "duvida");
  assert.equal(detectar(janelaEstreita), "duvida");
  assert.equal(detectar({ ...pc, apk: true }), "app");
});

test("automático: só pergunta quando há dúvida e ainda não respondeu", () => {
  assert.deepEqual(resolver("auto", pc, null), { formato: "painel", perguntar: false });
  assert.deepEqual(resolver("auto", celular, null), { formato: "app", perguntar: false });
  assert.deepEqual(resolver("auto", tabletDeitado, null), { formato: "app", perguntar: true });
  assert.deepEqual(resolver("auto", tabletDeitado, "painel"), { formato: "painel", perguntar: false });
  // a resposta de uma janela estreita não prende o computador no app quando a janela cresce
  assert.deepEqual(resolver("auto", pc, "app"), { formato: "painel", perguntar: false });
});

test("escolha fixa vale, menos em tela de celular e no APK", () => {
  assert.deepEqual(resolver("app", pc, null), { formato: "app", perguntar: false });
  assert.deepEqual(resolver("painel", tabletDeitado, null), { formato: "painel", perguntar: false });
  assert.deepEqual(resolver("painel", celular, null), { formato: "app", perguntar: false });
  assert.deepEqual(resolver("painel", { ...pc, apk: true }, null), { formato: "app", perguntar: false });
});

test("valores guardados estranhos voltam ao padrão", () => {
  assert.equal(lerPreferencia(null), "auto");
  assert.equal(lerPreferencia("xyz"), "auto");
  assert.equal(lerPreferencia("painel"), "painel");
  assert.equal(lerResposta("auto"), null);
  assert.equal(lerResposta("app"), "app");
  assert.deepEqual(OPCOES.map((o) => o.id), ["auto", "app", "painel"]);
});
