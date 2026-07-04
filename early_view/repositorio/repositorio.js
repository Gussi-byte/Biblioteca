let acervo = JSON.parse(localStorage.getItem("acervoBiblioteca")) || [];

const form = document.getElementById("acervoForm");
const itemList = document.getElementById("itemList");
const submitBtn = document.getElementById("submitBtn");
const capaInput = document.getElementById("capa");

function salvarDados() {
  localStorage.setItem("acervoBiblioteca", JSON.stringify(acervo));
}

function lerImagemComoBase64(file) {
  return new Promise((resolve) => {
    if (!file) return resolve(null);

    const reader = new FileReader();
    reader.onload = () => resolve(reader.result);
    reader.readAsDataURL(file);
  });
}

function renderizarLista(lista = acervo) {
  itemList.innerHTML = "";

  if (lista.length === 0) {
    itemList.innerHTML = `
      <p style="text-align:center; color:#666;">
        Nenhuma obra cadastrada ainda.
      </p>
    `;
    return;
  }

  lista.forEach((item) => {
    const card = document.createElement("div");
    card.className = "item-card";

    card.innerHTML = `
      <img class="item-cover" src="${item.capa}" alt="Capa de ${item.titulo}">

      <div class="item-info">
        <span class="item-title">${item.titulo}</span>

        <span class="item-details">
          <strong>Autor:</strong> ${item.autor}<br>
          <strong>Tipo:</strong> ${item.tipo}<br>
          <strong>Edição:</strong> ${item.edicao || "N/A"}<br>
          <strong>Volume:</strong> ${item.volume || "N/A"}
        </span>
      </div>

      <div class="item-actions">
        <button class="btn-edit" onclick="prepararEdicao(${item.id})">
          Editar
        </button>
      </div>
    `;

    itemList.appendChild(card);
  });
}

form.addEventListener("submit", async function (e) {
  e.preventDefault();

  const idAtual = document.getElementById("itemId").value;
  const capaBase64 = await lerImagemComoBase64(capaInput.files[0]);
  const itemAntigo = acervo.find((item) => item.id === Number(idAtual));

  const novoItem = {
    id: idAtual ? Number(idAtual) : Date.now(),
    titulo: document.getElementById("titulo").value,
    autor: document.getElementById("autor").value,
    tipo: document.getElementById("tipo").value,
    edicao: document.getElementById("edicao").value,
    volume: document.getElementById("volume").value,
    capa: capaBase64 || itemAntigo?.capa || "../../img/vazio.gif",
  };

  if (idAtual) {
    const index = acervo.findIndex((item) => item.id === Number(idAtual));
    acervo[index] = novoItem;
    submitBtn.textContent = "Cadastrar Obra";
  } else {
    acervo.push(novoItem);
  }

  salvarDados();
  form.reset();
  document.getElementById("itemId").value = "";
  renderizarLista();
});

window.prepararEdicao = function (id) {
  const item = acervo.find((obra) => obra.id === id);

  if (!item) return;

  document.getElementById("itemId").value = item.id;
  document.getElementById("titulo").value = item.titulo;
  document.getElementById("autor").value = item.autor;
  document.getElementById("tipo").value = item.tipo;
  document.getElementById("edicao").value = item.edicao;
  document.getElementById("volume").value = item.volume;

  submitBtn.textContent = "Salvar Alterações";

  window.scrollTo({
    top: 0,
    behavior: "smooth",
  });
};

renderizarLista();
