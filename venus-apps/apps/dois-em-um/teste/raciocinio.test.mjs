import test from "node:test";
import assert from "node:assert/strict";
import { nivelDoRaciocinio, sistemaComRaciocinio, ESFORCO, INSTRUCOES_PROFUNDAS } from "../src/ia/raciocinio.ts";

test("raciocínio sob medida: lógica e contas pensam a fundo", () => {
  for (const f of [
    "Se 5 máquinas fazem 5 peças em 5 minutos, quanto tempo 100 máquinas levam para fazer 100 peças?",
    "Se todos os gatos são mamíferos e alguns mamíferos voam, então algum gato voa?",
    "Qual a probabilidade de tirar dois seis jogando dois dados?",
    "Comprei 40 peças a 25 reais e vendi 30 a 59 reais, com 12% de taxa, quanto lucrei?"
  ]) assert.equal(nivelDoRaciocinio(f), "fundo", f);
});

test("raciocínio sob medida: decisão e explicação pensam um pouco", () => {
  for (const f of ["Qual a melhor estratégia para vender mais na Black Friday?", "Compare vender no Mercado Livre e vender só no meu site", "Por que o céu é azul?", "Vale a pena investir 3 mil reais em lingerie antes do natal?"])
    assert.equal(nivelDoRaciocinio(f), "pensar", f);
});

test("raciocínio sob medida: papo e perguntas diretas continuam rápidos", () => {
  for (const f of ["bom dia", "como foram as vendas hoje", "que horas são", "quanto é 2 mais 2", ""]) assert.equal(nivelDoRaciocinio(f), "rapido", f);
  assert.deepEqual(ESFORCO, { rapido: "low", pensar: "medium", fundo: "high" });
});

test("raciocínio sob medida: instruções vão no fim e cabem no limite do servidor", () => {
  assert.equal(sistemaComRaciocinio("Sou a May", "rapido"), "Sou a May");
  assert.equal(sistemaComRaciocinio(undefined, "rapido"), undefined);
  const s = sistemaComRaciocinio("Sou a May", "fundo");
  assert.ok(s.startsWith("Sou a May") && s.endsWith(INSTRUCOES_PROFUNDAS));
  const longo = sistemaComRaciocinio("x".repeat(5000), "pensar");
  assert.ok(longo.length <= 3900 && longo.endsWith(INSTRUCOES_PROFUNDAS));
  assert.equal(sistemaComRaciocinio(undefined, "fundo"), INSTRUCOES_PROFUNDAS);
});
