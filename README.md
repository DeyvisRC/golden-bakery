# Golden Bakery · Sistema de pedidos

Proyecto del curso **Programación 1** – Ingeniería Industrial – Universidad Nacional Hermilio Valdizán (UNHEVAL).
Pastelería de minitortas personalizadas en Huánuco.

El trabajo está dividido en **dos partes**:

| Parte | Qué contiene | Herramientas | Carpeta |
|---|---|---|---|
| **1. Página web** | El diseño (hecho en Figma) | HTML + CSS (Visual Studio Code) | `parte1_web_html_css/` |
| **2. Sistema** | Formulario de pedidos + base de datos | Java (NetBeans) + XAMPP (MySQL y Apache) | `parte2_java_netbeans_xampp/` |

Página publicada: **https://golden-bakery-p20u.netlify.app/**

## Cómo funciona

```
 Cliente (celular o PC)        Internet (Netlify)              PC de la tienda (Parte 2)
 ┌──────────────────────┐ POST ┌────────────────────────┐ cada 8 s ┌──────────────────────────┐
 │ Página web (Parte 1) │ ───▶ │ Buzón /api/pedidos     │ ◀─────── │ App NetBeans (Java)      │
 │ "Haz tu pedido"      │      │ (nube/funciones/       │  con     │   └─▶ MySQL golden_bakery│
 └──────────────────────┘      │  pedidos.mjs)          │  clave   │       (XAMPP, por JDBC)  │
                               └────────────────────────┘          └──────────────────────────┘
```

1. El cliente llena el formulario de la página **desde cualquier celular o PC** y pulsa **Registrar pedido**.
2. El pedido se guarda en el **buzón de pedidos** en internet y la página muestra al instante su **código de registro** (ej.: `GB-261203-W01`; la **W** indica que vino de la web) con el día, la fecha y la hora.
3. La aplicación de escritorio revisa el buzón cada 8 segundos, guarda los pedidos nuevos en la base de datos **golden_bakery** de XAMPP (origen *Web*) y los quita del buzón. Desde ahí se cobra el adelanto, se cambia el estado o se modifica.

Si la PC de la tienda está apagada, los pedidos esperan en el buzón y entran a XAMPP apenas se abre la aplicación. El buzón está protegido con la **clave de pedidos web** de la tienda (se escribe una vez en la app y queda en `conexion.properties`; en el código solo está su huella SHA-256).

Si abres la página en la PC de la tienda como archivo local o con Live Server, el pedido va directo a XAMPP por `guardar_pedido.php`.

## Productos y precios

| Producto | Precio |
|---|---|
| Minitorta personalizada | S/ 25.00 |
| Box de cupcakes | S/ 35.00 |
| Box grande (minitorta + cupcakes) | S/ 50.00 aprox. |

## Qué guarda cada pedido

- **Código de registro** automático: `GB-AAMMDD-NNN` (ej.: `GB-261202-003` = 3.er pedido del 02/12/2026)
- **Día, fecha y hora** exactas en que se registró
- Cliente y celular, producto, cantidad y precio
- **Total**, **cuánto pagó** y **cuánto falta cancelar** (se calcula solo)
- Historial de pagos (cada pago con su fecha, hora y método: Efectivo, Yape, Plin, Transferencia)
- **Día y hora de entrega**, estado (Pendiente → En preparación → Listo → Entregado) y origen (Web o Tienda)

---

## PARTE 1 · Página web (HTML + CSS)

```
parte1_web_html_css/
├── index.html        → estructura de la página
├── css/estilos.css   → todo el diseño (colores, tipografías, tarjetas, galería)
├── js/app.js         → galería, precios del formulario y envío del pedido a XAMPP
└── img/              → fotos de las minitortas
```

Se abre con **Visual Studio Code**. Está publicada en Netlify (el archivo `netlify.toml` le indica a Netlify que publique esta carpeta).

## PARTE 2 · Java (NetBeans) + XAMPP

```
parte2_java_netbeans_xampp/
├── netbeans_escritorio/            → proyecto NetBeans (File → Open Project)
│   └── src/pe/unheval/goldenbakery/
│       ├── App.java                → clase principal: abre el formulario
│       ├── vista/FormularioPedido.java + FormularioPedido.form  → el formulario (pestaña Design)
│       ├── vista/Estilo.java, Icono.java
│       ├── datos/Conexion.java     → conexión a MySQL (Run File = prueba de conexión)
│       ├── datos/PedidoDAO.java, ProductoDAO.java
│       ├── datos/PedidosWeb.java   → trae los pedidos del buzón de internet a MySQL
│       └── modelo/Pedido.java, Producto.java, Pago.java, Formato.java
├── nube/funciones/pedidos.mjs    → buzón de pedidos en Netlify (recibe los pedidos de la web)
├── xampp/
│   ├── base_de_datos/golden_bakery.sql      → se importa en phpMyAdmin
│   └── htdocs/goldenbakery/guardar_pedido.php → va en C:\xampp\htdocs\goldenbakery\
└── ejecutable/
    ├── GoldenBakery.exe            → programa listo (doble clic)
    └── GoldenBakery.jar
```

### Instalación
1. **XAMPP**: pulsa **Start** en **Apache** y **MySQL**.
2. **Base de datos**: entra a http://localhost/phpmyadmin → **Importar** → `xampp/base_de_datos/golden_bakery.sql`.
3. **Recibir pedidos de la web**: copia la carpeta `xampp/htdocs/goldenbakery` a `C:\xampp\htdocs\`.
4. **Programa**: doble clic en `ejecutable/GoldenBakery.exe` (necesita Java 8 o superior instalado). La primera vez se instala solo y crea el acceso directo **Golden Bakery** en el escritorio y en el menú Inicio.

### Conexión a la base de datos

| Dato | Valor |
|---|---|
| Servidor | `localhost` |
| Puerto | `3306` |
| Base de datos | `golden_bakery` |
| Usuario | `root` |
| Contraseña | *(vacía, la de XAMPP por defecto)* |
| URL JDBC | `jdbc:mysql://localhost:3306/golden_bakery` |

Si tu MySQL tiene contraseña, crea `conexion.properties` junto al programa con la línea `clave=tu_clave`.

### Estructura de la base de datos

```
productos(id, nombre, descripcion, precio, activo)
clientes (id, nombre, telefono)
pedidos  (id, codigo, cliente_id → clientes, producto_id → productos, cantidad,
          precio_unitario, total, monto_pagado, saldo = total − monto_pagado,
          celebracion, tema, mensaje, fecha_registro, fecha_entrega, hora_entrega,
          estado, origen)
pagos    (id, pedido_id → pedidos, monto, metodo, fecha_pago)
v_pedidos  → vista que une pedidos + clientes + productos
```
