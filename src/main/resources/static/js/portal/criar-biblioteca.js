import { iniciarPerfilPortal } from './componentes/perfil-portal.js';
import { iniciarMenuPortal } from './componentes/menu-portal.js';
import { iniciarCadastroBiblioteca } from './biblioteca/componentes/formulario.js';

iniciarPerfilPortal(document);
iniciarMenuPortal(document);
iniciarCadastroBiblioteca(document.querySelector('[data-library-create]'));
