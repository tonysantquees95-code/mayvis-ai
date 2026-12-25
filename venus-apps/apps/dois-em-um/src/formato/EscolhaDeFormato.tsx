import { useState } from "react";
import { botaoPrimario } from "../ajustes/Controles";
import { OPCOES, type Formato, type Preferencia } from "./formato";
import { definirPreferencia, responderPergunta, useFormato } from "./useFormato";

/** Desenho pequeno de cada formato, no traço dos ícones do app (cor do tema). */
function Miniatura({ tipo }: { tipo: Preferencia }) {
  const t = { fill: "none", stroke: "currentColor", strokeWidth: 1.8, strokeLinecap: "round" as const, strokeLinejoin: "round" as const };
  return (
    <svg viewBox="0 0 64 40" width={64} height={40} aria-hidden className="text-venus">
      {tipo === "app" && <>
        <rect x="23" y="3" width="18" height="34" rx="4" {...t} />
        <path d="M27 10h10M27 16h7M30 22h7M27 28h6" {...t} />
      </>}
      {tipo === "painel" && <>
        <rect x="3" y="5" width="58" height="30" rx="4" {...t} />
        <path d="M15 5v30M47 5v30M7 11h4M7 16h4M7 21h4M20 12h22M20 18h10M33 18h9M20 24h22M51 12h6M51 17h5" {...t} />
      </>}
      {tipo === "auto" && <>
        <rect x="3" y="7" width="34" height="24" rx="3" {...t} />
        <rect x="43" y="5" width="16" height="30" rx="4" {...t} />
        <path d="M8 13h12M8 19h18M8 25h9M47 12h8M47 18h6" {...t} />
      </>}
    </svg>
  );
}

function Cartao({ id, nome, descricao, ativo, aoEscolher }: { id: Preferencia; nome: string; descricao: string; ativo: boolean; aoEscolher: () => void }) {
  return (
    <button type="button" role="radio" aria-checked={ativo} onClick={aoEscolher}
      className={`relative flex flex-col items-center gap-2 rounded-2xl border p-3 pt-4 text-center transition-colors ${ativo ? "border-venus bg-venus/10 ring-1 ring-venus/50" : "border-borda bg-painel hover:border-suave"}`}>
      {/* marca bem visível de qual está escolhido */}
      <span aria-hidden className={`absolute right-2 top-2 grid size-5 place-items-center rounded-full border text-[11px] font-bold ${ativo ? "border-venus bg-venus text-sobre-venus" : "border-borda text-transparent"}`}>✓</span>
      <Miniatura tipo={id} />
      <span className="text-sm font-semibold">{nome}</span>
      <span className="text-[11px] leading-tight text-suave">{descricao}</span>
    </button>
  );
}

/** Aparência › Formato da tela. */
export function EscolhaDeFormato({ titulo }: { titulo: string }) {
  const { pref, formato } = useFormato();
  return (
    <div className="flex flex-col gap-3">
      <h3 className={titulo}>Formato da tela</h3>
      <div role="radiogroup" aria-label="Formato da tela" className="grid grid-cols-1 gap-3 min-[420px]:grid-cols-3">
        {OPCOES.map((o) => <Cartao key={o.id} {...o} ativo={pref === o.id} aoEscolher={() => definirPreferencia(o.id)} />)}
      </div>
      <p className="text-xs text-suave">
        Agora: <b className="text-texto">{formato === "painel" ? "Painel" : "App"}</b>. Vale só neste aparelho. Em tela de celular fica sempre como app.
      </p>
    </div>
  );
}

/** Pergunta do início: só em tablet deitado ou janela estreita no computador, uma vez por aparelho. */
export function PerguntaDeFormato() {
  const [escolha, setEscolha] = useState<Formato>("painel");
  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-black/80 p-4 pb-[max(1rem,env(safe-area-inset-bottom))] pt-[max(1rem,env(safe-area-inset-top))]">
      <div role="dialog" aria-modal="true" aria-labelledby="pergunta-formato" className="flex max-h-full w-full max-w-md flex-col gap-4 overflow-y-auto rounded-2xl border border-borda p-5" style={{ background: "var(--color-painel)" }}>
        <div>
          <h2 id="pergunta-formato" className="text-xl font-black">Como você quer usar a Mayvis aqui?</h2>
          <p className="text-xs text-suave">Vale só neste aparelho. Dá para trocar depois em Aparência › Formato da tela.</p>
        </div>
        <div role="radiogroup" aria-label="Formato da tela" className="grid grid-cols-2 gap-3">
          {OPCOES.filter((o) => o.id !== "auto").map((o) => <Cartao key={o.id} {...o} ativo={escolha === o.id} aoEscolher={() => setEscolha(o.id as Formato)} />)}
        </div>
        <button type="button" onClick={() => responderPergunta(escolha)} className={botaoPrimario}>Usar {escolha === "painel" ? "o painel" : "o app"}</button>
      </div>
    </div>
  );
}
