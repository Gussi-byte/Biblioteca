/** O modal copia somente o texto do registro já exibido, sem novas consultas. */
export function iniciarDetalhesLogs(dialogo, clipboard = dialogo.ownerDocument.defaultView.navigator.clipboard) {
  const campo = dialogo.querySelector('[data-ops-detail]');
  const botao = dialogo.querySelector('[data-ops-copy]');
  const aviso = dialogo.querySelector('[data-ops-copy-status]');
  let abertura = 0;

  botao.addEventListener('click', async () => {
    const versao = abertura;
    const texto = campo.textContent;
    botao.disabled = true;
    aviso.textContent = '';
    let copiado = false;
    try {
      if (clipboard?.writeText) {
        await clipboard.writeText(texto);
        copiado = true;
      }
    } catch {
      // A permissão pode ser negada; oferece seleção manual dentro do modal.
    }
    if (versao !== abertura || !dialogo.open) return;
    botao.disabled = false;
    if (copiado) {
      aviso.textContent = 'Log copiado para a área de transferência.';
    } else {
      const documento = dialogo.ownerDocument;
      campo.focus({ preventScroll: true });
      const intervalo = documento.createRange();
      intervalo.selectNodeContents(campo);
      const selecao = documento.getSelection();
      selecao?.removeAllRanges();
      selecao?.addRange(intervalo);
      aviso.textContent = 'Cópia automática indisponível. O texto está selecionado; use Ctrl+C ou a opção Copiar do dispositivo.';
    }
  });
  dialogo.addEventListener('close', () => { abertura++; aviso.textContent = ''; botao.disabled = false; });
  return {
    abrir(item) {
      abertura++;
      campo.textContent = JSON.stringify(item, null, 2);
      aviso.textContent = '';
      botao.disabled = false;
      dialogo.showModal();
    },
  };
}
