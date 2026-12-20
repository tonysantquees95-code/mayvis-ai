import { useCallback } from "react";
import { perguntarIAcomFerramentas, pesquisarPelaConta } from "../ia/cliente";
import { responderAoVivo, cotacao, previsao, nomeDaMoeda } from "../ia/aoVivo";
import type { Recursos } from "../ia/ferramentas";
import { useMemoria } from "../memoria/MemoriaProvider";
import { comandoDeMemoria, contextoParaIA, resumoParaPessoa } from "../ia/memoria";
import { URL_API } from "@venus/nucleo";
import { sistemaDaConversa } from "../ia/personalidade";
import { nivelDoRaciocinio } from "../ia/raciocinio";
import { useMarketing } from "../empresa/MarketingProvider";
import { contextoDeMarketing } from "../empresa/marketing";
import type { Mensagem } from "../tipos";
import { useConversas } from "../sessao/ConversasProvider";
import { useId } from "../id/IdProvider";
import { responderComandoDeConta } from "../ajustes/executarConta";
import { useEmpresa } from "../empresa/EmpresaProvider";
import { contextoDaEmpresa } from "../empresa/logica";
import { usePreferencias } from "../ajustes/Preferencias";
import { falar } from "../voz/useVoz";
import { deveFalar } from "../voz/logica";
import { abrirNoApp } from "../id/Avatar";
import { useCatalogo } from "../empresa/CatalogoProvider";
import { useFormulariosDaLoja } from "../empresa/FormulariosDaLoja";
import { intencaoDaLoja } from "../empresa/lojaAdmin";
import { contextoDeCatalogo, perguntaDeProduto, respostaDeProduto } from "../empresa/catalogo";

const novoId = () => crypto.randomUUID();

/** Chat da conversa ATIVA. Cada resposta volta para a conversa que a pediu, mesmo que o usuário troque de conversa. */
export function useChat() {
  const { ativa, anexar, estaEnviando, marcarEnviando } = useConversas();
  const enviando = estaEnviando(ativa.id);
  const conta = useId();
  const { empresa } = useEmpresa();
  const mk = useMarketing();
  const { prefs } = usePreferencias();
  const cat = useCatalogo();
  const forms = useFormulariosDaLoja();
  const memoria = useMemoria();

  const enviar = useCallback(
    async (texto: string, porVoz = false) => {
      const limpo = texto.trim();
      const id = ativa.id;
      if (!limpo || estaEnviando(id)) return;
      const minha: Mensagem = { id: novoId(), autor: "eu", texto: limpo, quando: Date.now() };
      const historico = [...ativa.mensagens, minha];
      anexar(id, minha);
      marcarEnviando(id, true);
      const resposta = (texto: string, detalhe?: string): Mensagem => ({ id: novoId(), autor: "venus", texto, quando: Date.now(), ...(detalhe ? { detalhe } : {}) });
      try {
        // comandos de conta ("status da minha conta", "sair da minha conta aqui"…) a May resolve sozinha
        const local = await responderComandoDeConta(limpo, conta);
        if (local) {
          anexar(id, resposta(local.texto));
          if (deveFalar(porVoz, prefs.falarRespostas)) falar(local.texto);
          if (local.abrir) abrirNoApp(local.abrir);
          return;
        }
        // "lembra que…", "me chama de…", "esquece…", "o que você sabe sobre mim": a memória (fica na conta Vetorial ID)
        const pedidoMem = comandoDeMemoria(limpo);
        if (pedidoMem) {
          const t =
            pedidoMem.tipo === "listar" ? resumoParaPessoa(memoria.doc)
            : pedidoMem.tipo === "esquecer" ? (memoria.esquecerTrecho(pedidoMem.trecho) > 0 ? "Pronto, esqueci." : "Não encontrei nada sobre isso na minha memória.")
            : pedidoMem.tipo === "definir" ? (memoria.guardar(pedidoMem.valor, pedidoMem.categoria), pedidoMem.categoria === "apelido" ? `Prazer, ${pedidoMem.valor}! Vou te chamar assim.` : `Anotado: você mora em ${pedidoMem.valor}.`)
            : memoria.guardar(pedidoMem.texto) ? "Anotado! Vou lembrar disso." : "Isso eu já sabia!";
          const aviso = pedidoMem.tipo !== "listar" && !conta.sessao ? " Entre com o seu Vetorial ID para isso valer também no celular." : "";
          anexar(id, resposta(t + aviso));
          if (deveFalar(porVoz, prefs.falarRespostas)) falar(t);
          return;
        }
        // "cadastrar produto" / "atualizar produto": abre a janelinha (como no celular) em vez de virar conversa
        const intencao = intencaoDaLoja(limpo);
        if (intencao) {
          const aviso = intencao === "cadastrar" ? "Abri a janelinha para cadastrar o produto." : "Abri a janelinha para atualizar o produto.";
          anexar(id, resposta(aviso));
          forms.abrir(intencao, (t) => { anexar(id, resposta(t)); if (deveFalar(porVoz, prefs.falarRespostas)) falar(t); });
          return;
        }
        // comandos do computador (abrir programa, volume, bloquear a tela) agora são com o Marvin
        // preço e estoque vêm direto do site (catálogo guardado, renovado se tiver mais de 2 min): rápido e sem inventar
        let produtos = cat.produtos;
        if (perguntaDeProduto(limpo)) {
          produtos = await cat.garantir(120_000);
          const direta = respostaDeProduto(produtos, limpo);
          if (direta) {
            anexar(id, resposta(direta));
            if (deveFalar(porVoz, prefs.falarRespostas)) falar(direta);
            return;
          }
        }
        // dólar, previsão do tempo e notícias/preços de agora: dados reais (como no celular), não "não consigo ver"
        const hist = historico.map((m) => ({ papel: m.autor === "eu" ? ("user" as const) : ("assistant" as const), texto: m.texto }));
        const aoVivo = await responderAoVivo(limpo, { cidadePadrao: empresa.cidade, urlApi: URL_API, historico: hist }).catch(() => undefined);
        if (aoVivo) {
          const fonte = aoVivo.fontes?.[0] ? `\n\nFonte: ${aoVivo.fontes[0].titulo}` : "";
          anexar(id, resposta(aoVivo.texto + fonte));
          if (deveFalar(porVoz, prefs.falarRespostas)) falar(aoVivo.texto);
          return;
        }
        // ferramentas só de leitura (com o Vetorial ID): a May consulta loja, internet, cotação, tempo e Instagram quando precisa
        const recursos: Recursos = {
          produtos: () => cat.garantir(120_000),
          pesquisar: pesquisarPelaConta,
          cotacao: async (codigo) => (await cotacao({ codigo, nome: nomeDaMoeda(codigo) })).texto,
          previsao: async (cidade, dia) => (await previsao({ dia, cidade }, empresa.cidade)).texto,
          instagram: () => mk.resumoInstagram
        };
        const { texto: texto2, detalhe } = await perguntarIAcomFerramentas(
          sistemaDaConversa(contextoDaEmpresa(empresa), contextoParaIA(memoria.doc), contextoDeCatalogo(produtos, limpo), contextoDeMarketing(mk.todasAsIdeias, mk.postsDoCelular, mk.storiesDoCelular, Date.now(), mk.resumoInstagram)),
          historico.map((m) => ({ papel: m.autor === "eu" ? ("user" as const) : ("assistant" as const), texto: m.texto })),
          nivelDoRaciocinio(limpo),
          recursos
        );
        anexar(id, resposta(texto2, detalhe));
        if (deveFalar(porVoz, prefs.falarRespostas)) falar(texto2);
      } catch (e) {
        anexar(id, resposta(e instanceof Error && e.message ? e.message : "Não consegui falar com o servidor agora. Tente de novo em instantes."));
      } finally {
        marcarEnviando(id, false);
      }
    },
    [ativa, anexar, estaEnviando, marcarEnviando, conta, empresa, mk.todasAsIdeias, mk.postsDoCelular, mk.storiesDoCelular, mk.resumoInstagram, cat, forms, prefs.falarRespostas, memoria]
  );

  return { mensagens: ativa.mensagens, enviando, enviar };
}
