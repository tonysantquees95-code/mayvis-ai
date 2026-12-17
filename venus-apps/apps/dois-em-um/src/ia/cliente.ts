import { URL_API } from "@venus/nucleo";
import { ESFORCO, TEMPO_MS, sistemaComRaciocinio, type Nivel } from "./raciocinio";
import { AVISO_FERRAMENTAS, DECLARACOES, conversarComFerramentas, type MensagemOpenAI, type Recursos, type RespostaDoModelo } from "./ferramentas";

export interface MensagemIA { papel: "user" | "assistant"; texto: string }

let tokenDaConta = "";
/** O Sincronizador avisa aqui quem está logado: com o Vetorial ID a IA é a mesma do celular. */
export function definirTokenIA(t: string | undefined) { tokenDaConta = t ?? ""; }

// mesma ordem do celular: o llama-3.3 pode não estar liberado na Groq (404), por isso é o último
const MODELOS = ["openai/gpt-oss-120b", "openai/gpt-oss-20b", "llama-3.3-70b-versatile"];

async function pelaConta(sistema: string | undefined, mensagens: MensagemIA[], nivel: Nivel): Promise<string> {
  let ultimo = "";
  for (const model of MODELOS) {
    const r = await fetch(`${URL_API}/ia/v1/chat/completions`, {
      method: "POST",
      signal: AbortSignal.timeout(TEMPO_MS[nivel]),
      headers: { "content-type": "application/json", authorization: `Bearer ${tokenDaConta}` },
      body: JSON.stringify({
        model,
        messages: [...(sistema ? [{ role: "system", content: sistema }] : []), ...mensagens.map((m) => ({ role: m.papel, content: m.texto }))],
        // raciocínio sob medida: papo sem "pensar" (rápido); decisão pensa um pouco; lógica e contas pensam a fundo
        ...(model.startsWith("openai/gpt-oss") ? { reasoning_effort: ESFORCO[nivel] } : {})
      })
    });
    if (r.status === 401 || r.status === 409) throw new Error("conta");
    if (r.ok) {
      const j = (await r.json()) as { choices?: { message?: { content?: string } }[] };
      const t = j.choices?.[0]?.message?.content?.trim();
      if (t) return t;
      ultimo = "vazia";
      continue;
    }
    ultimo = String(r.status);
    if (r.status !== 429 && r.status !== 404 && r.status !== 400 && r.status < 500) break; // modelo não liberado: tenta o próximo
  }
  throw new Error(`ia:${ultimo}`);
}

async function pelaRota(sistema: string | undefined, mensagens: MensagemIA[], nivel: Nivel): Promise<string> {
  const r = await fetch(`${URL_API}/v1/chat`, {
    method: "POST",
    // lógica e contas vão para quem pensa (no servidor: DeepSeek com raciocínio, ou a Groq no esforço alto)
    signal: AbortSignal.timeout(nivel === "fundo" ? 100_000 : nivel === "pensar" ? 40_000 : 15_000),
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ sistema: sistema?.slice(0, 3900) || undefined, mensagens, ...(nivel === "fundo" ? { tarefa: "logica" } : {}) })
  });
  if (!r.ok) {
    let codigo = "";
    try { codigo = String(((await r.json()) as { erro?: { codigo?: string } }).erro?.codigo ?? "").slice(0, 40); } catch { /* sem corpo */ }
    throw new Error(`rota:${r.status}${codigo ? `:${codigo}` : ""}`);
  }
  const d = (await r.json()) as { resposta?: string };
  if (!d.resposta) throw new Error("rota:vazia");
  return d.resposta;
}

const seg = (ms: number) => `${(ms / 1000).toFixed(1).replace(".", ",")}s`;
const motivo = (e: unknown) => (e instanceof DOMException && (e.name === "TimeoutError" || e.name === "AbortError") ? "tempo esgotado" : e instanceof Error ? e.message.slice(0, 40) : "erro");

/** Pergunta à May. Logado: pela IA da conta (a do celular); se falhar (ou sem conta), pela rota pública. */
export async function perguntarIA(sistema: string | undefined, mensagens: MensagemIA[], nivel: Nivel = "rapido"): Promise<string> {
  return (await perguntarIAcomDetalhe(sistema, mensagens, nivel)).texto;
}

/** Igual ao perguntarIA, mas devolve também o caminho e os tempos de cada tentativa (ex.: "conta: 429 em 0,4s → rota: ok em 2,1s"). */
export async function perguntarIAcomDetalhe(sistema: string | undefined, mensagens: MensagemIA[], nivel: Nivel = "rapido"): Promise<{ texto: string; detalhe: string }> {
  const recentes = mensagens.slice(-20);
  const sis = sistemaComRaciocinio(sistema, nivel);
  const passos: string[] = [];
  if (tokenDaConta) {
    const t0 = performance.now();
    try {
      const texto = await pelaConta(sis, recentes, nivel);
      return { texto, detalhe: `conta: ok em ${seg(performance.now() - t0)}` };
    } catch (e) { passos.push(`conta: ${motivo(e)} em ${seg(performance.now() - t0)}`); }
  } else passos.push("sem login na conta");
  const t1 = performance.now();
  try {
    const texto = await pelaRota(sis, recentes, nivel);
    passos.push(`rota: ok em ${seg(performance.now() - t1)}`);
    return { texto, detalhe: passos.join(" → ") };
  } catch (e) {
    const detalhe = e instanceof Error ? e.message : "";
    throw new Error(/rota:(401|403)/.test(detalhe) ? "Entre com o seu Vetorial ID (em Ajustes) para a May responder." : navigator.onLine === false ? "Sem internet." : `Não consegui falar com o servidor agora${detalhe ? ` (${detalhe})` : ""}. Tente de novo em instantes.`);
  }
}

/** Pesquisa na internet pela conta (Tavily no servidor), para a ferramenta pesquisar_na_internet. */
export async function pesquisarPelaConta(pergunta: string): Promise<{ resposta: string; fontes: { titulo: string; url: string; trecho?: string }[] }> {
  if (!tokenDaConta) throw new Error("sem conta");
  const r = await fetch(`${URL_API}/ia/v1/pesquisa`, {
    method: "POST",
    signal: AbortSignal.timeout(20_000),
    headers: { "content-type": "application/json", authorization: `Bearer ${tokenDaConta}` },
    body: JSON.stringify({ pergunta })
  });
  if (!r.ok) throw new Error(`pesquisa ${r.status}`);
  const d = (await r.json()) as { resposta?: string; fontes?: { titulo: string; url: string; trecho?: string }[] };
  return { resposta: d.resposta ?? "", fontes: Array.isArray(d.fontes) ? d.fontes : [] };
}

// as ferramentas vão só nos gpt-oss (os mesmos do celular); o llama fica para a conversa simples de reserva
const MODELOS_COM_FERRAMENTAS = MODELOS.filter((m) => m.startsWith("openai/gpt-oss"));

/**
 * Como o perguntarIAcomDetalhe, mas com as ferramentas só de leitura (loja, internet, cotação, tempo, Instagram).
 * Só com o Vetorial ID: sem conta, ou se algo falhar, responde do jeito de sempre (sem ferramentas).
 */
export async function perguntarIAcomFerramentas(sistema: string | undefined, mensagens: MensagemIA[], nivel: Nivel, recursos: Recursos): Promise<{ texto: string; detalhe: string }> {
  if (!tokenDaConta) return perguntarIAcomDetalhe(sistema, mensagens, nivel);
  const sis = sistemaComRaciocinio([sistema, AVISO_FERRAMENTAS].filter(Boolean).join("\n\n"), nivel);
  const inicio: MensagemOpenAI[] = [{ role: "system", content: sis ?? "" }, ...mensagens.slice(-20).map((m): MensagemOpenAI => (m.papel === "user" ? { role: "user", content: m.texto } : { role: "assistant", content: m.texto }))];
  const t0 = performance.now();
  let falha = "";
  for (const model of MODELOS_COM_FERRAMENTAS) {
    try {
      const chamar = async (messages: MensagemOpenAI[], comFerramentas: boolean): Promise<RespostaDoModelo> => {
        const r = await fetch(`${URL_API}/ia/v1/chat/completions`, {
          method: "POST",
          signal: AbortSignal.timeout(TEMPO_MS[nivel]),
          headers: { "content-type": "application/json", authorization: `Bearer ${tokenDaConta}` },
          // na última rodada as ferramentas continuam declaradas (o histórico tem consultas), mas com tool_choice "none"
          body: JSON.stringify({ model, messages, tools: DECLARACOES, tool_choice: comFerramentas ? "auto" : "none", reasoning_effort: ESFORCO[nivel] })
        });
        if (r.status === 401 || r.status === 409) throw new Error("conta");
        if (!r.ok) throw new Error(String(r.status));
        const j = (await r.json()) as { choices?: { message?: RespostaDoModelo }[] };
        return j.choices?.[0]?.message ?? {};
      };
      const { texto, consultas } = await conversarComFerramentas(inicio, chamar, recursos);
      const usadas = consultas.length ? ` (consultou: ${[...new Set(consultas)].join(", ")})` : "";
      return { texto, detalhe: `conta com ferramentas: ok em ${seg(performance.now() - t0)}${usadas}` };
    } catch (e) {
      falha = motivo(e);
      if (falha === "conta") break;
    }
  }
  const r = await perguntarIAcomDetalhe(sistema, mensagens, nivel);
  return { texto: r.texto, detalhe: `ferramentas: ${falha} em ${seg(performance.now() - t0)} → ${r.detalhe}` };
}
