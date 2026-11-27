import { iniciarPerfilPortal } from "./componentes/perfil-portal.js";
import { iniciarMenuPortal } from "./componentes/menu-portal.js";
import { iniciarOrientacoesSuporte } from "./suporte/componentes/orientacoes.js";
import { iniciarFormularioSuporte } from "./suporte/componentes/formulario.js";

iniciarPerfilPortal(document);
iniciarMenuPortal(document);
iniciarFormularioSuporte(document.querySelector("[data-support-form]"));

iniciarOrientacoesSuporte(document);
