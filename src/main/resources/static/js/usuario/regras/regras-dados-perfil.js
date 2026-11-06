function obterDigitosTelefoneNacional(valor) {
  const numeros = String(valor || "").replace(/\D/g, "");
  return numeros.length >= 12 && numeros.startsWith("55")
    ? numeros.slice(2, 13)
    : numeros.slice(0, 11);
}

function formatarTelefone(valor) {
  const numeros = obterDigitosTelefoneNacional(valor);
  if (numeros.length === 11) {
    return `(${numeros.slice(0, 2)}) ${numeros.slice(2, 7)}-${numeros.slice(7)}`;
  }
  if (numeros.length === 10) {
    return `(${numeros.slice(0, 2)}) ${numeros.slice(2, 6)}-${numeros.slice(6)}`;
  }
  return valor || "Não informado";
}

function formatarTelefoneParaEntrada(valor) {
  const numeros = obterDigitosTelefoneNacional(valor);
  if (numeros.length <= 2) return numeros;
  const ddd = numeros.slice(0, 2);
  const local = numeros.slice(2);
  if (local.length <= 4) return `(${ddd}) ${local}`;
  const separacao = local.length > 8 ? 5 : 4;
  return `(${ddd}) ${local.slice(0, separacao)}-${local.slice(separacao)}`;
}

function telefoneTemQuantidadeValida(valor) {
  const quantidade = String(valor || "").replace(/\D/g, "").length;
  return quantidade === 0 || quantidade === 10 || quantidade === 11;
}

function criarDadosAtualizacaoPerfil({ nomeUsuario, email, telefone }) {
  const telefoneNormalizado = String(telefone || "").trim();
  return {
    nomeUsuario: String(nomeUsuario || "").trim(),
    email: String(email || "").trim(),
    telefone: telefoneNormalizado || null,
  };
}

export {
  criarDadosAtualizacaoPerfil,
  formatarTelefone,
  formatarTelefoneParaEntrada,
  obterDigitosTelefoneNacional,
  telefoneTemQuantidadeValida,
};
