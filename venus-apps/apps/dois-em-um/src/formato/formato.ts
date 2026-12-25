// Formato da tela: "app" (igual ao app Android: chat + gaveta) ou "painel" (computador: barra fixa, área de trabalho e chat ao lado).
// Lógica pura (testada em teste/formato.test.mjs). A escolha fica guardada só NESTE aparelho, nunca na conta:
// o mesmo lojista usa o celular e o computador.

export type Preferencia = "auto" | "app" | "painel";
export type Formato = "app" | "painel";
export type Deteccao = Formato | "duvida";

export const CHAVE_PREFERENCIA = "mayvis.formato";
export const CHAVE_RESPOSTA = "mayvis.formato.resposta";
export const EVENTO = "mayvis:formato";

/** Abaixo disso o painel não cabe: fica sempre como app, mesmo escolhendo "Painel". */
export const LARGURA_MINIMA_PAINEL = 768;
/** A partir daqui, com mouse, é computador: painel sem perguntar. */
export const LARGURA_PAINEL = 1024;

export interface Aparelho {
  largura: number;
  /** Tem mouse ou touchpad (pointer: fine). */
  mouse: boolean;
  /** Rodando dentro do APK (Capacitor). */
  apk: boolean;
}

/** Descobre sozinho pela largura da tela e pelo mouse (não pelo nome do aparelho). */
export function detectar(a: Aparelho): Deteccao {
  if (a.apk || a.largura < LARGURA_MINIMA_PAINEL) return "app";
  if (a.largura >= LARGURA_PAINEL && a.mouse) return "painel";
  return "duvida"; // tablet deitado, ou janela estreita no computador
}

export function lerPreferencia(valor: string | null | undefined): Preferencia {
  return valor === "app" || valor === "painel" ? valor : "auto";
}

export function lerResposta(valor: string | null | undefined): Formato | null {
  return valor === "app" || valor === "painel" ? valor : null;
}

/** Formato que vale agora, e se a pergunta do início deve aparecer. */
export function resolver(pref: Preferencia, a: Aparelho, resposta: Formato | null): { formato: Formato; perguntar: boolean } {
  if (a.apk || a.largura < LARGURA_MINIMA_PAINEL) return { formato: "app", perguntar: false };
  if (pref !== "auto") return { formato: pref, perguntar: false };
  const d = detectar(a);
  if (d !== "duvida") return { formato: d, perguntar: false };
  return { formato: resposta ?? "app", perguntar: resposta === null };
}

export const OPCOES: { id: Preferencia; nome: string; descricao: string }[] = [
  { id: "auto", nome: "Automático", descricao: "A Mayvis vê o tamanho da tela e escolhe" },
  { id: "app", nome: "App", descricao: "Igual ao celular: conversa e menu lateral" },
  { id: "painel", nome: "Painel", descricao: "Barra fixa, sua loja no meio e a conversa ao lado" }
];
