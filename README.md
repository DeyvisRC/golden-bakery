# Golden Bakery · Sistema de pedidos

Proyecto del curso **Programación 1** – Ingeniería Industrial – Universidad Nacional Hermilio Valdizán (UNHEVAL).

Pastelería de minitortas personalizadas en Huánuco. El proyecto tiene tres partes:

| Parte | Tecnología | Carpeta |
|---|---|---|
| Página web | HTML + CSS + JavaScript (diseño hecho en Figma) | `web/` |
| Aplicación de escritorio | Java Swing (NetBeans 8.2, JDK 8) | `escritorio/` |
| Base de datos | MySQL / MariaDB (XAMPP) | `base_de_datos/` |
| Programa listo para usar | `.jar` ejecutable | `ejecutable/` |

## Productos y precios

| Producto | Precio |
|---|---|
| Minitorta personalizada | S/ 25.00 |
| Box de cupcakes | S/ 35.00 |
| Box grande (minitorta + cupcakes) | S/ 50.00 aprox. |

## Qué guarda cada pedido

- **Código de registro** automático: `GB-AAMMDD-NNN` (ej.: `GB-261202-003` = 3.er pedido del 02/12/2026)
- **Día, fecha y hora** exactas en que se registró el pedido
- Cliente y celular
- Producto, cantidad y precio
- **Total**, **cuánto pagó** y **cuánto falta cancelar** (se calcula solo)
- Historial de pagos (cada adelanto con su fecha, hora y método: Efectivo, Yape, Plin, Transferencia)
- **Día y hora de entrega**
- Estado: Pendiente → En preparación → Listo → Entregado (o Cancelado)
- Origen: pedido hecho en la tienda o desde la web

## Cómo instalarlo

### 1. Base de datos
1. Abre el **Panel de Control de XAMPP** y pulsa **Start** en **Apache** y **MySQL**.
2. Entra a http://localhost/phpmyadmin
3. Pestaña **Importar** → elige `base_de_datos/golden_bakery.sql` → **Continuar**.

### 2. Aplicación de escritorio (sin NetBeans)
Doble clic en **`ejecutable/Iniciar Golden Bakery.bat`** (enciende MySQL si está apagado y abre la app).
También puedes hacer doble clic en `GoldenBakery.jar`.

- Usuario: **admin**
- Contraseña: **admin123**

> Si tu MySQL tiene contraseña, crea `conexion.properties` junto al `.jar` con la línea `clave=tu_clave`.

### 3. Abrir el código en NetBeans
**File → Open Project** → elige la carpeta `escritorio`. Para generar el `.jar`: **Clean and Build** (queda en `escritorio/dist`).

### 4. Página web
Copia la carpeta `web` a `C:\xampp\htdocs\goldenbakery` y abre http://localhost/goldenbakery

Los pedidos hechos en la web se guardan en la misma base de datos (`guardar_pedido.php`) y aparecen en la aplicación de escritorio con origen **Web**. Después se abre WhatsApp con el pedido y su código.

## Estructura de la base de datos

```
usuarios (id, usuario, clave SHA-256, nombre)
productos(id, nombre, descripcion, precio, activo)
clientes (id, nombre, telefono)
pedidos  (id, codigo, cliente_id → clientes, producto_id → productos, cantidad,
          precio_unitario, total, monto_pagado, saldo = total − monto_pagado,
          celebracion, tema, mensaje, fecha_registro, fecha_entrega, hora_entrega,
          estado, origen)
pagos    (id, pedido_id → pedidos, monto, metodo, fecha_pago)
v_pedidos  → vista que une pedidos + clientes + productos
```

## Estructura del código Java

```
pe.unheval.goldenbakery
├── App.java                 → clase principal (main)
├── datos/                   → acceso a MySQL (JDBC)
│   ├── Conexion.java
│   ├── UsuarioDAO.java      → inicio de sesión
│   ├── ProductoDAO.java     → lista de productos y precios
│   └── PedidoDAO.java       → registrar, listar, modificar, pagar, eliminar
├── modelo/                  → clases de datos
│   ├── Pedido.java, Producto.java, Pago.java
│   └── Formato.java         → soles, día/fecha/hora en español
└── vista/                   → ventanas (Swing)
    ├── LoginFrame.java      → inicio de sesión
    ├── PrincipalFrame.java  → resumen + tabla de pedidos + búsqueda
    ├── PedidoDialog.java    → formulario nuevo / modificar pedido
    ├── PagoDialog.java      → registrar adelanto o cancelación
    ├── ComprobanteDialog.java → comprobante imprimible
    ├── Estilo.java, Icono.java
```
