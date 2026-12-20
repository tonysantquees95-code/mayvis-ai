import { createContext, useCallback, useContext, useMemo, type ReactNode } from "react";
import { usePersistido } from "../hooks/usePersistido";
import { useId } from "../id/IdProvider";
import { apagarTudo, esquecer, esquecerItem, lembrar, lerDoc, mesclar, vazio, type DocMemoria, type ItemDeMemoria } from "../ia/memoria";

interface ValorMemoria {
  doc: DocMemoria;
  /** Guarda um fato ("fato") ou um valor único (apelido, cidade). Devolve false se já sabia. */
  guardar: (texto: string, categoria?: string) => boolean;
  esquecerTrecho: (trecho: string) => number;
  esquecerUm: (item: ItemDeMemoria) => void;
  apagarTodas: () => void;
  /** O Sincronizador entrega aqui o que veio da conta (já mesclado com o daqui). */
  receber: (remoto: DocMemoria) => void;
}

const Ctx = createContext<ValorMemoria | null>(null);

/** Memória da May, separada por conta neste aparelho (quem entra com outra conta não herda a de antes). */
export function MemoriaProvider({ children }: { children: ReactNode }) {
  const { sessao } = useId();
  const [bruto, setBruto] = usePersistido<unknown>(`may:memoria:${sessao?.usuario.id ?? "sem-conta"}`, vazio());
  const doc = useMemo(() => lerDoc(bruto), [bruto]);

  const guardar = useCallback((texto: string, categoria = "fato") => {
    const r = lembrar(doc, texto, categoria);
    if (r.novo) setBruto(r.doc);
    return r.novo;
  }, [doc, setBruto]);
  const esquecerTrecho = useCallback((trecho: string) => {
    const r = esquecer(doc, trecho);
    if (r.apagados) setBruto(r.doc);
    return r.apagados;
  }, [doc, setBruto]);
  const esquecerUm = useCallback((item: ItemDeMemoria) => setBruto((d: unknown) => esquecerItem(lerDoc(d), item)), [setBruto]);
  const apagarTodas = useCallback(() => setBruto((d: unknown) => apagarTudo(lerDoc(d))), [setBruto]);
  const receber = useCallback((remoto: DocMemoria) => setBruto((d: unknown) => mesclar(lerDoc(d), remoto)), [setBruto]);

  const v = useMemo(() => ({ doc, guardar, esquecerTrecho, esquecerUm, apagarTodas, receber }), [doc, guardar, esquecerTrecho, esquecerUm, apagarTodas, receber]);
  return <Ctx.Provider value={v}>{children}</Ctx.Provider>;
}

export function useMemoria() {
  const v = useContext(Ctx);
  if (!v) throw new Error("useMemoria fora do MemoriaProvider");
  return v;
}
