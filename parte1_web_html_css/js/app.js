// =========================================================
//  GOLDEN BAKERY - Comportamiento de la página
// =========================================================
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

// ---------- Envío del pedido ----------
// Publicada en internet (Netlify): el pedido va al buzón /api/pedidos, que funciona desde
// cualquier celular o PC; la app de escritorio lo pasa luego a la base de datos de XAMPP.
// Abierta en la PC de la tienda (archivo local o Live Server): va directo a XAMPP.
const EN_INTERNET = location.protocol === "https:";
const SERVIDOR = EN_INTERNET ? "/api/pedidos" : "http://localhost/goldenbakery/guardar_pedido.php";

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
  const nombreProducto = producto.selectedOptions[0].textContent.split("·")[0].trim();

  const btn = document.getElementById("btn-enviar");
  btn.disabled = true; btn.textContent = "Registrando…";

  let registro;
  try {
    const r = await fetch(SERVIDOR, {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(datos)
    });
    registro = await r.json();
    if (!registro.ok) throw new Error(registro.error || "No se pudo registrar");
  } catch (err) {
    const sinConexion = err instanceof TypeError || err instanceof SyntaxError;
    errorBox.textContent = !sinConexion ? err.message
      : EN_INTERNET ? "No se pudo enviar el pedido. Revisa tu conexión a internet e inténtalo de nuevo."
      : "No se pudo conectar con el sistema de pedidos. Verifica que XAMPP (Apache y MySQL) esté encendido.";
    return;
  } finally {
    btn.disabled = false; btn.textContent = "Registrar pedido";
  }

  // Comprobante en pantalla con los datos que guardó la base de datos
  document.getElementById("t-codigo").textContent = registro.codigo;
  document.getElementById("t-registro").textContent = registro.registrado;
  document.getElementById("t-cliente").textContent = datos.nombre;
  document.getElementById("t-producto").textContent = datos.cantidad + " × " + nombreProducto;
  document.getElementById("t-total").textContent = soles(registro.total);
  document.getElementById("t-saldo").textContent = soles(registro.total);
  document.getElementById("t-entrega").textContent = fechaBonita(datos.fecha);

  // Animación de "pedido registrado correctamente" (se reinicia cada vez)
  const ticket = document.getElementById("ticket");
  ticket.classList.remove("animar");
  void ticket.offsetWidth;
  ticket.classList.add("animar");
  modal.hidden = false;
  form.reset();
  calcularTotal();
});

document.getElementById("t-cerrar").addEventListener("click", () => modal.hidden = true);
modal.addEventListener("click", e => { if (e.target === modal) modal.hidden = true; });

// ---------- App de escritorio: solo se muestra en computadoras con Windows ----------
const plataforma = (navigator.userAgentData && navigator.userAgentData.platform) || navigator.platform || navigator.userAgent;
const esCelular = (navigator.userAgentData && navigator.userAgentData.mobile) || /Android|iPhone|iPad|Mobi/i.test(navigator.userAgent);
if (/win/i.test(plataforma) && !esCelular) {
  document.querySelectorAll(".solo-windows").forEach(el => el.hidden = false);
  // Si se abrió el enlace directo (#app-escritorio), ir a la sección ya visible
  if (location.hash === "#app-escritorio") document.getElementById("app-escritorio").scrollIntoView();
}
