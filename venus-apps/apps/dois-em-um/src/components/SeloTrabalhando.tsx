// Selo de "trabalhando" da suíte Vetorial Tech: a esfera de pontos da Mayvis AI em miniatura,
// girando devagar, "respirando" e com os pontos acendendo em sequência (ciclo de 1,6 s).
// O mesmo desenho está no Android (SeloTrabalhando.kt da Mayvis AI) e nas ilhas do Painel Dev,
// do DeepNux e do Vetorial One. A cor vem do texto (currentColor), então segue o tema do app.
// Com "menos movimento" (sistema ou classe .sem-movimento), fica parado.
import { useEffect, useRef } from "react";

const N = 26;
export const CICLO_DO_SELO = 1.6;
const ESFERA = Array.from({ length: N }, (_, i) => {
  const y = 1 - (i / (N - 1)) * 2;
  const r = Math.sqrt(1 - y * y);
  const t = i * 2.399963;
  return [Math.cos(t) * r, y, Math.sin(t) * r] as const;
});

function semMovimento(): boolean {
  try {
    return document.documentElement.classList.contains("sem-movimento") || window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  } catch { return false; }
}

/** Desenha um quadro do selo. `t` em segundos; `lado` em pixels de CSS. */
export function desenharSelo(ctx: CanvasRenderingContext2D, t: number, cor: string, lado: number, parado = false): void {
  const fase = (t % CICLO_DO_SELO) / CICLO_DO_SELO;
  const respira = 0.9 + 0.1 * (0.5 - 0.5 * Math.cos(fase * 2 * Math.PI));
  const giro = t * 1.4;
  const c = lado / 2;
  const raio = lado * 0.36 * respira;
  ctx.clearRect(0, 0, lado, lado);
  ctx.fillStyle = cor;
  ctx.globalAlpha = Math.min(1, 0.22 + (respira - 0.9) * 2.4);
  ctx.beginPath(); ctx.arc(c, c, raio * 1.35, 0, Math.PI * 2); ctx.fill();
  const cg = Math.cos(giro), sg = Math.sin(giro), ct = Math.cos(0.45), st = Math.sin(0.45);
  const ponto = Math.max(1, lado / 16); // ~1 px de raio a 16 px, como no Android (dp)
  ESFERA.forEach(([x, y, z], i) => {
    const x1 = x * cg + z * sg;
    const z1 = -x * sg + z * cg;
    const y2 = y * ct - z1 * st;
    const z2 = y * st + z1 * ct;
    const prof = (z2 + 1) / 2;
    const onda = parado ? 0.5 : 0.5 + 0.5 * Math.sin((fase - i / N) * 2 * Math.PI);
    ctx.globalAlpha = Math.min(1, 0.25 + 0.5 * prof + 0.25 * onda);
    ctx.beginPath(); ctx.arc(c + x1 * raio, c + y2 * raio, ponto * (0.8 + 1.0 * prof), 0, Math.PI * 2); ctx.fill();
  });
  ctx.globalAlpha = 1;
}

export function SeloTrabalhando({ tamanho = 16, className = "" }: { tamanho?: number; className?: string }) {
  const tela = useRef<HTMLCanvasElement>(null);
  useEffect(() => {
    const el = tela.current;
    const ctx = el?.getContext("2d");
    if (!el || !ctx) return;
    const dpr = Math.min(3, window.devicePixelRatio || 1);
    el.width = Math.round(tamanho * dpr);
    el.height = Math.round(tamanho * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    const cor = () => getComputedStyle(el).color || "#B98CFF";
    const parado = semMovimento();
    if (parado) { desenharSelo(ctx, 0, cor(), tamanho, true); return; }
    const inicio = performance.now();
    let quadro = 0;
    const passo = (agora: number) => {
      if (document.visibilityState === "visible") desenharSelo(ctx, (agora - inicio) / 1000, cor(), tamanho);
      quadro = requestAnimationFrame(passo);
    };
    quadro = requestAnimationFrame(passo);
    return () => cancelAnimationFrame(quadro);
  }, [tamanho]);
  return <canvas ref={tela} aria-hidden="true" style={{ width: tamanho, height: tamanho }} className={`selo-trabalhando shrink-0 ${className}`} />;
}
