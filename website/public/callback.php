<?php
declare(strict_types=1);
require __DIR__ . '/../lib.php';
$r = finish_purchase((string) ($_GET['Authority'] ?? ''), (string) ($_GET['Status'] ?? ''));
?>
<!doctype html>
<html lang="fa" dir="rtl">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Mineo</title><link rel="stylesheet" href="assets/style.css"></head>
<body><main><div class="box">
<?php if ($r['ok']): ?>
  <h1>✅ خرید موفق بود</h1><p>کد پیگیری: <b dir="ltr"><?= htmlspecialchars((string) $r['ref'], ENT_QUOTES) ?></b></p><p>به لانچر برگرد؛ کیپ خودش اضافه می‌شود.</p>
<?php else: ?>
  <h1>خرید کامل نشد</h1><p><?= htmlspecialchars($r['message'], ENT_QUOTES) ?></p>
<?php endif ?>
  <a href="index.php">برگشت به فروشگاه</a>
</div></main></body></html>
