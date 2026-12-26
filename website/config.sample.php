<?php
// این فایل را به config.php کپی کن و مقدارها را پر کن.  Copy to config.php and fill in.
return [
    'base_url'    => 'https://example.com',   // آدرس پوشهٔ public، بدون / آخر
    'merchant_id' => '',                      // مرچنت کد زرین‌پال (۳۶ کاراکتر)
    'sandbox'     => true,                    // برای پول واقعی false
    'database'    => __DIR__ . '/data/mineo.sqlite',
    // قیمت به تومان؛ 0 یعنی رایگان. فایل تصویر 64x32 در public/capes
    'capes' => [
        'aurora'  => ['name' => 'Aurora',  'price' => 0],
        'sakura'  => ['name' => 'Sakura',  'price' => 45000],
        'midnight'=> ['name' => 'Midnight','price' => 45000],
        'ember'   => ['name' => 'Ember',   'price' => 60000],
    ],
    // فقط برای تست؛ خالی بگذار.  Test overrides; leave empty.
    'gateway_api' => '', 'gateway_pay' => '', 'session_server' => '',
];
