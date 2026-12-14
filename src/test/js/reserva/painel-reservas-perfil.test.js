import assert from "node:assert/strict";
import test from "node:test";
import { criarPainelReservasPerfil } from "../../../main/resources/static/js/reserva/componentes/painel-reservas-perfil.js";

class Elemento {
  constructor(tag) { this.tag=tag; this.children=[]; this.eventos={}; this.attrs={}; this.dataset={}; this.texto=""; }
  set textContent(texto) { this.texto=String(texto); this.children=[]; }
  get textContent() { return this.texto+this.children.map(c=>c.textContent??c).join(""); }
  append(...filhos) { this.children.push(...filhos); }
  replaceChildren(...filhos) { this.texto=""; this.children=filhos; }
  focus() { this.focused = true; }
  setAttribute(nome,valor) { this.attrs[nome]=valor; }
  addEventListener(nome,acao) { this.eventos[nome]=acao; }
  querySelector(seletor) { return this.todos().find(e=>seletor.startsWith(".") ? e.className?.split(" ").includes(seletor.slice(1)) : e.tag===seletor); }
  todos() { return this.children.flatMap(c=>c instanceof Elemento ? [c,...c.todos()] : []); }
}
const reserva = (status="PENDENTE") => ({id:1,status,podeCancelar:status==="PENDENTE",obra:{titulo:"<script>título</script>",autor:"Autora"}});
function executar(historico,acao) {
  const antigo=globalThis.document;
  globalThis.document={ createElement:tag=>new Elemento(tag), createTextNode:textContent=>({textContent}) };
  try {
    const container=new Elemento("div"), navegacoes=[];
    const painel=criarPainelReservasPerfil({container,historico,aoCancelar(){},aoTentarNovamente(){},aoNavegar:p=>navegacoes.push(p)});
    acao({container,painel,navegacoes});
  } finally { if(antigo===undefined)delete globalThis.document;else globalThis.document=antigo; }
}

test("reservas ativas mantêm cancelamento e navegação usa o total do servidor",()=>executar(false,t=>{
  t.painel.renderizar({itens:[reserva()],pagina:0,tamanho:20,totalItens:21,totalPaginas:2},{focar:true});
  assert.ok(t.container.textContent.includes("<script>título</script>"));
  const nav=t.container.querySelector("nav"),botoes=nav.todos().filter(e=>e.tag==="button");
  assert.equal(nav.focused,true);
  assert.equal(botoes[0].disabled,true);assert.equal(botoes[1].disabled,false);
  botoes[1].eventos.click();assert.deepEqual(t.navegacoes,[1]);
  assert.ok(nav.textContent.includes("Página 1 de 2 · 21 reservas"));
  assert.ok(t.container.todos().some(e=>e.tag==="button"&&e.textContent==="Cancelar reserva"));
}));

test("histórico exibe estados encerrados sem cancelamento e vazio não inventa dados",()=>executar(true,t=>{
  t.painel.renderizar({itens:[reserva("CANCELADA")],pagina:1,tamanho:20,totalItens:21,totalPaginas:2});
  assert.ok(t.container.textContent.includes("Reserva cancelada."));
  assert.equal(t.container.todos().some(e=>e.tag==="button"&&e.textContent==="Cancelar reserva"),false);
  assert.equal(t.container.querySelector("nav").todos().filter(e=>e.tag==="button")[1].disabled,true);
  t.painel.renderizar({itens:[],pagina:0,tamanho:20,totalItens:0,totalPaginas:1});
  assert.ok(t.container.textContent.includes("Nenhuma reserva encerrada"));
  assert.equal(t.container.querySelector("nav"),undefined);
}));
