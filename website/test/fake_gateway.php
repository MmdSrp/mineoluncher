<?php
// Stand-in for Zarinpal and Mojang's session server, used only by the test.
$path = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
$body = json_decode(file_get_contents('php://input'), true) ?: [];
$dir = sys_get_temp_dir() . '/mineo-gw-' . $_SERVER['SERVER_PORT'];
@mkdir($dir);
header('Content-Type: application/json');
if ($path === '/pg/v4/payment/request.json') {
    $a = 'A' . bin2hex(random_bytes(17));
    file_put_contents("$dir/$a", (string) $body['amount']);
    echo json_encode(['data' => ['code' => 100, 'authority' => $a], 'errors' => []]);
} elseif (str_starts_with($path, '/pg/StartPay/')) {
    // "Paying": visiting the bank page marks the order as paid.
    $a = basename($path);
    touch("$dir/$a.paid");
    echo '{}';
} elseif ($path === '/pg/v4/payment/verify.json') {
    $a = basename($body['authority']);
    $ok = is_file("$dir/$a.paid") && file_get_contents("$dir/$a") === (string) $body['amount'];
    echo json_encode($ok ? ['data' => ['code' => 100, 'ref_id' => 12345], 'errors' => []] : ['data' => [], 'errors' => ['code' => -51]]);
} elseif ($path === '/session/minecraft/hasJoined') {
    if (($_GET['username'] ?? '') === 'MmdSrp') {
        echo json_encode(['id' => str_repeat('a', 32), 'name' => 'MmdSrp']);
    } else {
        http_response_code(204);
    }
} else {
    http_response_code(404);
}
