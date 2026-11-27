/** Dicas por assunto para ajudar o visitante a contextualizar sua mensagem. */
const orientacoes = {
  DUVIDA: {
    introducao: "Use as orientações abaixo para explicar sua dúvida com clareza.",
    passos: [
      ["Explique sua dúvida", "Diga o que você quer saber ou qual informação não encontrou."],
      ["Indique a página", "Informe onde estava navegando e, se necessário, o nome da biblioteca."],
      ["Conte o que já tentou", "Isso ajuda a equipe a entender em qual etapa você precisa de ajuda."],
      ["Confira seu e-mail", "A resposta será enviada para o endereço informado no formulário."],
      ["Acompanhe o retorno", "Guarde o protocolo e acompanhe a resposta pelo e-mail informado."]
    ]
  },
  PROBLEMA: {
    introducao: "Use as orientações abaixo para descrever o problema com clareza.",
    passos: [
      ["Diga o que aconteceu", "Explique o problema e o resultado que você esperava."],
      ["Mostre o caminho", "Conte quais passos seguiu antes de encontrar o problema."],
      ["Localize a ocorrência", "Informe a página, a biblioteca e o horário aproximado em que aconteceu."],
      ["Identifique o dispositivo", "Diga se usou celular ou computador e qual navegador estava aberto."],
      ["Revise antes de enviar", "Confira seu e-mail e não inclua senhas ou dados de outras pessoas."]
    ]
  },
  SUGESTAO: {
    introducao: "Use as orientações abaixo como referência para explicar sua sugestão com clareza.",
    passos: [
      ["Apresente sua ideia", "Descreva a melhoria que você gostaria de encontrar no portal."],
      ["Conte a necessidade", "Explique qual dificuldade essa ideia ajudaria a resolver."],
      ["Indique onde aplicar", "Diga em qual página ou atividade a mudança seria mais útil."],
      ["Dê um exemplo", "Conte como você usaria essa melhoria no dia a dia."],
      ["Envie para avaliação", "A equipe analisará a proposta. O envio não garante a implementação."]
    ]
  },
  OUTRO: {
    introducao: "Use as orientações abaixo para escrever uma mensagem clara e explicar seu pedido.",
    passos: [
      ["Resuma o assunto", "Diga de forma direta por que você está entrando em contato."],
      ["Explique seu pedido", "Conte o que precisa e qual orientação espera receber."],
      ["Acrescente contexto", "Informe a página ou a biblioteca relacionada, quando houver."],
      ["Confira seus contatos", "Revise seu nome e e-mail para facilitar o retorno da equipe."],
      ["Guarde o protocolo", "Após a confirmação do envio, acompanhe a resposta pelo e-mail informado."]
    ]
  }
};

export function obterOrientacoesSuporte(assunto) {
  return Object.hasOwn(orientacoes, assunto) ? orientacoes[assunto] : null;
}
