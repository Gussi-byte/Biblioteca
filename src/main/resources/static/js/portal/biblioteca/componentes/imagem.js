import { validarArquivo } from '../regras/previa.js';

/** Prepara uma única imagem limitada para prévia e envio; não guarda o original. */
export function iniciarImagem(formulario, atualizar) {
  const campo = formulario.querySelector('[data-create-image]');
  const status = formulario.querySelector('[data-create-image-status]');
  const nome = formulario.querySelector('[data-create-image-name]');
  const remover = formulario.querySelector('[data-create-image-remove]');
  let revisao = 0;
  let url = null;
  let conteudo = null;
  let preparando = false;
  let pendente = null;
  const liberar = () => { if (url) URL.revokeObjectURL(url); url = null; };
  function limpar() {
    revisao++;
    pendente = null;
    conteudo = null;
    liberar();
    campo.value = '';
    campo.setCustomValidity('');
    nome.textContent = 'Nenhuma imagem selecionada';
    nome.title = nome.textContent;
    status.textContent = '';
    status.dataset.state = '';
    remover.disabled = true;
    atualizar(null, false);
  }
  campo.addEventListener('change', () => {
    const arquivo = campo.files?.[0];
    if (!arquivo) { limpar(); return; }
    nome.textContent = arquivo.name;
    nome.title = arquivo.name;
    const atual = ++revisao;
    conteudo = null;
    status.textContent = 'Preparando a imagem…';
    status.dataset.state = '';
    campo.setCustomValidity('Aguarde a preparação da imagem.');
    remover.disabled = false;
    atualizar(url, true);
    pendente = { arquivo, atual };
    void processar();
  });
  // Um preparo em andamento e apenas a escolha mais recente aguardando: sem fila crescente.
  async function processar() {
    if (preparando) return;
    preparando = true;
    try {
      while (pendente) {
        const pedido = pendente;
        pendente = null;
        await preparar(pedido.arquivo, pedido.atual);
      }
    } finally { preparando = false; }
  }
  async function preparar(arquivo, atual) {
    let bitmap;
    try {
      let erro = validarArquivo(arquivo);
      if (erro) throw new Error(erro);
      erro = validarArquivo(arquivo, new Uint8Array(await arquivo.slice(0, 12).arrayBuffer()));
      if (erro) throw new Error(erro);
      if (atual !== revisao) return;
      bitmap = await createImageBitmap(arquivo);
      if (atual !== revisao) return;
      if (bitmap.width > 4096 || bitmap.height > 4096) throw new Error('A imagem deve ter no máximo 4096 × 4096 pixels.');
      const canvas = document.createElement('canvas');
      const escala = Math.min(1, 1200 / bitmap.width, 800 / bitmap.height);
      canvas.width = Math.max(1, Math.round(bitmap.width * escala));
      canvas.height = Math.max(1, Math.round(bitmap.height * escala));
      const contexto = canvas.getContext('2d');
      contexto.fillStyle = '#fff';
      contexto.fillRect(0, 0, canvas.width, canvas.height);
      contexto.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
      let blob;
      for (const qualidade of [.85, .72, .6]) {
        blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', qualidade));
        if (blob && blob.size <= 524288) break;
      }
      if (blob?.size > 524288) throw new Error('Escolha uma imagem mais simples ou menor para a apresentação.');
      if (!blob) throw new Error('Não foi possível preparar esta imagem. Escolha outra.');
      if (atual !== revisao) return;
      liberar();
      conteudo = blob;
      url = URL.createObjectURL(blob);
      campo.setCustomValidity('');
      status.textContent = 'Imagem preparada para envio.';
      status.dataset.state = 'success';
      atualizar(url, false);
    } catch (falha) {
      if (atual !== revisao) return;
      const mensagem = falha instanceof Error && !['InvalidStateError', 'NotSupportedError', 'TypeError'].includes(falha.name)
        ? falha.message : 'Não foi possível abrir esta imagem. Escolha outra.';
      campo.setCustomValidity(mensagem);
      status.textContent = mensagem;
      status.dataset.state = 'error';
      atualizar(url, false);
    } finally { bitmap?.close(); }
  }
  remover.addEventListener('click', limpar);
  // BFCache preserva o documento: a URL deve continuar válida quando a pessoa voltar.
  window.addEventListener('pagehide', evento => {
    if (!evento.persisted) { revisao++; pendente = null; liberar(); }
  });
  return { limpar, obter: () => conteudo };
}
