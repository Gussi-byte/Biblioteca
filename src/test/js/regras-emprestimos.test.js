import assert from "node:assert/strict";
import test from "node:test";

import {
  classeStatus,
  correspondeStatus,
  estaDentroDoPeriodo,
  filtrarEmprestimos,
  rotuloStatus,
  resumirEmprestimos,
} from "../../main/resources/static/js/emprestimo/regras/regras-emprestimos.js";
import { normalizarBusca } from "../../main/resources/static/js/emprestimo/componentes/seletor-origem-emprestimo.js";
import { filtrarOpcoesPesquisaveis } from "../../main/resources/static/js/emprestimo/componentes/seletor-pesquisavel.js";

const hoje = new Date(2026, 9, 9);
const emprestimos = [
  {
    id: 1,
    status: "EMPRESTADO",
    diasRestantes: 2,
    dataEmprestimo: "2026-10-01",
    dataDevolucaoPrevista: "2026-10-11",
    obra: { titulo: "Memórias Póstumas" },
    usuario: { id: 10 },
  },
  {
    id: 2,
    status: "ATRASADO",
    diasRestantes: -2,
    dataEmprestimo: "2026-09-20",
    dataDevolucaoPrevista: "2026-10-07",
    obra: { titulo: "Dom Casmurro" },
    usuario: { id: 20 },
  },
  {
    id: 3,
    status: "DEVOLVIDO",
    dataEmprestimo: "2026-09-15",
    dataDevolucaoPrevista: "2026-10-01",
    dataDevolucaoReal: "2026-10-02",
    obra: { titulo: "Quincas Borba" },
    usuario: { id: 10 },
  },
  {
    id: 4,
    status: "DEVOLVIDO",
    dataEmprestimo: "2026-08-10",
    dataDevolucaoPrevista: "2026-09-01",
    dataDevolucaoReal: "2026-09-01",
    obra: { titulo: "Helena" },
    usuario: { id: 10 },
  },
];

test("resume empréstimos e conta devoluções apenas no mês atual", () => {
  assert.deepEqual(resumirEmprestimos(emprestimos, hoje), {
    emprestados: 1,
    aVencer: 1,
    atrasados: 1,
    devolvidosNoMes: 1,
  });
});

test("identifica empréstimos com vencimento nos próximos sete dias", () => {
  assert.equal(correspondeStatus(emprestimos[0], "A_VENCER", hoje), true);
  assert.equal(correspondeStatus(emprestimos[1], "A_VENCER", hoje), false);
  assert.equal(
    correspondeStatus(
      { status: "EMPRESTADO", dataDevolucaoPrevista: "2026-10-17" },
      "A_VENCER",
      hoje,
    ),
    false,
  );
});

test("combina busca, status, usuário e período sem alterar a lista original", () => {
  const resultado = filtrarEmprestimos(
    emprestimos,
    {
      termo: "memorias",
      status: "EMPRESTADO",
      statusAba: "TODOS",
      usuario: "10",
      dataInicial: "2026-10-01",
      dataFinal: "2026-10-20",
    },
    hoje,
  );

  assert.deepEqual(resultado.map(({ id }) => id), [1]);
  assert.equal(emprestimos.length, 4);
});

test("não elimina registros sem datas quando nenhum período foi solicitado", () => {
  assert.equal(estaDentroDoPeriodo(null, null, "", ""), true);
  assert.equal(estaDentroDoPeriodo(null, null, "2026-10-01", ""), false);
});

test("traduz os estados da API para apresentação", () => {
  assert.equal(classeStatus("ATRASADO"), "overdue");
  assert.equal(classeStatus("DEVOLVIDO"), "returned");
  assert.equal(classeStatus("EMPRESTADO"), "borrowed");
  assert.equal(rotuloStatus("ATRASADO"), "Atrasado");
  assert.equal(rotuloStatus("DEVOLVIDO"), "Devolvido");
  assert.equal(rotuloStatus("EMPRESTADO"), "Emprestado");
});

test("normaliza a busca de reservas sem diferenciar acentos ou caixa", () => {
  assert.equal(normalizarBusca("  Memórias PÓSTUMAS  "), "memorias postumas");
});

test("busca opções manuais por título, autor, ISBN, nome ou e-mail", () => {
  const opcoes = [
    {
      texto: "Memórias Póstumas",
      detalhe: "Machado de Assis · ISBN 978000000001",
    },
    {
      texto: "Maria da Silva",
      detalhe: "maria@biblioteca.com.br",
    },
  ];

  assert.deepEqual(
    filtrarOpcoesPesquisaveis(opcoes, "memorias").map(({ texto }) => texto),
    ["Memórias Póstumas"],
  );
  assert.deepEqual(
    filtrarOpcoesPesquisaveis(opcoes, "maria@biblioteca").map(
      ({ texto }) => texto,
    ),
    ["Maria da Silva"],
  );
});
