<?php
// API used by the launcher and the in-game mod.
declare(strict_types=1);
require __DIR__ . '/../lib.php';

function reply(array $data, int $status = 200): void
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

function send_png(?string $file): void
{
    if (!$file) {
        http_response_code(404);
        exit;
    }
    header('Content-Type: image/png');
    header('Cache-Control: public, max-age=300');
    readfile($file);
    exit;
}

try {
    $do = (string) ($_GET['do'] ?? '');

    // Public: the cape a verified player wears, and catalogue previews.
    if ($do === 'cape') {
        $id = query('SELECT equipped FROM users WHERE mc_name = ?', [(string) ($_GET['name'] ?? '')])->fetchColumn();
        send_png($id ? cape_file($id) : null);
    }
    if ($do === 'preview') {
        send_png(cape_file((string) ($_GET['id'] ?? '')));
    }

    if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
        reply(['error' => 'POST only'], 405);
    }
    $in = json_decode((string) file_get_contents('php://input'), true) ?: [];
    $text = fn (string $k): string => is_string($in[$k] ?? null) ? $in[$k] : '';

    if ($do === 'login') {
        $u = check_password($text('username'), $text('password'));
        $token = bin2hex(random_bytes(32));
        query('DELETE FROM tokens WHERE expires < ?', [time()]);
        query('INSERT INTO tokens(hash, user_id, expires) VALUES(?, ?, ?)', [hash('sha256', $token), $u['id'], time() + 60 * 86400]);
        reply(['token' => $token, 'username' => $u['username']]);
    }

    // Everything below needs the token. A custom header survives shared hosts that drop Authorization.
    $hash = hash('sha256', (string) ($_SERVER['HTTP_X_AUTH_TOKEN'] ?? ''));
    $row = query('SELECT user_id FROM tokens WHERE hash = ? AND expires >= ?', [$hash, time()])->fetch();
    $user = $row ? user_by_id((int) $row['user_id']) : null;
    if (!$user) {
        reply(['error' => 'دوباره وارد شو.', 'code' => 'auth'], 401);
    }

    switch ($do) {
        case 'me':
            break;
        case 'equip':
            equip($user, $text('item'));
            break;
        case 'buy':
            reply(['url' => start_purchase($user, $text('item'))]);
        case 'link':
            link_minecraft($user, $text('username'), $text('serverId'));
            break;
        case 'logout':
            query('DELETE FROM tokens WHERE hash = ?', [$hash]);
            reply(['ok' => true]);
        default:
            reply(['error' => 'unknown'], 404);
    }
    $user = user_by_id((int) $user['id']);
    reply(['username' => $user['username'], 'minecraft' => $user['mc_name'], 'items' => catalog($user)]);
} catch (UserError $e) {
    reply(['error' => $e->getMessage()], 400);
} catch (Throwable $e) {
    error_log((string) $e);
    reply(['error' => 'خطای سرور'], 500);
}
