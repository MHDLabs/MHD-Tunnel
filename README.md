# MHD Tunnel

A focused Android VPN client project based on [v2rayNG](https://github.com/2dust/v2rayNG) and powered by [Xray-core](https://github.com/XTLS/Xray-core).

MHD Tunnel is an early-stage fork. The long-term goal is a minimal, straightforward Android client with a simple connection experience and a centrally managed Xray configuration. Those project-specific features are not all implemented yet.

## Project status

- Base application: v2rayNG
- Core: Xray
- Android source: `V2rayNG/`
- Native dependencies: Git submodules
- Build system: Gradle
- License: GNU GPL-3.0

This repository is under active cleanup and adaptation. Do not treat the current fork as a production-ready MHD Tunnel release.

## Build

The Android project is located in `V2rayNG/`. A clean build also requires the native submodules and generated native libraries used by the upstream build process.

The GitHub Actions workflows are currently the reference for the repository's build and test setup. See:

- [Build workflow](.github/workflows/build.yml)
- [Test workflow](.github/workflows/test.yml)

## Upstream

MHD Tunnel is derived from [2dust/v2rayNG](https://github.com/2dust/v2rayNG). The upstream project and its contributors deserve credit for the application code this fork builds upon.

## License

This project is distributed under the [GNU General Public License v3.0](LICENSE). Keep the license and applicable upstream copyright notices when modifying or redistributing this fork.

---

# فارسی

**MHD Tunnel** یک پروژه کلاینت VPN اندرویدی بر پایه [v2rayNG](https://github.com/2dust/v2rayNG) و با استفاده از [Xray-core](https://github.com/XTLS/Xray-core) است.

هدف این فورک، ساخت یک کلاینت ساده و سبک اندرویدی با تجربه اتصال آسان و پیکربندی متمرکز Xray است. پروژه هنوز در مرحله پاکسازی و آماده‌سازی قرار دارد و تمام قابلیت‌های اختصاصی MHD Tunnel پیاده‌سازی نشده‌اند.

## وضعیت پروژه

- برنامه پایه: v2rayNG
- هسته: Xray
- سورس اندروید: پوشه `V2rayNG/`
- وابستگی‌های Native: ساب‌ماژول‌های Git
- سیستم ساخت: Gradle
- مجوز: GNU GPL-3.0

نسخه فعلی را محصول نهایی یا آماده استفاده روزمره در محیط عملیاتی در نظر نگیرید.

## ساخت و تست

پروژه اندروید داخل پوشه `V2rayNG/` قرار دارد. برای ساخت کامل، ساب‌ماژول‌های Native و کتابخانه‌های تولیدشده موردنیاز فرایند ساخت نیز باید آماده باشند.

در حال حاضر، گردش‌کارهای GitHub Actions مرجع تنظیمات ساخت و تست هستند:

- [فرایند ساخت](.github/workflows/build.yml)
- [فرایند تست](.github/workflows/test.yml)

## پروژه پایه

این پروژه از [2dust/v2rayNG](https://github.com/2dust/v2rayNG) منشعب شده است. اعتبار و حقوق توسعه‌دهندگان پروژه اصلی محفوظ است.

## مجوز

این پروژه تحت مجوز [GNU GPL نسخه ۳](LICENSE) منتشر می‌شود. هنگام تغییر یا بازتوزیع فورک، مجوز و اعلان‌های حق‌نشر معتبر پروژه اصلی را حفظ کنید.
