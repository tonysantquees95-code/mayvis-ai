import { useEffect, useRef, useState, type FormEvent } from "react";
import { IconeEnviar, IconeMais, IconeMenu, IconeMicrofone } from "../../components/Icones";
import { HolographicOrb } from "../../theming";
import { useChat } from "../../hooks/useChat";
import { useConversas } from "../../sessao/ConversasProvider";
import { useVoz } from "../../voz/useVoz";
import { BotaoInstalar } from "../../components/BotaoInstalar";
import { AvatarDeConta } from "../../id/Avatar";
import { useCatalogo } from "../../empresa/CatalogoProvider";
import { AcoesDaResposta } from "./AcoesDaResposta";
import { merecemAcoes } from "../../voz/logica";
import { SeloTrabalhando } from "../../components/SeloTrabalhando";

/** A pílula de status fica pelo menos `minimo` ms na tela, para dar tempo de ver mesmo quando a resposta é rápida. */
function useVisivelPorUmTempo(texto: string, minimo = 1500) {
  const [mostrado, setMostrado] = useState(texto);
  const desde = useRef(0);
  useEffect(() => {
    if (texto) {
      setMostrado((m) => { if (!m) desde.current = Date.now(); return texto; });
      return;
    }
    const falta = minimo - (Date.now() - desde.current);
    if (falta <= 0) { setMostrado(""); return; }
    const t = setTimeout(() => setMostrado(""), falta);
    return () => clearTimeout(t);
  }, [texto, minimo]);
  return mostrado;
}

/** Sem aoAbrirMenu (formato painel), o botão do menu some: a barra já fica fixa ao lado. */
export function ChatPanel({ aoAbrirMenu }: { aoAbrirMenu?: () => void }) {
  const { mensagens, enviando, enviar } = useChat();
  const { ativa, novaConversa } = useConversas();
  const catalogo = useCatalogo();
  const [texto, setTexto] = useState("");
  const fim = useRef<HTMLDivElement>(null);
  // falou: o que foi entendido vai direto para a May, como no celular
  const voz = useVoz((t) => void enviar(t, true));

  const estadoOrbe = voz.estado === "gravando" ? "ouvindo" : enviando || voz.estado === "transcrevendo" ? "pensando" : "ocioso";
  const fazendo = useVisivelPorUmTempo(
    voz.estado === "gravando" ? "Ouvindo…" : voz.estado === "transcrevendo" ? "Entendendo o que você disse…" : enviando ? "Pensando…" : "",
  );
  const podeFalar = !enviando && voz.estado !== "transcrevendo";

  useEffect(() => {
    fim.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [mensagens, enviando]);

  function aoEnviar(e: FormEvent) {
    e.preventDefault();
    void enviar(texto);
    setTexto("");
  }

  return (
    <section aria-label="Chat com a Mayvis AI" className="flex min-h-0 min-w-0 flex-1 flex-col">
      {/* como nos apps de IA: o orbe virou um ícone redondo pequeno no topo, no centro; tocar nele = falar */}
      <header className="grid grid-cols-[minmax(0,1fr)_auto_minmax(0,1fr)] items-center gap-2 border-b border-borda px-2 py-2.5">
        <div className="flex min-w-0 items-center gap-1">
          {aoAbrirMenu && <button type="button" onClick={aoAbrirMenu} aria-label="Abrir menu e histórico" className="grid size-11 shrink-0 place-items-center rounded-full text-suave hover:text-texto">
            <IconeMenu />
          </button>}
          <h2 className="truncate text-base font-semibold">{mensagens.length === 0 ? "Nova conversa" : ativa.titulo}</h2>
        </div>
        <button
          type="button"
          onClick={voz.alternar}
          disabled={!podeFalar}
          aria-label={voz.estado === "gravando" ? "Parar de gravar e enviar" : "Falar com a Mayvis AI"}
          aria-pressed={voz.estado === "gravando"}
          className="emblema-mayvis grid size-12 place-items-center overflow-hidden rounded-full border border-white/15 bg-[#0b0b14] shadow-lg shadow-black/40 active:scale-95"
        >
          <HolographicOrb tamanho={48} estado={estadoOrbe} />
        </button>
        <div className="flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={novaConversa}
            aria-label="Nova conversa"
            className="grid size-11 place-items-center rounded-full bg-venus text-sobre-venus shadow-md shadow-venus/30 active:scale-95"
          >
            <IconeMais />
          </button>
          <AvatarDeConta />
          <BotaoInstalar />
        </div>
      </header>

      {catalogo.estado === "atualizando" && catalogo.produtos.length === 0 && (
        <p role="status" className="border-b border-borda px-4 py-1.5 text-center text-xs text-suave">Buscando os produtos e preços da loja…</p>
      )}


      <ol className="flex min-h-0 flex-1 flex-col gap-3 overflow-y-auto px-4 py-4" aria-live="polite">
        {mensagens.map((m) => (
          <li
            key={m.id}
            className={`max-w-[85%] whitespace-pre-wrap rounded-2xl px-4 py-2.5 text-sm leading-relaxed
              ${m.autor === "eu" ? "self-end bg-venus text-sobre-venus" : "self-start border border-borda bg-painel/75 backdrop-blur"}`}
          >
            {m.texto}
            {m.autor === "venus" && merecemAcoes(m.texto) && <AcoesDaResposta texto={m.texto} />}
            {m.autor === "venus" && m.detalhe && <span className="mt-1 block text-[10px] leading-tight text-suave/60">{m.detalhe}</span>}
          </li>
        ))}
        {mensagens.length === 0 && (
          <li className="m-auto flex max-w-xs flex-col items-center gap-4 text-center text-suave">
            <p className="text-sm">Oi! Eu sou a May, da Mayvis AI. Esta é uma conversa nova: pergunte o que quiser.</p>
          </li>
        )}
        {enviando && <li className="self-start text-sm text-suave">Mayvis AI está digitando…</li>}
        <div ref={fim} />
      </ol>

      {/* pílula de status acima da caixa de texto, só enquanto ela ouve ou trabalha */}
      <p role="status" aria-live="polite" className="px-4">
        {fazendo && (
          <span className="mb-1.5 inline-flex max-w-full items-center gap-2 rounded-full border border-borda bg-painel/90 py-1.5 pl-2 pr-3.5 text-xs font-medium text-venus">
            <SeloTrabalhando tamanho={18} />
            <span className="truncate">{fazendo}</span>
          </span>
        )}
      </p>
      {voz.erro && <p role="alert" className="px-4 pb-1 text-xs text-rose-400">{voz.erro}</p>}
      <form onSubmit={aoEnviar} className="flex gap-2 border-t border-borda p-3">
        <input
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          placeholder="Escreva para a May…"
          className="min-w-0 flex-1 rounded-full border border-borda bg-painel px-4 py-2.5 text-sm outline-none focus:border-venus"
        />
        <button
          type="button"
          onClick={voz.alternar}
          disabled={!podeFalar}
          aria-label={voz.estado === "gravando" ? "Parar de gravar e enviar" : "Falar com a Mayvis AI"}
          aria-pressed={voz.estado === "gravando"}
          title={voz.estado === "gravando" ? "Gravando… toque para enviar" : voz.estado === "transcrevendo" ? "Entendendo o que você disse…" : "Falar com a May"}
          className={`grid size-11 place-items-center rounded-full border border-borda transition active:scale-95 disabled:opacity-40
            ${voz.estado === "gravando" ? "animate-pulse bg-rose-500 text-white" : "bg-painel text-suave hover:text-texto"}`}
        >
          <IconeMicrofone />
        </button>
        <button
          type="submit"
          disabled={enviando || !texto.trim()}
          aria-label="Enviar"
          className="grid size-11 place-items-center rounded-full bg-venus text-sobre-venus disabled:opacity-40"
        >
          <IconeEnviar />
        </button>
      </form>
    </section>
  );
}
