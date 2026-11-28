// DOM e relógios mínimos: a API HTTP real é usada com respostas controladas pelo teste.
export function criarAmbientePainel(t) {
  const nomes = ["document", "window", "fetch", "requestAnimationFrame", "setTimeout", "clearTimeout"];
  const originais = Object.fromEntries(nomes.map(nome => [nome, Object.getOwnPropertyDescriptor(globalThis, nome)]));
  let documento;
  class Elemento extends EventTarget {
    constructor(tag = "div") {
      super(); this.tagName = tag.toUpperCase(); this.children = []; this.dataset = {};
      this.attrs = {}; this.hidden = false; this.disabled = false; this.textContent = "";
      this.classes = new Set(); this.ownerDocument = documento; this.style = {setProperty() {}};
      this.classList = {
        add: (...nomes) => nomes.forEach(nome => this.classes.add(nome)),
        remove: (...nomes) => nomes.forEach(nome => this.classes.delete(nome)),
        contains: nome => this.classes.has(nome),
        toggle: (nome, ligado) => {
          const ativo = ligado ?? !this.classes.has(nome);
          if (ativo) this.classes.add(nome); else this.classes.delete(nome);
          return ativo;
        },
      };
    }
    set className(valor) { this.classes = new Set(valor.split(/\s+/).filter(Boolean)); }
    get className() { return [...this.classes].join(" "); }
    setAttribute(nome, valor) { this.attrs[nome] = String(valor); }
    getAttribute(nome) { return this.attrs[nome] ?? null; }
    append(...itens) {
      for (const item of itens) {
        if (item.tagName === "#FRAGMENT") this.append(...item.children);
        else { this.children.push(item); item.parentNode = this; }
      }
    }
    appendChild(item) { this.append(item); return item; }
    replaceChildren(...itens) { this.children.forEach(item => item.parentNode = null); this.children = []; this.append(...itens); }
    remove() { if (this.parentNode) this.parentNode.children = this.parentNode.children.filter(item => item !== this); }
    contains(item) { return item === this || this.children.some(filho => filho.contains(item)); }
    querySelector(seletor) { return this.querySelectorAll(seletor)[0] ?? null; }
    querySelectorAll(seletor) {
      const encontrados = [];
      for (const filho of this.children) {
        if (seletor.startsWith(".") ? filho.classList.contains(seletor.slice(1)) : filho.tagName.toLowerCase() === seletor)
          encontrados.push(filho);
        encontrados.push(...filho.querySelectorAll(seletor));
      }
      return encontrados;
    }
    focus() { documento.activeElement = this; }
    click() { if (!this.disabled) this.dispatchEvent(new Event("click")); }
  }
  documento = new Elemento("#document");
  documento.hidden = false;
  documento.body = new Elemento("body");
  documento.getElementById = id => {
    const procurar = elemento => elemento.id === id ? elemento : elemento.children.map(procurar).find(Boolean);
    return procurar(documento.body) ?? null;
  };
  documento.createElement = tag => new Elemento(tag);
  documento.createDocumentFragment = () => new Elemento("#fragment");
  const centro = new Elemento();
  const elementos = Object.fromEntries(["trigger", "badge", "panel", "summary", "list", "read-all"]
    .map(nome => [nome, new Elemento(nome === "trigger" || nome === "read-all" ? "button" : "div")]));
  elementos.panel.hidden = true;
  centro.append(...Object.values(elementos));
  centro.querySelector = seletor => elementos[seletor.match(/data-notification-(.+)\]/)?.[1]] ?? null;
  const meta = seletor => ({ getAttribute: () => seletor.includes("_csrf_header") ? "X-CSRF-TOKEN" : "csrf-fixture" });
  documento.querySelector = seletor => seletor === "[data-notification-center]" ? centro
    : seletor.startsWith("meta[") ? meta(seletor) : null;
  const intervalos = new Map(), temporizadores = new Map(), chamadas = [], destinos = [];
  let sequencia = 0;
  const janela = new EventTarget();
  Object.assign(janela, {
    location: { origin: "http://localhost", assign: destino => destinos.push(destino) },
    setInterval: callback => { const id = ++sequencia; intervalos.set(id, callback); return id; },
    clearInterval: id => intervalos.delete(id),
    setTimeout: callback => { const id = ++sequencia; temporizadores.set(id, callback); return id; },
    clearTimeout: id => temporizadores.delete(id),
  });
  globalThis.document = documento; globalThis.window = janela;
  globalThis.setTimeout = janela.setTimeout; globalThis.clearTimeout = janela.clearTimeout;
  globalThis.requestAnimationFrame = callback => { callback(); return 1; };
  globalThis.fetch = (url, opcoes = {}) => new Promise((resolve, reject) => chamadas.push({url, opcoes, resolve, reject}));
  t.after(() => {
    for (const [nome, descritor] of Object.entries(originais)) {
      if (descritor) Object.defineProperty(globalThis, nome, descritor); else delete globalThis[nome];
    }
  });
  const esperar = () => new Promise(resolve => setImmediate(resolve));
  const responder = async (indice, corpo, status = 200) => {
    chamadas[indice].resolve(new Response(JSON.stringify(corpo), { status, headers: {"Content-Type": "application/json"} }));
    await esperar();
  };
  const disparar = (alvo, tipo, campos = {}) => {
    const evento = new Event(tipo);
    for (const [chave, valor] of Object.entries(campos)) Object.defineProperty(evento, chave, { value: valor });
    alvo.dispatchEvent(evento);
  };
  return {documento, janela, centro, ...elementos, intervalos, chamadas, destinos, responder, disparar, esperar,
    executarPolling: () => [...intervalos.values()].forEach(callback => callback())};
}
