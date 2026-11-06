import { normalizarTexto } from "../../compartilhado/utilitarios/textos.js";

function correspondeStatus(emprestimo, status, hoje = new Date()) {
  if (!status || status === "TODOS") return true;

  if (status === "A_VENCER") {
    if (emprestimo.status === "DEVOLVIDO" || emprestimo.status === "ATRASADO") {
      return false;
    }

    const inicio = new Date(hoje);
    inicio.setHours(0, 0, 0, 0);
    const limite = new Date(inicio);
    limite.setDate(limite.getDate() + 7);
    const prevista = new Date(`${emprestimo.dataDevolucaoPrevista}T00:00:00`);

    return prevista >= inicio && prevista <= limite;
  }

  return emprestimo.status === status;
}

function estaDentroDoPeriodo(dataEmprestimo, dataDevolucao, inicio, fim) {
  if (!inicio && !fim) return true;
  if (inicio && (!dataEmprestimo || dataEmprestimo < inicio)) return false;
  if (fim && (!dataDevolucao || dataDevolucao > fim)) return false;
  return true;
}

function filtrarEmprestimos(emprestimos, filtros, hoje = new Date()) {
  const termo = normalizarTexto(filtros.termo);
  const status = filtros.status || "TODOS";
  const statusAba = filtros.statusAba || "EMPRESTADO";
  const usuario = filtros.usuario || "TODOS";

  return emprestimos.filter((emprestimo) => {
    const titulo = normalizarTexto(emprestimo.obra?.titulo);

    return (!termo || titulo.includes(termo))
      && correspondeStatus(emprestimo, status, hoje)
      && correspondeStatus(emprestimo, statusAba, hoje)
      && (statusAba !== "DEVOLVIDO" || foiDevolvidoNoMes(emprestimo, hoje))
      && (usuario === "TODOS" || String(emprestimo.usuario?.id) === usuario)
      && estaDentroDoPeriodo(
        emprestimo.dataEmprestimo,
        emprestimo.dataDevolucaoPrevista,
        filtros.dataInicial || "",
        filtros.dataFinal || "",
      );
  });
}

function foiDevolvidoNoMes(emprestimo, referencia = new Date()) {
  const prefixoMes = [
    referencia.getFullYear(),
    String(referencia.getMonth() + 1).padStart(2, "0"),
  ].join("-");

  return emprestimo.status === "DEVOLVIDO"
    && String(emprestimo.dataDevolucaoReal || "").startsWith(`${prefixoMes}-`);
}

function resumirEmprestimos(emprestimos, referencia = new Date()) {
  return emprestimos.reduce(
    (resumo, emprestimo) => {
      if (emprestimo.status === "EMPRESTADO") resumo.emprestados++;
      if (emprestimo.status === "ATRASADO") resumo.atrasados++;
      if (
        emprestimo.status === "EMPRESTADO"
        && emprestimo.diasRestantes >= 0
        && emprestimo.diasRestantes <= 3
      ) {
        resumo.aVencer++;
      }
      if (foiDevolvidoNoMes(emprestimo, referencia)) {
        resumo.devolvidosNoMes++;
      }

      return resumo;
    },
    { emprestados: 0, aVencer: 0, atrasados: 0, devolvidosNoMes: 0 },
  );
}

function classeStatus(status) {
  if (status === "ATRASADO") return "overdue";
  if (status === "DEVOLVIDO") return "returned";
  return "borrowed";
}

function rotuloStatus(status) {
  if (status === "ATRASADO") return "Atrasado";
  if (status === "DEVOLVIDO") return "Devolvido";
  return "Emprestado";
}

export {
  classeStatus,
  correspondeStatus,
  estaDentroDoPeriodo,
  filtrarEmprestimos,
  rotuloStatus,
  resumirEmprestimos,
};
