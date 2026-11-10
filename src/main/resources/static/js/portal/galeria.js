import { iniciarGaleria } from "./componentes/galeria-bibliotecas.js";
import { iniciarPerfilPortal } from "./componentes/perfil-portal.js";
import { iniciarMenuPortal } from "./componentes/menu-portal.js";

iniciarPerfilPortal(document);
iniciarMenuPortal(document);
iniciarGaleria(document.querySelector("[data-gallery]"));
