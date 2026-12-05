const TYPE_LABELS = {
  HATCH: "Hatch",
  SEDA: "Sedã",
  SUV: "SUV",
  PICAPE: "Picape",
  COUPE: "Cupê",
  MOTO: "Moto",
};

const catalogImages = [
  "chevrolet_onix_preto_2023.png", "chevrolet_onix_vermelho_2022.png",
  "chevrolet_tracker_branco_2023.png", "chevrolet_tracker_cinza_2022.png",
  "civic_preto_2021.png", "corolla_branco_2023.png", "corolla_prata_2022.png",
  "honda_hrv_branco_2022.png", "honda_hrv_prata_2023.png",
  "hyundai_creta_cinza_2022.png", "hyundai_creta_preto_2023.png",
  "hyundai_hb20_branco_2023.png", "hyundai_hb20_prata_2021.png",
  "volkswagen_gol_prata_2022.png", "volkswagen_tcross_cinza_2022.png",
  "volkswagen_tcross_preto_2023.png", "yaris_azul_2022.png",
  "polo_highline_cinza_2023.png", "onix_premier_branco_2022.png",
  "argo_drive_vermelho_2021.png", "corolla_altis_prata_2023.png",
  "versa_exclusive_preto_2022.png", "hb20s_platinum_azul_2024.png",
  "compass_longitude_branco_2022.png", "tcross_comfortline_cinza_2023.png",
  "creta_ultimate_preto_2021.png", "toro_volcano_vermelho_2022.png",
  "hilux_srx_prata_2023.png", "mustang_gt_azul_2021.png",
  "bmw_420i_m_sport_branco_2022.png", "honda_cb500f_vermelha_2023.png",
  "yamaha_mt07_preta_2022.png",

];

const currency = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const wholeNumber = new Intl.NumberFormat("pt-BR");
const normalize = (value) => String(value || "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]/g, "");
const escapeHtml = (value) => String(value ?? "").replace(/[&<>"']/g, (char) => ({
  "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
}[char]));

let vehicles = [];
const grid = document.querySelector("#publicVehicleGrid");
const dialog = document.querySelector("#publicVehicleDialog");

function vehicleType(vehicle) {
  return TYPE_LABELS[vehicle.tipo] || vehicle.tipo || "Tipo não informado";
}

function photoFor(vehicle) {
  const model = normalize(vehicle.modelo);
  const tokens = String(vehicle.modelo || "").split(/\s+/).map(normalize).filter((token) => token.length >= 3);
  const brand = normalize(vehicle.marca);
  const color = normalize(vehicle.cor);
  const year = String(vehicle.anoFabricacao || "");
  const candidates = catalogImages.map((filename) => ({ filename, key: normalize(filename.replace(/\.png$/i, "")) }));
  const modelMatches = (key) => (model && key.includes(model)) || tokens.some((token) => key.includes(token));
  const match = candidates.find(({ key }) => modelMatches(key) && color && key.includes(color) && year && key.includes(year))
    || candidates.find(({ key }) => modelMatches(key) && color && key.includes(color))
    || candidates.find(({ key }) => modelMatches(key) && year && key.includes(year))
    || candidates.find(({ key }) => modelMatches(key))
    || candidates.find(({ key }) => brand && key.includes(brand));
  return match ? `/assets/vehicles/${match.filename}` : "";
}

function renderVehicles() {
  const query = normalize(document.querySelector("#searchVehicles").value.trim());
  const type = document.querySelector("#typeFilter").value;
  const filtered = vehicles.filter((vehicle) => {
    const searchable = normalize(`${vehicle.marca} ${vehicle.modelo} ${vehicle.cor} ${vehicleType(vehicle)}`);
    return (!query || searchable.includes(query)) && (!type || vehicle.tipo === type);
  });

  document.querySelector("#resultCount").textContent = wholeNumber.format(filtered.length);
  if (!filtered.length) {
    grid.innerHTML = `<div class="catalog-state"><strong>Nenhum veículo corresponde à busca.</strong><span>Experimente outro termo ou tipo de veículo.</span></div>`;
    return;
  }

  grid.innerHTML = filtered.map((vehicle) => {
    const photo = photoFor(vehicle);
    const alt = `Imagem ilustrativa de ${vehicle.marca || "veículo"} ${vehicle.modelo || ""}`;
    return `<article class="vehicle-card">
      <div class="vehicle-image-wrap">
        ${photo ? `<img src="${escapeHtml(photo)}" alt="${escapeHtml(alt)}" loading="lazy">` : `<div class="image-placeholder" aria-hidden="true">A<span>.</span></div>`}
        <span class="image-note"><i></i> ${photo ? "IMAGEM ILUSTRATIVA" : "FOTO INDISPONÍVEL"}</span>
        <span class="available-pill"><i></i> Disponível</span>
      </div>
      <div class="vehicle-card-content">
        <div class="vehicle-kicker">${escapeHtml(vehicle.marca)} <span>·</span> ${escapeHtml(vehicle.anoFabricacao ?? "Ano não informado")} <span>·</span> ${escapeHtml(vehicleType(vehicle))}</div>
        <h3>${escapeHtml(vehicle.modelo || "Modelo não informado")}</h3>
        <div class="vehicle-facts"><span>${wholeNumber.format(Number(vehicle.quilometragem || 0))} km</span><span>${escapeHtml(vehicle.cor || "Cor não informada")}</span></div>
        <div class="vehicle-card-footer"><strong>${currency.format(Number(vehicle.preco || 0))}</strong><button type="button" data-vehicle-id="${escapeHtml(vehicle.id)}">Ver detalhes <span aria-hidden="true">↗</span></button></div>
      </div>
    </article>`;
  }).join("");
}

function openDetails(vehicleId) {
  const vehicle = vehicles.find((item) => String(item.id) === String(vehicleId));
  if (!vehicle) return;
  const photo = photoFor(vehicle);
  const image = document.querySelector("#publicDetailPhoto");
  image.src = photo;
  image.alt = `Imagem ilustrativa de ${vehicle.marca || "veículo"} ${vehicle.modelo || ""}`;
  image.hidden = !photo;
  document.querySelector("#publicDetailBrand").textContent = `${vehicle.marca || "Marca não informada"} · ${vehicle.anoFabricacao ?? "Ano não informado"}`;
  document.querySelector("#publicDetailTitle").textContent = vehicle.modelo || "Modelo não informado";
  document.querySelector("#publicDetailPrice").textContent = currency.format(Number(vehicle.preco || 0));
  document.querySelector("#publicDetailYear").textContent = String(vehicle.anoFabricacao ?? "Não informado");
  document.querySelector("#publicDetailMileage").textContent = `${wholeNumber.format(Number(vehicle.quilometragem || 0))} km`;
  document.querySelector("#publicDetailColor").textContent = vehicle.cor || "Não informada";
  document.querySelector("#publicDetailType").textContent = vehicleType(vehicle);
  dialog.showModal();
}

async function loadPublicVehicles() {
  try {
    const response = await fetch("/api/vitrine/veiculos", {
      credentials: "same-origin",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) throw new Error(`Não foi possível carregar o catálogo (erro ${response.status}).`);
    vehicles = await response.json();
    document.querySelector("#availableCount").textContent = wholeNumber.format(vehicles.length);
    renderVehicles();
  } catch (error) {
    document.querySelector("#availableCount").textContent = "—";
    grid.innerHTML = `<div class="catalog-state"><strong>O catálogo está temporariamente indisponível.</strong><span>${escapeHtml(error.message)} Atualize a página em instantes.</span></div>`;
    document.querySelector("#resultCount").textContent = "—";
  }
}

document.querySelector("#searchVehicles").addEventListener("input", renderVehicles);
document.querySelector("#typeFilter").addEventListener("change", renderVehicles);
grid.addEventListener("click", (event) => {
  const button = event.target.closest("button[data-vehicle-id]");
  if (button) openDetails(button.dataset.vehicleId);
});
document.querySelector("#closePublicDialog").addEventListener("click", () => dialog.close());
document.querySelector("#closePublicDialogBottom").addEventListener("click", () => dialog.close());
dialog.addEventListener("click", (event) => {
  if (event.target === dialog) dialog.close();
});

loadPublicVehicles();
