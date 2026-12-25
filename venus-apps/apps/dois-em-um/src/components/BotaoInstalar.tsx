import { noDesktop } from "../desktop/ponte";
import { BotaoInstalarAtalho } from "../vetorial-kit/react.tsx";
import { prepararAtalho } from "../vetorial-kit/atalho.ts";

// o navegador oferece o atalho uma vez, às vezes antes de a conversa aparecer (ex.: ainda no login): guarda já
prepararAtalho();

/** "Instalar", no alto à direita (padrão dos apps web da suíte, pelo vetorial-kit): cria o atalho na tela inicial. */
export function BotaoInstalar() {
  return <BotaoInstalarAtalho escondido={noDesktop()} />;
}
