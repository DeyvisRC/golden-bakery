// =========================================================
//  GOLDEN BAKERY - Comportamiento de la página
// =========================================================
const WHATSAPP = "51933124242";
const soles = n => "S/ " + Number(n).toFixed(2);
const DIAS = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];

// ---------- Menú en celular ----------
const menuBtn = document.querySelector(".menu-btn");
const menu = document.querySelector(".menu");
menuBtn.addEventListener("click", () => {
  const abierto = menu.classList.toggle("abierto");
  menuBtn.setAttribute("aria-expanded", abierto);
});
menu.querySelectorAll("a").forEach(a => a.addEventListener("click", () => menu.classList.remove("abierto")));

// ---------- Filtros de la galería ----------
document.querySelectorAll(".filtro").forEach(boton => {
  boton.addEventListener("click", () => {
    document.querySelector(".filtro.activo").classList.remove("activo");
    boton.classList.add("activo");
    const f = boton.dataset.filtro;
    document.querySelectorAll(".galeria figure").forEach(fig => {
      fig.classList.toggle("oculto", f !== "todos" && fig.dataset.cat !== f);
    });
  });
});

// ---------- Foto grande (lightbox) ----------
const lightbox = document.getElementById("lightbox");
document.querySelectorAll(".galeria figure").forEach(fig => {
  fig.addEventListener("click", () => {
    lightbox.querySelector("img").src = fig.querySelector("img").src;
    lightbox.querySelector("p").textContent = fig.querySelector("strong").textContent;
    lightbox.hidden = false;
  });
});
lightbox.addEventListener("click", e => { if (e.target !== lightbox.querySelector("img")) lightbox.hidden = true; });
document.addEventListener("keydown", e => { if (e.key === "Escape") { lightbox.hidden = true; modal.hidden = true; } });

// ---------- Formulario: precios ----------
const form = document.getElementById("form-pedido");
const producto = document.getElementById("producto");
const cantidad = document.getElementById("cantidad");
const fecha = document.getElementById("fecha");

function calcularTotal() {
  const precio = Number(producto.selectedOptions[0].dataset.precio);
  const cant = Math.max(1, Number(cantidad.value) || 1);
  const total = precio * cant;
  document.getElementById("r-total").textContent = soles(total);
  document.getElementById("r-adelanto").textContent = soles(total / 2);
  return total;
}
producto.addEventListener("change", calcularTotal);
cantidad.addEventListener("input", calcularTotal);

// La entrega debe ser desde mañana en adelante
const manana = new Date(); manana.setDate(manana.getDate() + 1);
fecha.min = manana.toISOString().slice(0, 10);

// Botones "Pedir este" en productos
document.querySelectorAll(".btn-pedir").forEach(b => b.addEventListener("click", () => {
  producto.value = b.dataset.producto;
  calcularTotal();
  document.getElementById("contacto").scrollIntoView();
  document.getElementById("nombre").focus({ preventScroll: true });
}));

// ---------- Formulario: validar y registrar ----------
const errorBox = document.getElementById("error");
const modal = document.getElementById("modal");

function validar() {
  form.querySelectorAll(".invalido").forEach(c => c.classList.remove("invalido"));
  const fallas = [];
  const marcar = (id, msg) => { document.getElementById(id).classList.add("invalido"); fallas.push(msg); };
  if (form.nombre.value.trim().length < 3) marcar("nombre", "escribe tu nombre");
  if (!/^9\d{8}$/.test(form.telefono.value.trim())) marcar("telefono", "el celular debe tener 9 dígitos y empezar con 9");
  if (!fecha.value || fecha.value < fecha.min) marcar("fecha", "elige una fecha de entrega desde mañana");
  const c = Number(cantidad.value);
  if (!Number.isInteger(c) || c < 1 || c > 20) marcar("cantidad", "la cantidad debe ser de 1 a 20");
  errorBox.textContent = fallas.length ? "Revisa: " + fallas.join(", ") + "." : "";
  return fallas.length === 0;
}

function fechaBonita(iso) {            // "2026-12-05" -> "viernes 05/12/2026"
  const [a, m, d] = iso.split("-");
  return DIAS[new Date(a, m - 1, d).getDay()] + " " + d + "/" + m + "/" + a;
}

form.addEventListener("submit", async e => {
  e.preventDefault();
  if (!validar()) return;

  const datos = {
    nombre: form.nombre.value.trim(),
    telefono: form.telefono.value.trim(),
    producto: Number(producto.value),
    cantidad: Number(cantidad.value),
    celebracion: form.celebracion.value,
    tema: form.tema.value.trim(),
    mensaje: form.mensaje.value.trim(),
    fecha: fecha.value
  };
  const total = calcularTotal();
  const nombreProducto = producto.selectedOptions[0].textContent.split("·")[0].trim();

  const btn = document.getElementById("btn-enviar");
  btn.disabled = true; btn.textContent = "Registrando…";

  // Se intenta guardar en la base de datos (funciona cuando la web está en XAMPP)
  let registro = null;
  try {
    const r = await fetch("guardar_pedido.php", {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(datos)
    });
    const j = await r.json();
    if (j.ok) registro = j; else throw new Error(j.error);
  } catch (err) {
    console.warn("No se pudo guardar en la base de datos:", err.message);
  }
  btn.disabled = false; btn.textContent = "Registrar pedido y enviar por WhatsApp";

  const ahora = new Date();
  const registradoEl = registro ? registro.registrado
    : DIAS[ahora.getDay()] + " " + ahora.toLocaleDateString("es-PE") + " " + ahora.toLocaleTimeString("es-PE", { hour: "2-digit", minute: "2-digit" });

  // Comprobante en pantalla
  document.getElementById("t-codigo").textContent = registro ? registro.codigo : "Pendiente";
  document.getElementById("t-registro").textContent = registradoEl;
  document.getElementById("t-cliente").textContent = datos.nombre;
  document.getElementById("t-producto").textContent = datos.cantidad + " × " + nombreProducto;
  document.getElementById("t-total").textContent = soles(total);
  document.getElementById("t-saldo").textContent = soles(total);
  document.getElementById("t-entrega").textContent = fechaBonita(datos.fecha);
  document.getElementById("t-nota").textContent = registro
    ? "Guarda tu código. Envía el mensaje de WhatsApp para coordinar tu adelanto."
    : "No se pudo conectar con el sistema; la tienda te asignará el código por WhatsApp.";

  // Mensaje de WhatsApp
  const texto = [
    "¡Hola Golden Bakery! Quiero hacer un pedido 🎂",
    registro ? "*Código:* " + registro.codigo : "",
    "*Registrado:* " + registradoEl,
    "*Nombre:* " + datos.nombre,
    "*Celular:* " + datos.telefono,
    "*Producto:* " + datos.cantidad + " × " + nombreProducto,
    "*Celebración:* " + datos.celebracion,
    datos.tema ? "*Tema:* " + datos.tema : "",
    datos.mensaje ? "*Mensaje:* " + datos.mensaje : "",
    "*Entrega:* " + fechaBonita(datos.fecha),
    "*Total:* " + soles(total) + " (adelanto sugerido " + soles(total / 2) + ")"
  ].filter(Boolean).join("\n");
  document.getElementById("t-whatsapp").href = "https://wa.me/" + WHATSAPP + "?text=" + encodeURIComponent(texto);

  modal.hidden = false;
  if (registro) form.reset(), calcularTotal();
});

document.getElementById("t-cerrar").addEventListener("click", () => modal.hidden = true);
modal.addEventListener("click", e => { if (e.target === modal) modal.hidden = true; });
