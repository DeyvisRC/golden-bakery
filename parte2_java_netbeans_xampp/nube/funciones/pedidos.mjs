// =========================================================
//  GOLDEN BAKERY - Buzón de pedidos en internet (Netlify Function)
//
//  La página web (parte 1) está en Netlify y la base de datos (parte 2) está en el
//  XAMPP de la PC de la tienda. Un celular o cualquier otra PC no puede llegar a ese
//  XAMPP, así que los pedidos esperan aquí:
//
//    POST   /api/pedidos            -> la página guarda un pedido y recibe su código
//    GET    /api/pedidos            -> la app de escritorio descarga los pedidos pendientes
//    DELETE /api/pedidos?codigo=... -> la app avisa que ya lo guardó en MySQL
//
//  GET y DELETE piden la clave de la tienda (cabecera X-Clave). Aquí solo está su
//  huella SHA-256, así que la clave no aparece en el código publicado.
// =========================================================
import { getStore } from "@netlify/blobs";
import { createHash } from "node:crypto";

export const config = { path: "/api/pedidos" };

const HUELLA_CLAVE = "6af5e21e20a6909b76b54b0c536075c72344346593919652df54e04a926702cd";

// Mismos productos y precios que la tabla "productos" de la base de datos
const PRODUCTOS = {
  1: { nombre: "Minitorta personalizada", precio: 25 },
  2: { nombre: "Box de cupcakes", precio: 35 },
  3: { nombre: "Box grande (combo)", precio: 50 },
};
const CELEBRACIONES = ["Cumpleaños", "Aniversario", "Graduación", "Otro"];
const DIAS = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];

const json = (datos, estado = 200) =>
  new Response(JSON.stringify(datos), {
    status: estado,
    headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" },
  });

// Hora de Lima (UTC-5, sin horario de verano)
function ahoraLima() {
  const d = new Date(Date.now() - 5 * 3600 * 1000);
  const dos = n => String(n).padStart(2, "0");
  const a = d.getUTCFullYear(), m = dos(d.getUTCMonth() + 1), dia = dos(d.getUTCDate());
  const hora = `${dos(d.getUTCHours())}:${dos(d.getUTCMinutes())}`;
  return {
    fecha: `${a}-${m}-${dia}`,                                   // 2026-12-03
    corta: `${String(a).slice(2)}${m}${dia}`,                    // 261203 (para el código)
    registro: `${a}-${m}-${dia} ${hora}:${dos(d.getUTCSeconds())}`,
    texto: `${DIAS[d.getUTCDay()]} ${dia}/${m}/${a} ${hora}`,    // jueves 03/12/2026 10:15
  };
}

const largo = s => [...s].length;
const texto = (v, max) => (typeof v === "string" ? v.trim() : "").slice(0, max);

function claveCorrecta(req) {
  const clave = req.headers.get("x-clave") || "";
  return clave !== "" && createHash("sha256").update(clave).digest("hex") === HUELLA_CLAVE;
}

async function registrar(req, pedidos, contadores) {
  const cuerpo = await req.text();
  if (cuerpo.length > 5000) return json({ ok: false, error: "Datos inválidos" }, 400);
  let d;
  try { d = JSON.parse(cuerpo); } catch { return json({ ok: false, error: "Datos inválidos" }, 400); }
  if (!d || typeof d !== "object") return json({ ok: false, error: "Datos inválidos" }, 400);

  // ---- Validación (las mismas reglas que guardar_pedido.php) ----
  const nombre = texto(d.nombre, 200);
  const telefono = texto(d.telefono, 20);
  const producto = PRODUCTOS[Number(d.producto)];
  const cantidad = Number(d.cantidad);
  const celebracion = texto(d.celebracion, 40);
  const tema = texto(d.tema, 100);
  const mensaje = texto(d.mensaje, 200);
  const fecha = texto(d.fecha, 10);
  const hoy = ahoraLima();

  const errores = [];
  if (largo(nombre) < 3 || largo(nombre) > 80) errores.push("nombre");
  if (!/^9\d{8}$/.test(telefono)) errores.push("celular");
  if (!producto) errores.push("producto");
  if (!Number.isInteger(cantidad) || cantidad < 1 || cantidad > 20) errores.push("cantidad");
  if (!CELEBRACIONES.includes(celebracion)) errores.push("celebración");
  const f = /^\d{4}-\d{2}-\d{2}$/.test(fecha) ? new Date(fecha + "T00:00:00Z") : null;
  if (!f || isNaN(f) || f.toISOString().slice(0, 10) !== fecha || fecha <= hoy.fecha) errores.push("fecha de entrega");
  if (errores.length) return json({ ok: false, error: "Revisa: " + errores.join(", ") }, 422);

  // ---- Código de registro: GB-AAMMDD-W01 (la W indica que vino de la web) ----
  const numero = (Number(await contadores.get(hoy.corta)) || 0) + 1;
  await contadores.set(hoy.corta, String(numero));
  const codigo = `GB-${hoy.corta}-W${String(numero).padStart(2, "0")}`;
  const total = producto.precio * cantidad;

  await pedidos.setJSON(codigo, {
    codigo, nombre, telefono,
    producto: Number(d.producto), cantidad, precio: producto.precio, total,
    celebracion, tema, mensaje,
    fecha_entrega: fecha, fecha_registro: hoy.registro,
  });
  return json({ ok: true, codigo, registrado: hoy.texto, total });
}

// Pedidos pendientes, una línea por pedido y campos separados por tabulador
// (cada campo va codificado para que la app de Java lo lea sin librerías extra).
async function pendientes(pedidos) {
  const { blobs } = await pedidos.list();
  const lineas = [];
  for (const { key } of blobs) {
    const p = await pedidos.get(key, { type: "json" });
    if (!p) continue;
    lineas.push([p.codigo, p.nombre, p.telefono, p.producto, p.cantidad, p.precio, p.total,
      p.celebracion, p.tema, p.mensaje, p.fecha_entrega, p.fecha_registro]
      .map(v => encodeURIComponent(String(v ?? ""))).join("\t"));
  }
  return new Response(lineas.join("\n"), {
    headers: { "Content-Type": "text/plain; charset=utf-8", "Cache-Control": "no-store" },
  });
}

export default async (req) => {
  try {
    const pedidos = getStore({ name: "golden-pedidos", consistency: "strong" });
    if (req.method === "POST") {
      const contadores = getStore({ name: "golden-contadores", consistency: "strong" });
      return await registrar(req, pedidos, contadores);
    }
    if (req.method === "GET" || req.method === "DELETE") {
      if (!claveCorrecta(req)) return json({ ok: false, error: "Clave incorrecta" }, 403);
      if (req.method === "GET") return await pendientes(pedidos);
      const codigo = new URL(req.url).searchParams.get("codigo") || "";
      if (!/^GB-\d{6}-W\d{2,}$/.test(codigo)) return json({ ok: false, error: "Código inválido" }, 400);
      await pedidos.delete(codigo);
      return json({ ok: true });
    }
    return json({ ok: false, error: "Método no permitido" }, 405);
  } catch (e) {
    console.error(e);
    return json({ ok: false, error: "No se pudo registrar el pedido. Inténtalo de nuevo." }, 500);
  }
};
