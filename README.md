# MHD Tunnel

A minimal Android VPN client based on [v2rayNG](https://github.com/2dust/v2rayNG) and powered by [Xray-core](https://github.com/XTLS/Xray-core).

MHD Tunnel is designed around one built-in subscription, one Xray aggregate configuration, and a simple connect/disconnect screen. The application does not expose profile editing or server selection in its main interface.

## Current implementation

- VPN-only Android client (no root or local-proxy start modes), using the existing v2rayNG VPN service lifecycle.
- Minimum Android version: Android 7.0 (API 24). Package ID: `com.mhdlabs.tunnel`.
- Xray Android core through [AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite).
- A built-in subscription profile, refreshed when the app starts.
- JSON-array subscription parsing that selects the single aggregate object containing Xray balancers and observatory settings.
- Validation of outbound tags, balancer selectors, fallback tags, and routing balancer references before replacing the cached configuration.
- The selected aggregate object is passed through as the runtime custom configuration. Its local mixed/SOCKS inbound must listen on `127.0.0.1:10808` with UDP enabled for the HEV VPN adapter. Existing routing, DNS, transport, outbound, and UDP rules are not intentionally rewritten; the VPN service adds its own TUN inbound only when the HEV adapter is disabled.
- The last valid configuration is cached locally so a temporary subscription outage does not erase the working configuration.
- A manual GitHub Actions workflow builds signed Play Store APKs and uploads them as a short-lived artifact. It does not publish a GitHub Release.

## Configure GitHub Actions

Add these repository Actions secrets:

| Secret | Purpose |
| --- | --- |
| `MHD_SUBSCRIPTION_URL` | HTTPS URL returning the subscription JSON array |
| `APP_KEYSTORE_BASE64` | Base64-encoded Android signing keystore |
| `APP_KEYSTORE_PASSWORD` | Keystore password |
| `APP_KEYSTORE_ALIAS` | Signing key alias |
| `APP_KEY_PASSWORD` | Signing key password |

Keep using the same keystore and alias for every build that must update an existing installation. Replacing the signing identity prevents Android from installing the new APK as an update over the previous one.

Run **Actions → Build MHD Tunnel → Run workflow** to create the signed APK artifacts.

The subscription response must be a JSON array containing exactly one aggregate Xray configuration. That object must contain a non-empty `outbounds` array, `routing.balancers`, and an `observatory` object. Balancer selectors and fallback tags must refer to the aggregate's outbound tags, and routing `balancerTag` values must refer to declared balancers.

## Important security notes

- GitHub Actions Secrets keep values out of the public repository source, but they do not make values embedded in a delivered APK secret.
- `MHD_SUBSCRIPTION_URL` is compiled into the application. Anyone who obtains the APK can inspect it and recover the URL. If the URL grants access to the subscription, treat it as exposed to APK recipients.
- The downloaded Xray configuration is also stored on the device so the client can reuse the last valid configuration while offline. Server credentials inside that configuration are therefore available to a sufficiently capable device owner.
- Android 17 and newer may request the local-network permission because the HEV adapter hands VPN traffic to the loopback Xray inbound.
- This repository is public. Artifacts produced by workflows in a public repository must not be treated as private downloads. Make the repository private before relying on GitHub Actions artifacts for private distribution.
- A stable Android signing keystore is required for in-place updates. Keep a secure backup of it.

## Build and tests

The Android project is in `V2rayNG/`. The build workflow initializes native submodules, builds the HEV tunnel library, downloads the Xray Android AAR matching the pinned submodule tag, and assembles the signed Play Store release APKs.

The test workflow runs JVM unit tests and debug build checks:

- [Build workflow](.github/workflows/build.yml)
- [Test workflow](.github/workflows/test.yml)

The subscription parser has JVM regression tests. A successful compile or APK assembly does not prove that the VPN starts correctly on a physical Android device. The final connection flow still requires a device test with a valid subscription endpoint and a real, authorized network configuration.

## Upstream and license

MHD Tunnel is derived from [2dust/v2rayNG](https://github.com/2dust/v2rayNG). This project is distributed under [GNU GPL-3.0](LICENSE). Preserve the applicable upstream copyright notices and license terms when modifying or redistributing the fork.

---

# فارسی

**MHD Tunnel** یک کلاینت مینیمال VPN برای اندروید است که بر پایه [v2rayNG](https://github.com/2dust/v2rayNG) ساخته شده و از [Xray-core](https://github.com/XTLS/Xray-core) استفاده می‌کند.

هدف پروژه ساده است: یک اشتراک از پیش تنظیم‌شده، یک پیکربندی تجمیعی Xray و یک صفحه ساده برای اتصال و قطع اتصال. در رابط اصلی برنامه خبری از انتخاب سرور یا ویرایش پروفایل نیست.

## قابلیت‌های پیاده‌سازی‌شده

- کلاینت صرفاً VPN اندروید است و حالت‌های Root و Local Proxy در مسیر اجرای آن حذف شده‌اند.
- حداقل نسخه اندروید ۷ (API 24) است و شناسه بسته `com.mhdlabs.tunnel` خواهد بود.
- هسته Xray از طریق [AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite).
- یک پروفایل اشتراک داخلی که هنگام اجرای برنامه به‌روزرسانی می‌شود.
- پردازش اشتراک JSON از نوع آرایه و انتخاب تنها آبجکت تجمیعی دارای balancer و observatory.
- اعتبارسنجی تگ خروجی‌ها، selectorها، fallback و ارجاع‌های balancer پیش از جایگزینی پیکربندی ذخیره‌شده.
- تحویل پیکربندی تجمیعی انتخاب‌شده به‌عنوان Custom Config؛ ورودی mixed/SOCKS محلی باید روی `127.0.0.1:10808` گوش کند و UDP آن فعال باشد تا HEV بتواند ترافیک VPN را به Xray تحویل بدهد. تنظیمات routing، DNS، transport، outbound و قوانین UDP عمداً بازنویسی نمی‌شوند. فقط در صورت غیرفعال‌بودن HEV، سرویس VPN ورودی TUN خود Xray را اضافه می‌کند.
- نگهداری آخرین پیکربندی معتبر روی دستگاه تا قطعی موقت اشتراک باعث از دست رفتن پیکربندی قبلی نشود. در اندروید ۱۷ به بعد ممکن است برای ارتباط داخلی HEV با ورودی loopback، مجوز شبکه محلی درخواست شود.
- ساخت دستی APKهای امضاشده از طریق GitHub Actions و بارگذاری آن‌ها به‌صورت Artifact موقت، بدون انتشار GitHub Release.

## تنظیم Secrets در GitHub

این پنج Secret را در تنظیمات Actions مخزن ثبت کن:

| نام Secret | کاربرد |
| --- | --- |
| `MHD_SUBSCRIPTION_URL` | آدرس HTTPS اشتراک که آرایه JSON برمی‌گرداند |
| `APP_KEYSTORE_BASE64` | فایل Keystore اندروید به‌شکل Base64 |
| `APP_KEYSTORE_PASSWORD` | رمز Keystore |
| `APP_KEYSTORE_ALIAS` | نام کلید امضا |
| `APP_KEY_PASSWORD` | رمز کلید امضا |

برای نصب نسخه جدید روی نسخه قبلی، باید همیشه از همان Keystore و Alias استفاده شود. تغییر کلید امضا مانع نصب نسخه جدید به‌عنوان به‌روزرسانی نسخه قبلی خواهد شد.

برای ساخت APK به مسیر **Actions → Build MHD Tunnel → Run workflow** برو.

پاسخ اشتراک باید یک آرایه JSON باشد که دقیقاً یک پیکربندی تجمیعی Xray در آن قرار دارد. این آبجکت باید آرایه غیرخالی `outbounds`، بخش `routing.balancers` و آبجکت `observatory` داشته باشد. selector و fallback هر balancer باید به تگ‌های outbound موجود اشاره کنند و مقدارهای `balancerTag` در قوانین routing نیز باید به balancer تعریف‌شده ارجاع بدهند.

## نکات امنیتی مهم

- GitHub Actions Secrets از قرارگرفتن مقادیر در سورس عمومی جلوگیری می‌کند، اما اطلاعاتی را که داخل APK نهایی قرار می‌گیرند مخفی نمی‌کند.
- مقدار `MHD_SUBSCRIPTION_URL` هنگام ساخت داخل برنامه کامپایل می‌شود. هر کسی که APK را داشته باشد می‌تواند آن را استخراج کند. اگر این URL دسترسی به اشتراک می‌دهد، آن را در اختیار تمام دریافت‌کنندگان APK قرارگرفته فرض کن.
- پیکربندی Xray دانلودشده روی دستگاه ذخیره می‌شود تا هنگام قطعی اینترنت بتوان از آخرین نسخه معتبر استفاده کرد. بنابراین اطلاعات سرورها برای مالک دستگاهی که ابزار کافی دارد قابل استخراج است.
- این مخزن عمومی است؛ Artifactهای GitHub Actions در مخزن عمومی را نباید دانلود خصوصی تلقی کرد. برای توزیع خصوصی، ابتدا باید خود مخزن Private شود.
- برای امکان به‌روزرسانی بدون حذف برنامه، Keystore ثابت لازم است. از آن نسخه پشتیبان امن نگه دار.

## ساخت و تست

سورس اندروید در پوشه `V2rayNG/` قرار دارد. Workflow ساخت، ساب‌ماژول‌های Native را دریافت می‌کند، کتابخانه HEV را می‌سازد، AAR هسته Xray را مطابق تگ ساب‌ماژول دانلود می‌کند و APKهای امضاشده Play Store را می‌سازد.

Workflow تست، تست‌های JVM و بررسی ساخت نسخه Debug را اجرا می‌کند:

- [Workflow ساخت](.github/workflows/build.yml)
- [Workflow تست](.github/workflows/test.yml)

برای پردازش اشتراک تست‌های واحد اضافه شده‌اند. موفقیت کامپایل یا تولید APK به معنی تأیید اجرای VPN روی دستگاه واقعی نیست. برای تأیید نهایی اتصال، هنوز باید روی دستگاه اندرویدی و با اشتراک معتبر و پیکربندی شبکه مجاز آزمایش شود.

## پروژه پایه و مجوز

MHD Tunnel فورکی از [2dust/v2rayNG](https://github.com/2dust/v2rayNG) است و تحت مجوز [GNU GPL نسخه ۳](LICENSE) منتشر می‌شود. اعلان‌های حق‌نشر و شرایط مجوز پروژه اصلی باید حفظ شوند.
