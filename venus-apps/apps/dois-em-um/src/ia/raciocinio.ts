/**
 * Raciocínio sob medida (o mesmo do celular, em Raciocinio.kt): mede quanto cada pergunta pede de raciocínio.
 *  - "rapido": papo, comandos e perguntas diretas, sem "pensar" por dentro (resposta em ~1 s);
 *  - "pensar": decisões, comparações, estratégia e explicações (pensa um pouco);
 *  - "fundo": lógica, enigmas e contas com enunciado (pensa bastante e confere as contas).
 */
export type Nivel = "rapido" | "pensar" | "fundo";

/** O esforço de raciocínio da Groq (gpt-oss) em cada nível. */
export const ESFORCO: Record<Nivel, "low" | "medium" | "high"> = { rapido: "low", pensar: "medium", fundo: "high" };

/** Quanto esperar a resposta em cada nível (pensar mais demora mais). */
export const TEMPO_MS: Record<Nivel, number> = { rapido: 8_000, pensar: 30_000, fundo: 60_000 };

export const INSTRUCOES_PROFUNDAS =
  "Esta pergunta pede raciocínio: aqui vale responder mais completo que no papo (até 8 frases), sem markdown. " +
  "Antes de responder, pense passo a passo por dentro: identifique o que foi perguntado e os dados dados; desconfie de pegadinhas " +
  "e de palavras ambíguas; faça as contas com cuidado e confira o resultado por outro caminho; considere hipóteses alternativas. " +
  "Na resposta, diga primeiro a conclusão, depois explique o porquê em frases claras e encadeadas. Se faltar algum dado, diga qual " +
  "e qual hipótese você usou. Em decisões de negócio, traga números, riscos e uma recomendação prática.";

const SINAIS_FUNDO = [
  // lógica, enigmas e dedução
  /\bo que e o que e\b|\b(?:adivinha|adivinhacao|adivinhe)\b/,
  /\b(?:charada|enigma|logica|raciocinio|deduz|deducao|pegadinha|silogismo|paradoxo|sequencia logica|qual (?:e )?o proximo numero)\b/,
  /\bse (?:todo|todos|toda|todas|nenhum|nenhuma|alguns|algumas)\b/,
  /\b(?:quem (?:e|eh) (?:o|a) (?:mais|culpad)|quem esta mentindo|quem mente|verdade ou mentira)\b/,
  // contas com enunciado
  /\b(?:quantos|quantas|quanto tempo|em quanto tempo|quanto (?:sobra|falta|custa cada|rende|lucro))\b.*\d.*\b(?:se|cada|por|levam|leva|demora|dividid)\b/,
  /\b(?:a mais que|a menos que|mais que|menos que|o dobro|a metade|o triplo)\b.*\b(?:quanto|quantos|quantas|qual)\b/,
  /\b(?:probabilidade|chance de|porcentagem de|regra de tres|media ponderada|juros compostos|equacao|resolva|calcule)\b/
];

const SINAIS_PENSAR = [
  // decisões, comparações, estratégia e explicações
  /\b(?:vale a pena|compensa|devo|deveria|qual (?:e )?(?:a )?melhor (?:opcao|estrategia|forma|jeito|escolha)|o que e melhor|pros e contras|vantagens e desvantagens)\b/,
  /\b(?:compare|comparar|diferenca entre|analise|analisa|avalie|avalia|estrategia|planejamento|plano de|como (?:posso|devo) (?:aumentar|melhorar|crescer|vender mais|reduzir))\b/,
  /\b(?:por que|porque sera|explique|explica (?:por que|como)|como funciona)\b/
];

const normalizar = (t: string) =>
  t.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().replace(/[^a-z0-9%$ ]/g, " ").replace(/\s+/g, " ").trim();

/** Quanto esta pergunta pede de raciocínio. */
export function nivelDoRaciocinio(frase: string): Nivel {
  const c = normalizar(frase);
  if (!c) return "rapido";
  if (SINAIS_FUNDO.some((r) => r.test(c))) return "fundo";
  // enunciados com vários números costumam ser problemas
  const numeros = (c.match(/\d+/g) ?? []).length;
  const palavras = c.split(" ").length;
  if (numeros >= 3 && palavras >= 10) return "fundo";
  if (SINAIS_PENSAR.some((r) => r.test(c)) || palavras >= 35) return "pensar";
  return "rapido";
}

/** O sistema da conversa com as instruções de raciocínio no fim, sem passar do tamanho que o servidor aceita. */
export function sistemaComRaciocinio(sistema: string | undefined, nivel: Nivel, limite = 3900): string | undefined {
  if (nivel === "rapido") return sistema?.slice(0, limite) || undefined;
  const base = (sistema ?? "").slice(0, limite - INSTRUCOES_PROFUNDAS.length - 2);
  return base ? `${base}\n\n${INSTRUCOES_PROFUNDAS}` : INSTRUCOES_PROFUNDAS;
}
