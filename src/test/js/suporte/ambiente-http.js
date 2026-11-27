import { afterEach, beforeEach } from "node:test";

// Simula somente a resposta de rede; o cliente HTTP da aplicação continua real.
export function respostaJson(corpo, status = 200) {
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { "Content-Type": "application/problem+json" },
  });
}

/** Cada arquivo consumidor recebe chamadas, sessão e CSRF próprios. */
export function criarAmbienteHttp() {
  const ambiente = {};
  let originais;

  beforeEach(() => {
    // Guarda inclusive propriedades ausentes para restaurar o ambiente exato.
    originais = Object.fromEntries(
      ["fetch", "document", "window"].map((nome) => [
        nome,
        Object.getOwnPropertyDescriptor(globalThis, nome),
      ]),
    );
    ambiente.chamadas = [];
    ambiente.redirecionamentos = [];
    ambiente.token = "csrf-fixture";
    ambiente.responder = () => respostaJson({});

    // Entrega os mesmos metadados que uma página autenticada disponibiliza.
    globalThis.document = {
      querySelector(seletor) {
        const valores = {
          'meta[name="_csrf"]': ambiente.token,
          'meta[name="_csrf_header"]': "X-CSRF-TOKEN",
          'meta[name="_contexto_navegacao"]': "biblioteca-fixture",
        };
        return valores[seletor]
          ? { getAttribute: () => valores[seletor] }
          : null;
      },
    };
    globalThis.window = {
      location: {
        origin: "http://localhost",
        assign: (url) => ambiente.redirecionamentos.push(url),
      },
    };
    globalThis.fetch = async (url, opcoes = {}) => {
      ambiente.chamadas.push({ url: String(url), opcoes });
      return ambiente.responder(String(url), opcoes);
    };
  });

  afterEach(() => {
    // Nenhum cenário pode deixar uma sessão ou resposta falsa para o seguinte.
    for (const [nome, descritor] of Object.entries(originais)) {
      if (descritor) Object.defineProperty(globalThis, nome, descritor);
      else delete globalThis[nome];
    }
  });

  return ambiente;
}
