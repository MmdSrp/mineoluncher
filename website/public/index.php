<?php
declare(strict_types=1);
require __DIR__ . '/../lib.php';

session_set_cookie_params(['httponly' => true, 'samesite' => 'Lax', 'secure' => !empty($_SERVER['HTTPS'])]);
session_start();
$_SESSION['csrf'] ??= bin2hex(random_bytes(16));
$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    try {
        if (!hash_equals($_SESSION['csrf'], (string) ($_POST['csrf'] ?? ''))) {
            throw new UserError('صفحه را تازه کن و دوباره امتحان کن.');
        }
        $do = (string) ($_POST['do'] ?? '');
        $user = isset($_SESSION['uid']) ? user_by_id($_SESSION['uid']) : null;
        if ($do === 'login' || $do === 'register') {
            $fn = $do === 'login' ? 'check_password' : 'register_user';
            $u = $fn((string) ($_POST['username'] ?? ''), (string) ($_POST['password'] ?? ''));
            session_regenerate_id(true);
            $_SESSION['uid'] = (int) $u['id'];
        } elseif ($do === 'logout') {
            unset($_SESSION['uid']);
        } elseif ($user && $do === 'buy') {
            header('Location: ' . start_purchase($user, (string) ($_POST['item'] ?? '')));
            exit;
        } elseif ($user && $do === 'equip') {
            equip($user, (string) ($_POST['item'] ?? ''));
        }
        header('Location: index.php');
        exit;
    } catch (UserError $e) {
        $error = $e->getMessage();
    }
}

$user = isset($_SESSION['uid']) ? user_by_id($_SESSION['uid']) : null;
$h = fn ($s) => htmlspecialchars((string) $s, ENT_QUOTES, 'UTF-8');
$csrf = '<input type="hidden" name="csrf" value="' . $h($_SESSION['csrf']) . '">';
?>
<!doctype html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Mineo Store</title><link rel="stylesheet" href="assets/style.css">
</head>
<body>
<header><b dir="ltr">MINEO STORE</b>
<?php if ($user): ?>
  <form method="post"><?= $csrf ?><span><?= $h($user['username']) ?></span> <button name="do" value="logout" class="ghost">خروج</button></form>
<?php endif ?>
</header>
<main>
<?php if ($error): ?><p class="error"><?= $h($error) ?></p><?php endif ?>
<?php if (!$user): ?>
  <form method="post" class="box">
    <?= $csrf ?>
    <h1>ورود یا ثبت‌نام</h1>
    <input name="username" placeholder="نام کاربری" required maxlength="20" dir="ltr" autocomplete="username">
    <input name="password" type="password" placeholder="رمز (حداقل ۸)" required maxlength="72" dir="ltr" autocomplete="current-password">
    <div class="row"><button name="do" value="login">ورود</button><button name="do" value="register" class="ghost">ساخت حساب</button></div>
  </form>
<?php else: ?>
  <h1>کیپ‌ها</h1>
  <div class="grid">
  <?php foreach (catalog($user) as $c): ?>
    <form method="post" class="box item">
      <?= $csrf ?><input type="hidden" name="item" value="<?= $c['equipped'] ? '' : $h($c['id']) ?>">
      <i style="background-image:url(api.php?do=preview&amp;id=<?= $h($c['id']) ?>)"></i>
      <b dir="ltr"><?= $h($c['name']) ?></b>
      <small><?= $c['price'] ? number_format($c['price']) . ' تومان' : 'رایگان' ?></small>
      <?php if ($c['equipped']): ?><button name="do" value="equip" class="ghost">درآوردن</button>
      <?php elseif ($c['owned']): ?><button name="do" value="equip">پوشیدن</button>
      <?php else: ?><button name="do" value="buy" onclick="this.form.item.value='<?= $h($c['id']) ?>'">خرید</button><?php endif ?>
    </form>
  <?php endforeach ?>
  </div>
  <p class="note">با همین حساب در لانچر Mineo وارد شو (صفحهٔ «فروشگاه»).</p>
<?php endif ?>
<p class="note">Mineo وابسته به Mojang یا Microsoft نیست.</p>
</main>
</body>
</html>
