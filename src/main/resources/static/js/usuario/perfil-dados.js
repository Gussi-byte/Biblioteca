/*
 * Orquestra os dados pessoais e a circulação exibida no perfil autenticado.
 * Transporte, regras e interação de cada região permanecem em módulos próprios.
 */
import { criarEditorDadosPerfil } from "./componentes/editor-dados-perfil.js";
import { criarPainelEmprestimosPerfil } from "./componentes/painel-emprestimos-perfil.js";

document.addEventListener("DOMContentLoaded", () => {
  const editorDados = criarEditorDadosPerfil();
  const painelEmprestimos = criarPainelEmprestimosPerfil();

  void Promise.all([editorDados.carregar(), painelEmprestimos.carregar()]);
});
