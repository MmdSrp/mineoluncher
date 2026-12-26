<?php
declare(strict_types=1);

function config(): array
{
    static $c = null;
    if ($c === null) {
        $file = getenv('MINEO_CONFIG') ?: __DIR__ . '/config.php';
        if (!is_file($file)) {
            http_response_code(500);
            exit('config.php is missing: copy config.sample.php to config.php');
        }
        $c = require $file;
    }
    return $c;
}

function db(): PDO
{
    static $db = null;
    if ($db === null) {
        $db = new PDO('sqlite:' . config()['database'], null, null, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        ]);
        $db->exec('PRAGMA busy_timeout = 5000');
        $db->exec('CREATE TABLE IF NOT EXISTS users(
            id INTEGER PRIMARY KEY, username TEXT UNIQUE COLLATE NOCASE NOT NULL, password TEXT NOT NULL,
            equipped TEXT, mc_uuid TEXT UNIQUE, mc_name TEXT COLLATE NOCASE)');
        $db->exec('CREATE TABLE IF NOT EXISTS tokens(hash TEXT PRIMARY KEY, user_id INTEGER NOT NULL, expires INTEGER NOT NULL)');
        $db->exec('CREATE TABLE IF NOT EXISTS owned(user_id INTEGER NOT NULL, item TEXT NOT NULL, PRIMARY KEY(user_id, item))');
        $db->exec('CREATE TABLE IF NOT EXISTS orders(
            id INTEGER PRIMARY KEY, user_id INTEGER NOT NULL, item TEXT NOT NULL, amount INTEGER NOT NULL,
            authority TEXT UNIQUE, status TEXT NOT NULL, ref_id TEXT, created INTEGER NOT NULL)');
        $db->exec('CREATE TABLE IF NOT EXISTS attempts(who TEXT NOT NULL, at INTEGER NOT NULL)');
    }
    return $db;
}

function query(string $sql, array $args = []): PDOStatement
{
    $s = db()->prepare($sql);
    $s->execute($args);
    return $s;
}

/** A message that is safe to show to the person. */
class UserError extends RuntimeException
{
}

function throttle(string $who, int $limit = 10): void
{
    query('DELETE FROM attempts WHERE at < ?', [time() - 900]);
    if ((int) query('SELECT COUNT(*) FROM attempts WHERE who = ?', [$who])->fetchColumn() >= $limit) {
        throw new UserError('تلاش زیاد بود؛ چند دقیقه بعد دوباره امتحان کن.');
    }
    query('INSERT INTO attempts(who, at) VALUES(?, ?)', [$who, time()]);
}

function client_ip(): string
{
    return $_SERVER['REMOTE_ADDR'] ?? '-';
}

function register_user(string $username, string $password): array
{
    if (!preg_match('/^[A-Za-z0-9_]{3,20}$/', $username)) {
        throw new UserError('نام کاربری: ۳ تا ۲۰ حرف انگلیسی، عدد یا _');
    }
    if (strlen($password) < 8 || strlen($password) > 72) {
        throw new UserError('رمز باید ۸ تا ۷۲ کاراکتر باشد.');
    }
    throttle('register:' . client_ip());
    try {
        query('INSERT INTO users(username, password) VALUES(?, ?)', [$username, password_hash($password, PASSWORD_DEFAULT)]);
    } catch (PDOException $e) {
        throw new UserError('این نام کاربری گرفته شده است.');
    }
    return user_by_id((int) db()->lastInsertId());
}

function check_password(string $username, string $password): array
{
    throttle('login:' . client_ip() . ':' . strtolower(substr($username, 0, 20)));
    $u = query('SELECT * FROM users WHERE username = ?', [$username])->fetch();
    if (!$u || !password_verify($password, $u['password'])) {
        throw new UserError('نام کاربری یا رمز اشتباه است.');
    }
    return $u;
}

function user_by_id(int $id): ?array
{
    return query('SELECT * FROM users WHERE id = ?', [$id])->fetch() ?: null;
}

function owns(int $userId, string $item): bool
{
    $cape = config()['capes'][$item] ?? null;
    if (!$cape) {
        return false;
    }
    return $cape['price'] === 0 || (bool) query('SELECT 1 FROM owned WHERE user_id = ? AND item = ?', [$userId, $item])->fetchColumn();
}

function catalog(array $user): array
{
    $out = [];
    foreach (config()['capes'] as $id => $c) {
        $out[] = ['id' => (string) $id, 'name' => $c['name'], 'price' => $c['price'],
            'owned' => owns((int) $user['id'], (string) $id), 'equipped' => $user['equipped'] === (string) $id];
    }
    return $out;
}

function equip(array $user, string $item): void
{
    if ($item !== '' && !owns((int) $user['id'], $item)) {
        throw new UserError('این کیپ را نخریده‌ای.');
    }
    query('UPDATE users SET equipped = ? WHERE id = ?', [$item ?: null, $user['id']]);
}

/* ---------- payment (Zarinpal v4) ---------- */

function gateway_api(string $path): string
{
    $base = config()['gateway_api'] ?: (config()['sandbox'] ? 'https://sandbox.zarinpal.com' : 'https://payment.zarinpal.com');
    return $base . $path;
}

function gateway_pay(string $authority): string
{
    $base = config()['gateway_pay'] ?: (config()['sandbox'] ? 'https://sandbox.zarinpal.com' : 'https://www.zarinpal.com');
    return $base . '/pg/StartPay/' . rawurlencode($authority);
}

function http_json(string $url, ?array $body = null): array
{
    $ch = curl_init($url);
    curl_setopt_array($ch, [CURLOPT_RETURNTRANSFER => true, CURLOPT_TIMEOUT => 20,
        CURLOPT_HTTPHEADER => ['Content-Type: application/json', 'Accept: application/json']]);
    if ($body !== null) {
        curl_setopt_array($ch, [CURLOPT_POST => true, CURLOPT_POSTFIELDS => json_encode($body)]);
    }
    $raw = curl_exec($ch);
    $status = curl_getinfo($ch, CURLINFO_RESPONSE_CODE);
    curl_close($ch);
    $json = is_string($raw) ? json_decode($raw, true) : null;
    return ['status' => $status, 'json' => is_array($json) ? $json : null];
}

/** Creates an order and returns the bank page to open. The price always comes from config. */
function start_purchase(array $user, string $item): string
{
    $cape = config()['capes'][$item] ?? null;
    if (!$cape) {
        throw new UserError('چنین کالایی نیست.');
    }
    if (owns((int) $user['id'], $item)) {
        throw new UserError('این کیپ را داری.');
    }
    throttle('buy:' . $user['id'], 20);
    query('INSERT INTO orders(user_id, item, amount, status, created) VALUES(?, ?, ?, ?, ?)', [$user['id'], $item, $cape['price'], 'new', time()]);
    $order = (int) db()->lastInsertId();
    $res = http_json(gateway_api('/pg/v4/payment/request.json'), [
        'merchant_id' => config()['merchant_id'],
        'amount' => $cape['price'] * 10, // تومان به ریال
        'callback_url' => config()['base_url'] . '/callback.php',
        'description' => 'Mineo cape: ' . $cape['name'] . ' (order ' . $order . ')',
    ]);
    $data = $res['json']['data'] ?? null;
    if (!is_array($data) || ($data['code'] ?? 0) !== 100 || empty($data['authority'])) {
        query("UPDATE orders SET status = 'failed' WHERE id = ?", [$order]);
        throw new UserError('اتصال به درگاه پرداخت برقرار نشد.');
    }
    query("UPDATE orders SET status = 'pending', authority = ? WHERE id = ?", [$data['authority'], $order]);
    return gateway_pay($data['authority']);
}

/**
 * Called when the bank sends the buyer back. Nothing in the URL is trusted: the gateway is asked
 * whether this authority was really paid with the amount we stored.
 */
function finish_purchase(string $authority, string $status): array
{
    $o = query('SELECT * FROM orders WHERE authority = ?', [$authority])->fetch();
    if (!$o) {
        return ['ok' => false, 'message' => 'سفارش پیدا نشد.'];
    }
    if ($o['status'] === 'paid') {
        return ['ok' => true, 'ref' => $o['ref_id']];
    }
    if ($status !== 'OK') {
        // Left pending: a forged "NOK" link must not be able to spoil a real payment.
        return ['ok' => false, 'message' => 'پرداخت انجام نشد.'];
    }
    $res = http_json(gateway_api('/pg/v4/payment/verify.json'), [
        'merchant_id' => config()['merchant_id'], 'amount' => (int) $o['amount'] * 10, 'authority' => $authority,
    ]);
    $data = $res['json']['data'] ?? null;
    if (!is_array($data) || !in_array($data['code'] ?? 0, [100, 101], true)) {
        return ['ok' => false, 'message' => 'تأیید پرداخت ناموفق بود. اگر پول کم شده، همین صفحه را دوباره باز کن.'];
    }
    $ref = (string) ($data['ref_id'] ?? '');
    db()->beginTransaction();
    query("UPDATE orders SET status = 'paid', ref_id = ? WHERE id = ?", [$ref, $o['id']]);
    query('INSERT OR IGNORE INTO owned(user_id, item) VALUES(?, ?)', [$o['user_id'], $o['item']]);
    db()->commit();
    return ['ok' => true, 'ref' => $ref];
}

/* ---------- Minecraft account link (for showing capes to other players) ---------- */

function link_minecraft(array $user, string $username, string $serverId): string
{
    if (!preg_match('/^\w{1,16}$/', $username) || !preg_match('/^[a-f0-9]{32,40}$/', $serverId)) {
        throw new UserError('درخواست نامعتبر است.');
    }
    $base = config()['session_server'] ?: 'https://sessionserver.mojang.com';
    // Mojang answers only if this player really just "joined" with this id, so names cannot be faked.
    $res = http_json($base . '/session/minecraft/hasJoined?' . http_build_query(['username' => $username, 'serverId' => $serverId]));
    $p = $res['json'];
    if ($res['status'] !== 200 || empty($p['id']) || empty($p['name'])) {
        throw new UserError('اکانت ماینکرفت تأیید نشد.');
    }
    query('UPDATE users SET mc_uuid = NULL, mc_name = NULL WHERE mc_uuid = ? OR mc_name = ?', [$p['id'], $p['name']]);
    query('UPDATE users SET mc_uuid = ?, mc_name = ? WHERE id = ?', [$p['id'], $p['name'], $user['id']]);
    return $p['name'];
}

function cape_file(string $id): ?string
{
    if (!isset(config()['capes'][$id]) || !preg_match('/^\w+$/', $id)) {
        return null;
    }
    $f = __DIR__ . '/public/capes/' . $id . '.png';
    return is_file($f) ? $f : null;
}
