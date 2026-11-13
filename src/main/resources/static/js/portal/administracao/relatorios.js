import { iniciarMenuPortal } from '../componentes/menu-portal.js';
import { iniciarPerfilPortal } from '../componentes/perfil-portal.js';
import { iniciarAbasAdministracao } from '../componentes/abas-administracao.js';
import { iniciarVoltarAoTopo } from '../componentes/voltar-ao-topo.js';
import { iniciarLogs } from './logs/painel.js';

iniciarMenuPortal(document);
iniciarPerfilPortal(document);
iniciarVoltarAoTopo(document);
iniciarAbasAdministracao(document.querySelector('[data-admin-hub]'));
document.querySelectorAll('[data-ops-logs]').forEach(iniciarLogs);
