<?php
// =========================================================
//  GOLDEN BAKERY - Guarda en MySQL los pedidos hechos desde la web
//  Va en C:\xampp\htdocs\goldenbakery\ (Apache + MySQL encendidos en XAMPP).
// =========================================================
header('Content-Type: application/json; charset=utf-8');
date_default_timezone_set('America/Lima');

// Permite que la página publicada en Netlify envíe pedidos a este XAMPP
$origen = $_SERVER['HTTP_ORIGIN'] ?? '';
$permitido = $origen === 'https://golden-bakery-p20u.netlify.app'          // página publicada
    || $origen === 'null'                                                  // index.html abierto con doble clic
    || preg_match('#^http://(localhost|127\.0\.0\.1)(:\d+)?$#', $origen); // XAMPP o Live Server de VS Code
if ($permitido) {
    header("Access-Control-Allow-Origin: $origen");
    header('Vary: Origin');
    header('Access-Control-Allow-Methods: POST, OPTIONS');
    header('Access-Control-Allow-Headers: Content-Type');
    header('Access-Control-Allow-Private-Network: true');
}
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

function responder($datos, $codigo = 200) {
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') responder(['ok' => false, 'error' => 'Método no permitido'], 405);

$d = json_decode(file_get_contents('php://input'), true);
if (!is_array($d)) responder(['ok' => false, 'error' => 'Datos inválidos'], 400);

// ---- Validación (nunca confiar solo en el navegador) ----
$nombre      = trim($d['nombre'] ?? '');
$telefono    = trim($d['telefono'] ?? '');
$productoId  = (int)($d['producto'] ?? 0);
$cantidad    = (int)($d['cantidad'] ?? 0);
$celebracion = trim($d['celebracion'] ?? '');
$tema        = trim($d['tema'] ?? '');
$mensaje     = trim($d['mensaje'] ?? '');
$fecha       = $d['fecha'] ?? '';

$errores = [];
if (mb_strlen($nombre) < 3 || mb_strlen($nombre) > 80) $errores[] = 'nombre';
if (!preg_match('/^9\d{8}$/', $telefono))              $errores[] = 'celular';
if ($cantidad < 1 || $cantidad > 20)                    $errores[] = 'cantidad';
if (!in_array($celebracion, ['Cumpleaños', 'Aniversario', 'Graduación', 'Otro'], true)) $errores[] = 'celebración';
$f = DateTime::createFromFormat('Y-m-d', $fecha);
if (!$f || $f->format('Y-m-d') !== $fecha || $fecha <= date('Y-m-d')) $errores[] = 'fecha de entrega';
if ($errores) responder(['ok' => false, 'error' => 'Revisa: ' . implode(', ', $errores)], 422);

try {
    $db = new PDO('mysql:host=localhost;dbname=golden_bakery;charset=utf8mb4', 'root', '', [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
    ]);
    $db->exec("SET time_zone = '-05:00'");
    $db->beginTransaction();

    // Precio real desde la base de datos (no desde el navegador)
    $st = $db->prepare('SELECT nombre, precio FROM productos WHERE id = ? AND activo = 1');
    $st->execute([$productoId]);
    $prod = $st->fetch(PDO::FETCH_ASSOC);
    if (!$prod) responder(['ok' => false, 'error' => 'Producto no existe'], 422);
    $total = $prod['precio'] * $cantidad;

    // Cliente: si el celular ya existe se reutiliza
    $st = $db->prepare('SELECT id FROM clientes WHERE telefono = ?');
    $st->execute([$telefono]);
    $clienteId = $st->fetchColumn();
    if (!$clienteId) {
        $db->prepare('INSERT INTO clientes (nombre, telefono) VALUES (?, ?)')->execute([$nombre, $telefono]);
        $clienteId = $db->lastInsertId();
    }

    // Código de registro: GB-AAMMDD-NNN (número correlativo del día)
    $hoy = date('ymd');
    $st = $db->prepare("SELECT COALESCE(MAX(CAST(SUBSTRING(codigo, 11) AS UNSIGNED)), 0)
                        FROM pedidos WHERE codigo LIKE ? FOR UPDATE");
    $st->execute(["GB-$hoy-%"]);
    $codigo = sprintf('GB-%s-%03d', $hoy, $st->fetchColumn() + 1);
    $ahora  = date('Y-m-d H:i:s');

    $db->prepare('INSERT INTO pedidos (codigo, cliente_id, producto_id, cantidad, precio_unitario, total,
                    celebracion, tema, mensaje, fecha_registro, fecha_entrega, origen)
                  VALUES (?,?,?,?,?,?,?,?,?,?,?, \'Web\')')
       ->execute([$codigo, $clienteId, $productoId, $cantidad, $prod['precio'], $total,
                  $celebracion, $tema ?: null, $mensaje ?: null, $ahora, $fecha]);
    $db->commit();

    $dias = ['domingo', 'lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado'];
    responder([
        'ok'         => true,
        'codigo'     => $codigo,
        'registrado' => $dias[(int)date('w')] . ' ' . date('d/m/Y H:i'),
        'total'      => $total,
    ]);
} catch (PDOException $e) {
    if (isset($db) && $db->inTransaction()) $db->rollBack();
    responder(['ok' => false, 'error' => 'Error con la base de datos'], 500);
}
