import { DIAS, montarPrevia } from '../regras/previa.js';
import { notificar } from '../../../compartilhado/componentes/toast.js';
import { iniciarPreviaResponsiva } from './previa-responsiva.js';
import { iniciarImagem } from './imagem.js';
import { iniciarEnvioPedido } from './envio-pedido.js';
import { iniciarSecoesExpansiveis } from './secoes-expansiveis.js';

/** Coordena formulário/prévia e delega o envio; transporte e situação ficam em componentes próprios. */
export function iniciarCadastroBiblioteca(raiz) {
  if (!raiz || raiz.dataset.createReady) return;
  raiz.dataset.createReady = 'true';
  const obter = s => raiz.querySelector(s);
  const formulario = obter('[data-create-form]');
  const dias = [...formulario.querySelectorAll('[data-create-day]')];
  const dialogo = obter('[data-create-dialog]');
  const confirmacaoEnvio = obter('[data-create-submit-dialog]');
  let abertura;
  let envio;
  let revisaoValidacao = 0;
  const secoes = iniciarSecoesExpansiveis(raiz);
  iniciarPreviaResponsiva(raiz, secoes);
  const escrever = (seletor, valor) => { obter(seletor).textContent = valor; };
  function horarios() {
    return dias.filter(d => d.querySelector('[data-day-enabled]').checked).map(d => ({
      dia: Number(d.dataset.createDay), inicio: d.querySelector('[data-day-start]').value,
      fim: d.querySelector('[data-day-end]').value,
    }));
  }
  function ajustarDias() {
    dias.forEach(dia => {
      const habilitado = dia.querySelector('[data-day-enabled]').checked;
      const inicio = dia.querySelector('[data-day-start]');
      const fim = dia.querySelector('[data-day-end]');
      inicio.disabled = fim.disabled = !habilitado;
      inicio.required = fim.required = habilitado;
      fim.setCustomValidity(habilitado && fim.value && inicio.value && fim.value <= inicio.value
        ? 'O fechamento deve ser depois da abertura, no mesmo dia.' : '');
    });
  }
  function atualizar() {
    ajustarDias();
    const dados = new FormData(formulario);
    const valores = montarPrevia({ ...Object.fromEntries(dados), horarios: horarios() });
    escrever('[data-preview-name]', valores.nome);
    escrever('[data-preview-description]', valores.descricao);
    escrever('[data-preview-location]', valores.localizacao);
    escrever('[data-preview-visibility]', valores.privada ? 'Privada' : 'Pública');
    obter('[data-preview-visibility-icon]').className = valores.privada ? 'fa-solid fa-lock' : 'fa-solid fa-earth-americas';
    escrever('[data-preview-hours]', valores.horarios);
    escrever('[data-review-name]', valores.nome);
    escrever('[data-review-description]', valores.descricao);
    escrever('[data-review-location]', valores.localizacao);
    escrever('[data-review-country]', valores.pais);
    escrever('[data-review-address]', valores.endereco);
    escrever('[data-review-visibility]', valores.privada ? 'Privada' : 'Pública');
    const linhas = horarios().map(h => DIAS[h.dia] + ' · ' + h.inicio + '–' + h.fim);
    const lista = obter('[data-review-hours]');
    lista.replaceChildren(...(linhas.length ? linhas : ['Horário não informado']).map(texto => {
      const item = document.createElement('li'); item.textContent = texto; return item;
    }));
  }
  const imagem = iniciarImagem(formulario, (url, preparando) => {
    const foto = obter('[data-preview-image]');
    if (url) foto.src = url; else foto.removeAttribute('src');
    foto.hidden = !url;
    obter('[data-preview-placeholder]').hidden = Boolean(url);
    envio?.definirImagemPreparando(preparando);
  });
  envio = iniciarEnvioPedido(raiz, { horarios, obterImagem: imagem.obter });
  function abrir(botao) {
    atualizar(); abertura = botao;
    const destino = botao.matches('[data-create-review]') ? confirmacaoEnvio : dialogo;
    destino.showModal();
  }
  obter('[data-create-details]').addEventListener('click', evento => abrir(evento.currentTarget));
  obter('[data-create-review]').addEventListener('click', async evento => {
    if (!envio.podeRevisar()) return;
    const botao = evento.currentTarget;
    const revisao = ++revisaoValidacao;
    ajustarDias();
    const invalido = [...formulario.querySelectorAll('input')].find(c => !c.checkValidity());
    if (invalido) {
      notificar('warning', invalido.validity.valueMissing
        ? 'Preencha todos os campos obrigatórios antes de continuar.'
        : 'Revise o campo indicado antes de continuar.', { title: 'Confira o formulário' });
    }
    const secao = invalido?.closest('[data-create-disclosure]');
    if (secao && !(await secoes.abrir(secao))) return;
    if (revisao === revisaoValidacao && formulario.reportValidity()) abrir(botao);
  });
  formulario.addEventListener('submit', evento => evento.preventDefault());
  formulario.addEventListener('input', atualizar);
  formulario.addEventListener('change', atualizar);
  // O clique nativo restaura os campos após o evento de reset; leia-os na próxima tarefa.
  formulario.addEventListener('reset', () => { revisaoValidacao++; imagem.limpar(); setTimeout(atualizar, 0); });
  for (const modal of [dialogo, confirmacaoEnvio]) {
    modal.addEventListener('close', () => abertura?.focus());
    modal.addEventListener('click', evento => {
      if (evento.target !== modal || modal.getAttribute('aria-busy') === 'true') return;
      const r = modal.getBoundingClientRect();
      if (evento.clientX < r.left || evento.clientX > r.right || evento.clientY < r.top || evento.clientY > r.bottom) modal.close();
    });
  }
  atualizar();
}
