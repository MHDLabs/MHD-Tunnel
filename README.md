# MHD Tunnel

MHD Tunnel is a minimal Android VPN client built around Xray, a single built-in subscription, and a simple connect/disconnect interface. Its Android application is derived from v2rayNG and retains the applicable upstream license and copyright notices.

## Features

- VPN-only operation. Root and local-proxy start modes are not exposed.
- Minimum Android version: Android 7.0 (API 24).
- Application ID: `com.mhdlabs.tunnel`.
- One built-in HTTPS subscription, refreshed when the app starts.
- JSON-array parsing that selects the single aggregate Xray configuration containing balancers and observatory settings.
- Validation of outbound tags, balancer selectors, fallback tags, and routing balancer references before replacing the cached configuration.
- The selected aggregate is used as the runtime custom configuration. Its local mixed/SOCKS inbound must listen on `127.0.0.1:10808` with UDP enabled for the HEV VPN adapter.
- Existing routing, DNS, transport, outbound, and UDP rules are not intentionally rewritten. The VPN service adds its own TUN inbound only when the HEV adapter is disabled.
- The last valid configuration is cached locally so a temporary subscription outage does not erase the working configuration.

## Repository layout

The Android Gradle project lives at the repository root. Application sources and resources are in `app/`; the Gradle wrapper, build scripts, and version catalog are also at the root.

The required native/core dependencies are checked out as root-level submodules:

- `AndroidLibXrayLite`: Xray Android library source and version reference.
- `hev-socks5-tunnel`: HEV VPN adapter source.

These are build dependencies, not optional project links. The workflows use the checked-out HEV source to build native libraries and download the Xray Android AAR matching the submodule's selected release tag.

## Build with GitHub Actions

Add this repository Actions secret:

| Secret | Purpose |
| --- | --- |
| `MHD_SUBSCRIPTION_URL` | HTTPS URL returning the subscription JSON array |

No Android signing secrets are needed. Every workflow run generates a fresh random Android signing keystore and random passwords on the temporary GitHub Actions runner. All APK variants from that run share that run's key. The keystore is stored outside the checkout, is not included in the artifact, and is deleted at the end of the job.

**A new workflow run has a different signing identity.** Android cannot install its APK over a build signed by an earlier run. Uninstall the previous MHD Tunnel build before installing a newly built APK. Uninstalling also deletes the previous installation's local data and cached subscription.

The signed release workflow runs automatically on pushes to `master`. You can also start it manually from **Actions → Build MHD Tunnel (sideload) → Run workflow**. The sideload APK artifacts are temporary and are retained for seven days.

The subscription response must be a JSON array containing exactly one aggregate Xray configuration. That object must contain a non-empty `outbounds` array, `routing.balancers`, and an `observatory` object. Every balancer selector and fallback tag must resolve to an aggregate outbound; routing `balancerTag` and `outboundTag` references must resolve to declared balancers and outbounds respectively.

## Security notes

- GitHub Actions Secrets keep values out of the public repository source, but they do not make values embedded in a delivered APK secret.
- `MHD_SUBSCRIPTION_URL` is compiled into the application. Anyone who obtains the APK can inspect it and recover the URL. If the URL grants access to the subscription, treat it as exposed to APK recipients.
- The downloaded Xray configuration is stored on the device so the client can reuse the last valid configuration while offline. Server credentials inside that configuration are therefore available to a sufficiently capable device owner.
- Android 17 and newer may request the local-network permission because the HEV adapter hands VPN traffic to the loopback Xray inbound.
- This repository is public. Artifacts produced by workflows in a public repository must not be treated as private downloads. Make the repository private before relying on GitHub Actions artifacts for private distribution.
- A new random signing key is generated for every build. APKs from different workflow runs cannot update one another. The temporary keystore is not included in the uploaded artifact.

## Build and tests

Run these commands from the repository root:

```bash
./gradlew test
./gradlew assembleSideloadDebug
```

The test workflow runs JVM unit tests and sideload debug build checks. The build workflow creates signed APKs for manual installation (sideload). The subscription parser has JVM regression tests.

A successful compile or APK assembly does not prove that the VPN starts correctly on a physical Android device. The final connection flow still requires a device test with a valid subscription endpoint and an authorized network configuration.

## License and attribution

This project is distributed under GNU GPL-3.0. The repository retains the applicable upstream source notices and the in-app open-source license information. See [LICENSE](LICENSE).

---

# فارسی

**MHD Tunnel** یک کلاینت مینیمال VPN برای اندروید است که بر پایه Xray، یک اشتراک داخلی و رابط ساده اتصال و قطع اتصال ساخته شده است. بخش اندرویدی آن از کدهای v2rayNG مشتق شده و اعلان‌های حق‌نشر و مجوزهای لازم حفظ شده‌اند.

## قابلیت‌ها

- اجرای صرفاً VPN؛ حالت‌های Root و Local Proxy در رابط اجرا ارائه نمی‌شوند.
- حداقل نسخه اندروید ۷ (API 24).
- شناسه بسته: `com.mhdlabs.tunnel`.
- یک اشتراک HTTPS داخلی که هنگام اجرای برنامه به‌روزرسانی می‌شود.
- پردازش اشتراک JSON از نوع آرایه و انتخاب تنها پیکربندی تجمیعی Xray دارای balancer و observatory.
- اعتبارسنجی تگ خروجی‌ها، selectorها، fallback و ارجاع‌های balancer پیش از جایگزینی پیکربندی ذخیره‌شده.
- پیکربندی تجمیعی انتخاب‌شده به‌عنوان Custom Config اجرا می‌شود. ورودی mixed/SOCKS محلی باید روی `127.0.0.1:10808` گوش کند و UDP آن فعال باشد تا HEV ترافیک VPN را به Xray تحویل بدهد.
- تنظیمات routing، DNS، transport، outbound و قوانین UDP عمداً بازنویسی نمی‌شوند. سرویس VPN فقط در صورت غیرفعال‌بودن HEV ورودی TUN خود Xray را اضافه می‌کند.
- آخرین پیکربندی معتبر روی دستگاه ذخیره می‌شود تا قطعی موقت اشتراک باعث از دست رفتن پیکربندی قبلی نشود.

## ساختار مخزن

پروژه Gradle اندروید اکنون مستقیماً در ریشه مخزن قرار دارد. سورس و منابع برنامه در `app/` هستند و فایل‌های Gradle، Wrapper و Version Catalog نیز در ریشه‌اند.

وابستگی‌های ضروری Core و Native به‌صورت ساب‌ماژول در ریشه قرار دارند:

- `AndroidLibXrayLite`: سورس و مرجع نسخه کتابخانه اندرویدی Xray.
- `hev-socks5-tunnel`: سورس مبدل VPN مبتنی بر HEV.

این دو مورد وابستگی‌های ضروری فرایند ساخت‌اند، نه ارجاع‌های تزئینی. Workflow سورس HEV را برای ساخت کتابخانه‌های Native استفاده می‌کند و AAR اندرویدی Xray را مطابق تگ انتخاب‌شده در ساب‌ماژول دریافت می‌کند.

## ساخت APK با GitHub Actions

فقط این Secret را در تنظیمات Actions مخزن ثبت کن:

| نام Secret | کاربرد |
| --- | --- |
| `MHD_SUBSCRIPTION_URL` | آدرس HTTPS اشتراک که آرایه JSON برمی‌گرداند |

برای امضای اندروید هیچ Secret یا کلید دائمی لازم نیست. در هر اجرای Workflow یک Keystore تصادفی با رمزهای تصادفی روی Runner موقت GitHub Actions ساخته می‌شود. تمام APKهای همان اجرا از همان کلید استفاده می‌کنند. Keystore خارج از پوشه سورس نگهداری می‌شود، داخل Artifact قرار نمی‌گیرد و در پایان Job حذف می‌شود.

**هر اجرای جدید Workflow شناسه امضای متفاوتی دارد.** اندروید APK اجرای جدید را روی نسخه‌ای که در اجرای قبلی ساخته شده نصب نمی‌کند. پیش از نصب APK جدید، نسخه قبلی MHD Tunnel را حذف کن. با حذف برنامه، داده‌های محلی و اشتراک ذخیره‌شده قبلی نیز پاک می‌شوند.

ساخت نسخه Release به‌صورت خودکار با هر Push به شاخه `master` اجرا می‌شود. همچنین می‌توانی آن را از مسیر **Actions → Build MHD Tunnel (sideload) → Run workflow** دستی اجرا کنی. Artifactها موقت‌اند و به مدت هفت روز نگهداری می‌شوند.

پاسخ اشتراک باید یک آرایه JSON باشد که دقیقاً یک پیکربندی تجمیعی Xray در آن قرار دارد. این آبجکت باید آرایه غیرخالی `outbounds`، بخش `routing.balancers` و آبجکت `observatory` داشته باشد. تمام selectorها و fallbackهای هر balancer باید به outbound موجود برسند؛ ارجاع‌های `balancerTag` و `outboundTag` در قوانین routing نیز باید به balancer و outbound تعریف‌شده اشاره کنند.

## نکات امنیتی

- GitHub Actions Secrets از قرارگرفتن مقادیر در سورس عمومی جلوگیری می‌کند، اما اطلاعاتی را که داخل APK نهایی قرار می‌گیرند مخفی نمی‌کند.
- مقدار `MHD_SUBSCRIPTION_URL` هنگام ساخت داخل برنامه کامپایل می‌شود. هر کسی که APK را داشته باشد می‌تواند آن را استخراج کند. اگر این URL دسترسی به اشتراک می‌دهد، آن را در اختیار تمام دریافت‌کنندگان APK قرارگرفته فرض کن.
- پیکربندی Xray دانلودشده روی دستگاه ذخیره می‌شود تا هنگام قطعی اینترنت بتوان از آخرین نسخه معتبر استفاده کرد. بنابراین اطلاعات سرورها برای مالک دستگاهی که ابزار کافی دارد قابل استخراج است.
- در اندروید ۱۷ و جدیدتر ممکن است برای ارتباط داخلی HEV با ورودی loopback، مجوز شبکه محلی درخواست شود.
- این مخزن عمومی است؛ Artifactهای GitHub Actions در مخزن عمومی را نباید دانلود خصوصی تلقی کرد. برای توزیع خصوصی، ابتدا باید خود مخزن Private شود.
- برای هر Build کلید امضای تصادفی جدید تولید می‌شود؛ بنابراین APKهای اجراهای مختلف قابلیت به‌روزرسانی یکدیگر را ندارند. Keystore موقت نیز داخل Artifact قرار نمی‌گیرد.

## ساخت و تست

دستورها را از ریشه مخزن اجرا کن:

```bash
./gradlew test
./gradlew assembleSideloadDebug
```

Workflow تست، تست‌های واحد JVM و ساخت نسخه Debug برای نصب دستی را اجرا می‌کند. Workflow ساخت نیز APKهای امضاشده برای نصب دستی (sideload) می‌سازد. برای پردازش اشتراک، تست‌های واحد وجود دارد.

موفقیت کامپایل یا تولید APK به معنی تأیید اجرای VPN روی دستگاه واقعی نیست. برای تأیید نهایی اتصال، هنوز باید روی دستگاه اندرویدی و با اشتراک معتبر و پیکربندی شبکه مجاز آزمایش شود.

## مجوز و انتساب

این پروژه تحت مجوز GNU GPL نسخه ۳ منتشر می‌شود. اعلان‌های حق‌نشر مرتبط با کدهای بالادستی و اطلاعات مجوز کتابخانه‌های متن‌باز داخل برنامه حفظ شده‌اند. فایل [LICENSE](LICENSE) را ببین.
