import assert from "node:assert/strict";
import test from "node:test";

import { criarListaUsuarios } from "../../../../main/resources/static/js/usuario/gestao/componentes/lista-usuarios.js";

// Apenas as operações de árvore usadas pela lista; layout é conferido no navegador.
class Elemento {
  children = [];
  parentNode = null;

  insertBefore(elemento, referencia) {
    elemento.remove();
    const indice = referencia ? this.children.indexOf(referencia) : this.children.length;
    assert.ok(indice >= 0);
    this.children.splice(indice, 0, elemento);
    elemento.parentNode = this;
  }

  replaceWith(elemento) {
    if (!this.parentNode) return;
    const pai = this.parentNode;
    const indice = pai.children.indexOf(this);
    elemento.remove();
    pai.children[indice] = elemento;
    elemento.parentNode = pai;
    this.parentNode = null;
  }

  remove() {
    if (!this.parentNode) return;
    const pai = this.parentNode;
    pai.children.splice(pai.children.indexOf(this), 1);
    this.parentNode = null;
  }

  replaceChildren() {
    [...this.children].forEach((elemento) => elemento.remove());
  }
}

function preparar() {
  const lista = new Elemento();
  let criadas = 0;
  const controle = criarListaUsuarios({
    lista,
    criarLinha(usuario) {
      criadas++;
      return Object.assign(new Elemento(), { usuario });
    },
  });
  return { lista, controle, criadas: () => criadas };
}

test("reconsultar a mesma página preserva as linhas, seu estado e seus controles", () => {
  const estado = preparar();
  const usuarios = [{ id: 1, perfil: "LEITOR" }, { id: 2, perfil: "GESTOR" }];
  estado.controle.atualizar(usuarios);
  const linhas = [...estado.lista.children];
  linhas[1].historicoAberto = true;

  estado.controle.atualizar(usuarios.map((usuario) => ({ ...usuario })));

  assert.equal(estado.criadas(), 2);
  assert.equal(estado.lista.children[0], linhas[0]);
  assert.equal(estado.lista.children[1], linhas[1]);
  assert.equal(estado.lista.children[1].historicoAberto, true);
});

test("uma troca de cargo atualiza somente o usuário alterado", () => {
  const estado = preparar();
  estado.controle.atualizar([{ id: 1, perfil: "LEITOR" }, { id: 2, perfil: "GESTOR" }]);
  const [anterior, preservada] = estado.lista.children;

  estado.controle.atualizar([{ id: 1, perfil: "BIBLIOTECARIO" }, { id: 2, perfil: "GESTOR" }]);

  assert.equal(estado.criadas(), 3);
  assert.notEqual(estado.lista.children[0], anterior);
  assert.equal(estado.lista.children[0].usuario.perfil, "BIBLIOTECARIO");
  assert.equal(estado.lista.children[1], preservada);
  assert.equal(estado.lista.children.length, 2);
  assert.equal(anterior.parentNode, null);
});

test("filtros e paginação removem, ordenam e incluem usuários conforme a resposta do servidor", () => {
  const estado = preparar();
  estado.controle.atualizar([{ id: 1 }, { id: 2 }, { id: 3 }]);
  const [removida, segunda, terceira] = estado.lista.children;

  estado.controle.atualizar([{ id: 3 }, { id: 2 }, { id: 4 }]);

  assert.deepEqual(estado.lista.children.map((linha) => linha.usuario.id), [3, 2, 4]);
  assert.equal(estado.lista.children[0], terceira);
  assert.equal(estado.lista.children[1], segunda);
  assert.equal(removida.parentNode, null);
  assert.equal(estado.criadas(), 4);
});

test("um erro ou resultado vazio libera as linhas antigas para uma nova consulta", () => {
  const estado = preparar();
  estado.controle.atualizar([{ id: 1 }]);
  const antiga = estado.lista.children[0];
  estado.controle.limpar();
  assert.equal(estado.lista.children.length, 0);
  assert.equal(antiga.parentNode, null);

  estado.controle.atualizar([{ id: 1 }]);
  assert.notEqual(estado.lista.children[0], antiga);
  estado.controle.atualizar([]);
  assert.equal(estado.lista.children.length, 0);
});
