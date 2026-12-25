import { useEffect, useState } from "react";
import { CHAVE_PREFERENCIA, CHAVE_RESPOSTA, EVENTO, lerPreferencia, lerResposta, resolver, type Aparelho, type Formato, type Preferencia } from "./formato";

const ler = (k: string) => { try { return localStorage.getItem(k); } catch { return null; } };
const gravar = (k: string, v: string) => { try { localStorage.setItem(k, v); } catch { /* vale só agora */ } window.dispatchEvent(new Event(EVENTO)); };

function aparelho(): Aparelho {
  return {
    largura: window.innerWidth,
    mouse: window.matchMedia?.("(pointer: fine)").matches ?? false,
    apk: !!(globalThis as any).Capacitor?.isNativePlatform?.()
  };
}

/** Escolha da pessoa em Aparência › Formato da tela (Automático, App ou Painel). */
export function definirPreferencia(p: Preferencia) { gravar(CHAVE_PREFERENCIA, p); }
/** Resposta da pergunta do início (só aparece em tablet deitado ou janela estreita no computador). */
export function responderPergunta(f: Formato) { gravar(CHAVE_RESPOSTA, f); }

export function useFormato() {
  const calcular = () => {
    const pref = lerPreferencia(ler(CHAVE_PREFERENCIA));
    return { pref, ...resolver(pref, aparelho(), lerResposta(ler(CHAVE_RESPOSTA))) };
  };
  const [estado, setEstado] = useState(calcular);
  useEffect(() => {
    let quadro = 0;
    const atualizar = () => { cancelAnimationFrame(quadro); quadro = requestAnimationFrame(() => setEstado(calcular())); };
    const mouse = window.matchMedia?.("(pointer: fine)");
    window.addEventListener("resize", atualizar);
    window.addEventListener(EVENTO, atualizar);
    window.addEventListener("storage", atualizar);
    mouse?.addEventListener?.("change", atualizar);
    return () => {
      cancelAnimationFrame(quadro);
      window.removeEventListener("resize", atualizar);
      window.removeEventListener(EVENTO, atualizar);
      window.removeEventListener("storage", atualizar);
      mouse?.removeEventListener?.("change", atualizar);
    };
  }, []); // eslint-disable-line react-hooks/exhaustive-deps
  return estado;
}
