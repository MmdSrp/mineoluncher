'use strict';
const STRINGS = {
  home: ['Home', 'خانه'], accounts: ['Accounts', 'اکانت‌ها'], game: ['Game', 'نصب بازی'], settings: ['Settings', 'تنظیمات'], guide: ['Guide', 'راهنما'], news: ['News', 'اخبار'],
  shop: ['Store', 'فروشگاه'], shopLead: ['Capes for your Mineo client.', 'کیپ برای کلاینت Mineo.'],
  siteUrl: ['Store address', 'آدرس سایت فروشگاه'], siteAccount: ['Website account', 'حساب سایت'],
  siteNote: ['For cosmetics only. It is separate from your Minecraft account.', 'فقط برای کازمتیک است و جای اکانت ماینکرفت را نمی‌گیرد.'],
  username: ['Username', 'نام کاربری'], password: ['Password', 'رمز'], register: ['Create account on the website', 'ساخت حساب در سایت'], login: ['Sign in', 'ورود'],
  logout: ['Sign out', 'خروج'], refresh: ['Refresh', 'تازه‌سازی'], buy: ['Buy', 'خرید'], wear: ['Wear', 'پوشیدن'], takeOff: ['Take off', 'درآوردن'], free: ['Free', 'رایگان'], toman: ['toman', 'تومان'],
  paying: ['Finish the payment in your browser. The cape appears here by itself.', 'پرداخت را در مرورگر تمام کن؛ کیپ خودش اینجا اضافه می‌شود.'], bought: ['Purchase successful:', 'خرید موفق بود:'],
  tagline: ['Clean HUD, steady frames, your own layout.', 'رابط تمیز، فریم پایدار، چیدمان دلخواه خودت.'],
  profile: ['Client profile', 'پروفایل کلاینت'], memory: ['Memory', 'رم'], quickJoin: ['Join on start', 'ورود مستقیم به سرور'], clientMod: ['Mineo mod', 'مود Mineo'],
  mainMenu: ['Main menu', 'منوی اصلی'], included: ['Included', 'آماده'], missing: ['Not in this build', 'در این نسخه نیست'],
  ready: ['Ready', 'آماده'], running: ['Running', 'در حال اجرا'], working: ['Working', 'در حال انجام'], notInstalled: ['Not installed', 'نصب نشده'],
  launch: ['Launch Game', 'اجرای بازی'], wait: ['Please wait', 'صبر کن'], signIn: ['Sign in to play', 'برای بازی وارد شو'],
  install: ['Install', 'نصب'], repair: ['Repair', 'تعمیر'],
  signedOut: ['Not signed in', 'وارد نشده‌ای'], addOne: ['Add an account', 'افزودن اکانت'], offlineKind: ['Offline profile', 'پروفایل آفلاین'], msKind: ['Microsoft account', 'اکانت مایکروسافت'],
  accountsLead: ['Sign in with the Microsoft account that owns Minecraft: Java Edition.', 'با اکانت مایکروسافتی وارد شو که Minecraft: Java Edition را دارد.'],
  msAccount: ['Microsoft account', 'اکانت مایکروسافت'], msNote: ['Sign-in happens on Microsoft’s page. Mineo never sees your password.', 'ورود در سایت خود مایکروسافت انجام می‌شود و Mineo رمزت را نمی‌بیند.'],
  addAccount: ['Add account', 'افزودن'], needId: ['Sign-in needs a client ID first.', 'برای ورود، اول باید Client ID وارد شود.'], openGuide: ['How do I get one?', 'چطور بگیرم؟'],
  enterCode: ['Enter this code on the Microsoft page that just opened:', 'این کد را در صفحهٔ مایکروسافت که باز شد وارد کن:'], cancel: ['Cancel', 'انصراف'],
  offline: ['Offline profile', 'پروفایل آفلاین'], playerName: ['Player name', 'نام بازیکن'], addOffline: ['Add offline', 'ساخت آفلاین'],
  offlineOpen: ['Plays singleplayer, LAN and offline-mode servers without signing in each time.', 'برای تک‌نفره، LAN و سرورهای آفلاین، بدون ورود دوباره.'],
  offlineLocked: ['Unlocks after one Microsoft sign-in with an account that owns Minecraft.', 'بعد از یک‌بار ورود با اکانتی که ماینکرفت را خریده باز می‌شود.'],
  select: ['Select', 'انتخاب'], selected: ['Selected', 'انتخاب‌شده'], remove: ['Remove', 'حذف'],
  installNote: ['Downloads Minecraft 1.8.9, Forge, assets and Java 8. Running it again repairs damaged files.', 'ماینکرفت 1.8.9، Forge، فایل‌های بازی و Java 8 دانلود می‌شود. اجرای دوباره، فایل‌های خراب را تعمیر می‌کند.'],
  noJar: ['This build does not contain the Mineo client mod, so the game runs as plain Forge 1.8.9. Use the build made by GitHub Actions, or choose the jar below.', 'مود Mineo داخل این نسخه نیست، پس بازی به‌صورت Forge 1.8.9 ساده اجرا می‌شود. نسخهٔ ساختهٔ GitHub Actions را بگیر یا فایل jar را پایین انتخاب کن.'],
  gameDir: ['Game folder', 'پوشهٔ بازی'], browse: ['Browse', 'انتخاب'], open: ['Open', 'باز کردن'], clientJar: ['Client mod jar', 'فایل jar مود'], bundled: ['Bundled with the launcher', 'همراه لانچر'],
  official: ['Use with the official launcher', 'استفاده در لانچر رسمی'], officialNote: ['Copies the Mineo mod into .minecraft/mods.', 'مود Mineo را در ‎.minecraft/mods کپی می‌کند.'], copyMod: ['Copy mod', 'کپی مود'], copied: ['Mod copied to', 'مود کپی شد در'],
  log: ['Game log', 'گزارش بازی'], logEmpty: ['The log appears when Minecraft starts.', 'وقتی بازی اجرا شود گزارش اینجا می‌آید.'], stop: ['Stop Minecraft', 'بستن بازی'],
  wallpaper: ['Wallpaper', 'تصویر پس‌زمینه'], chooseImage: ['Your image', 'تصویر خودت'],
  ram: ['Memory for Minecraft:', 'رم ماینکرفت:'], ramNote: ['2 GB is plenty for 1.8.9.', 'برای 1.8.9 دو گیگابایت کافی است.'],
  javaPath: ['Java 8 executable', 'مسیر Java 8'], automatic: ['Automatic (recommended)', 'خودکار (پیشنهادی)'], test: ['Test', 'تست'],
  width: ['Window width', 'عرض پنجرهٔ بازی'], height: ['Window height', 'ارتفاع پنجرهٔ بازی'], server: ['Server to join on start', 'سرور هنگام اجرا'],
  fullscreen: ['Fullscreen', 'تمام‌صفحه'], hide: ['Hide launcher while playing', 'پنهان شدن لانچر هنگام بازی'], reduceMotion: ['Reduce animations', 'انیمیشن کمتر'],
  clientId: ['Microsoft application (client) ID', 'شناسهٔ برنامهٔ مایکروسافت (Client ID)'], jvmArgs: ['Extra Java arguments', 'آرگومان‌های اضافهٔ Java'], gameArgs: ['Extra game arguments', 'آرگومان‌های اضافهٔ بازی'],
  rerun: ['Run setup again', 'اجرای دوبارهٔ راه‌اندازی'],
  keys: ['In game, Right Shift opens the client menu and holding C zooms.', 'داخل بازی، Right Shift منوی کلاینت را باز می‌کند و نگه داشتن C زوم است.'],
  newsFail: ['Minecraft news could not be loaded.', 'خبرهای ماینکرفت دریافت نشد.'], readMore: ['Read more', 'ادامه'],
  w1: ['Language', 'زبان'], w2: ['Setup', 'تنظیم'], w3: ['Install', 'نصب'],
  welcome: ['Welcome to Mineo', 'به Mineo خوش آمدی'], welcomeNote: ['Three short steps and you are set.', 'سه قدم کوتاه و تمام.'],
  skip: ['Skip', 'رد کردن'], back: ['Back', 'قبلی'], next: ['Next', 'بعدی'], finish: ['Finish', 'پایان'],
  installNow: ['Install now', 'شروع نصب'], installed: ['Installed. You can finish setup.', 'نصب کامل شد. می‌توانی ادامه بدهی.'], installDone: ['Installation complete', 'نصب کامل شد'],
  signedIn: ['Signed in', 'وارد شدی'],
  BedWars: ['Resources, armor and keystrokes for long team fights.', 'شمارش منابع، وضعیت زره و کلیدها برای فایت تیمی.'],
  PvP: ['Compact CPS and keys with a dot crosshair.', 'CPS و کلیدهای جمع‌وجور با نشانهٔ نقطه‌ای.'],
  Performance: ['Minimal HUD, fewer particles, no clouds.', 'HUD خلوت، ذرات کمتر، بدون ابر.'],
};

/** Messages coming from the launcher core, translated by pattern. */
const FA_MESSAGES = [
  [/^Set the store address first\.$/, 'اول آدرس سایت فروشگاه را وارد کن.'], [/^Sign in to the store first\.$/, 'اول وارد حساب سایت شو.'],
  [/^The store did not answer correctly.*/, 'سایت فروشگاه درست جواب نداد. آدرس را بررسی کن.'],
  [/^Reading version data$/, 'خواندن اطلاعات نسخه'], [/^Downloading game files$/, 'دانلود فایل‌های بازی'], [/^Downloading Forge libraries$/, 'دانلود کتابخانه‌های Forge'],
  [/^Downloading Forge$/, 'دانلود Forge'], [/^Downloading assets$/, 'دانلود صداها و تصاویر'], [/^Downloading Java 8$/, 'دانلود Java 8'], [/^Unpacking natives$/, 'آماده‌سازی فایل‌ها'],
  [/^Signing in$/, 'در حال ورود'], [/^Starting Minecraft$/, 'اجرای ماینکرفت'], [/^Ready$/, 'آماده'],
  [/^Could not reach (\S+?)\. .*/, 'به $1 وصل نشد. اینترنت (و در صورت نیاز VPN) را بررسی کن.'],
  [/^Could not get the Forge checksum from (.+)$/, 'از $1 جواب نگرفتیم. اینترنت یا VPN را بررسی کن.'],
  [/^Download failed \((\d+)\): (.+)$/, 'دانلود ناموفق بود (خطای $1): $2'], [/^Checksum mismatch: (.+)$/, 'فایل دانلودشده سالم نیست: $1'],
  [/^(\S+) answered (\d+).*/, '$1 خطای $2 داد.'],
  [/^Forge 1\.8\.9 needs Java 8, but the selected Java is (.+)\.$/, 'Forge 1.8.9 به Java 8 نیاز دارد ولی Java انتخابی $1 است.'],
  [/^The selected Java path does not run\.$|^That path does not run$/, 'Java در این مسیر اجرا نمی‌شود.'],
  [/client\) ID/, 'اول Client ID را در تنظیمات وارد کن (صفحهٔ راهنما).'], [/does not own/, 'این اکانت Minecraft Java ندارد.'],
  [/^Use 3 to 16/, 'نام باید ۳ تا ۱۶ حرف انگلیسی، عدد یا _ باشد.'], [/^Choose an account/, 'اول یک اکانت انتخاب کن.'],
  [/already running/, 'ماینکرفت در حال اجراست.'], [/Another task/, 'یک کار دیگر در حال انجام است.'], [/no Mineo client jar/, 'در این نسخه فایل مود وجود ندارد.'],
  [/^Java (.+) works$/, 'Java $1 درست کار می‌کند.'], [/^Automatic:/, 'خودکار: Java 8 رسمی هنگام نصب دانلود می‌شود.'],
];

let lang = 'fa';
const t = (key) => (STRINGS[key] ? STRINGS[key][lang === 'fa' ? 1 : 0] : key);
function tm(message) {
  if (lang !== 'fa') return message;
  const hit = FA_MESSAGES.find(([re]) => re.test(message));
  return hit ? message.replace(hit[0], hit[1]) : message;
}
