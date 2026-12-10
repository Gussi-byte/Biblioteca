import { iniciarMenuPortal } from '../componentes/menu-portal.js';
import { iniciarPerfilPortal } from '../componentes/perfil-portal.js';
import { iniciarAbasAdministracao } from '../componentes/abas-administracao.js';
import { iniciarVoltarAoTopo } from '../componentes/voltar-ao-topo.js';
import { iniciarLogs } from './logs/painel.js';
import { iniciarBibliotecas } from './bibliotecas/painel.js';
import { iniciarEngajamento } from './engajamento/painel.js';

iniciarMenuPortal(document);
iniciarPerfilPortal(document);
iniciarVoltarAoTopo(document);
iniciarAbasAdministracao(document.querySelector('[data-admin-hub]'));
document.querySelectorAll('[data-ops-logs]').forEach(iniciarLogs);

document.querySelectorAll('[data-engagement]').forEach(iniciarEngajamento);

document.querySelectorAll('[data-admin-libraries]').forEach(iniciarBibliotecas);
