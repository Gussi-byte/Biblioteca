/** Detalhes da página já autorizada; não busca contas nem troca contexto institucional. */
import { formatarDataHora } from '../../../compartilhado/utilitarios/datas.js';
export function iniciarDetalhesBiblioteca(dialogo) {
  let origem;
  dialogo.addEventListener('close', () => { origem?.focus(); origem = null; });
  return {
    abrir(item, acionador) {
      const valores = {
        nome: item.nome, descricao: item.descricao || 'Descrição não informada.',
        visibilidade: item.visibilidade === 'PUBLICA' ? 'Pública' : 'Privada',
        ativa: item.ativa ? 'Ativa' : 'Inativa',
        cidade: [item.cidade, item.pais].filter(Boolean).join(' · ') || 'Não informados',
        localizacao: item.localizacao || 'Não informado',
        criadoEm: formatarDataHora(item.criadoEm, "Não informada"), atualizadoEm: formatarDataHora(item.atualizadoEm, "Não informada"),
      };
      for (const [campo, valor] of Object.entries(valores)) dialogo.querySelector('[data-library-detail="' + campo + '"]').textContent = valor;
      origem = acionador;
      if (!dialogo.open) dialogo.showModal();
    },
    fechar() { if (dialogo.open) dialogo.close(); },
  };
}
