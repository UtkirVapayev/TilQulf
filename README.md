# NowEnglish 🇬🇧🔒

Ingliz tilini **noldan C2 (Proficiency) darajasigacha** oʻzbek tilida oʻrgatadigan Android ilova:
ilmiy metodikalar (FSRS, faol eslash, tushunarli input, shadowing), gamifikatsiya (XP, darajalar,
nishonlar, seriya, kunlik vazifalar, oʻyinlar) va **majburiy kunlik intizom** — belgilangan vaqtda telefon qulflanadi va
faqat dars muvaffaqiyatli tugagach ochiladi.

Reja va metodika: [docs/REJA.md](docs/REJA.md) · Biznes reja: [docs/BIZNES_REJA.md](docs/BIZNES_REJA.md)

IELTS boʻlimi (Reading, Listening, Writing, Speaking, AI baholash) alohida loyiha uchun
[`arxiv/ielts`](../../tree/arxiv/ielts) shoxchasida saqlangan.

## Imkoniyatlar
- Kurs xaritasi 0 → C2: ~5000 soʻz/ibora (CEFR darajalari boʻyicha: A1 ~730, A2 ~830, B1 ~1090, B2 ~1060, C1 ~760, C2 ~470), 77 grammatika mavzusi, oʻzbekcha tushuntirish va misollar.
- 7 xil mashq: tanishish, tarjima tanlash, tinglab tanlash, yozish, boʻsh joyni toʻldirish, gap tuzish, gapirish.
- FSRS oraliqli takrorlash, darajani aniqlash testi, diagnostika va haftalik hisobot.
- Hikoyalar (A1 → B2), talaffuz (minimal juftlar, shadowing, diktant), mini oʻyinlar.
- Gamifikatsiya: XP, darajalar, nishonlar, 🔥 seriya va 🧊 seriya himoyasi, 📋 kunlik vazifalar.
- Bosh ekran vidjeti: “soat soʻzi” (avval takrorlash kerak boʻlgan soʻzlar).
- Qulf: jadval, cheksiz rejim, qoʻshimcha bosqichlar (hikoya, talaffuz, shadowing, diktant, mini oʻyin),
  📌 ekranni mahkamlash (Android funksiyasi), Accessibility qoʻriqchi, ixtiyoriy kiosk (Device Owner).
- Xavfsizlik: 112, avto-ochilish, PIN/favqulodda ochish.
- Internet talab qilmaydi: barcha maʼlumot faqat telefonda.

## Yigʻish
**Tayyor APK (eng oson):** [Releases](../../releases/latest) sahifasidan `NowEnglish.apk` ni yuklab oling
(toʻgʻridan-toʻgʻri havola: `releases/latest/download/NowEnglish.apk`). Har bir yangi versiya oldingisi ustidan oʻrnatiladi.

**Imzo kaliti:** CI release APK'ni doimiy kalit bilan imzolaydi. Kalit repo'da emas, GitHub Secrets'da turadi:
`SIGNING_KEYSTORE_BASE64` (PKCS12 fayl, base64) va `SIGNING_PASSWORD` (alias: `nowenglish`).
Secrets boʻlmasa APK sinov kaliti bilan imzolanadi va Release yaratilmaydi.

**Lokal:**
```bash
./gradlew testDebugUnitTest assembleRelease
# APK: app/build/outputs/apk/release/NowEnglish.apk
```

## Telefonda sozlash
1. APK’ni o‘rnating, ilovani oching → **Ruxsatlar** bo‘limi.
2. ⚠️ belgili hamma ruxsatlarni yoqing. Android 13+ da “Maxsus imkoniyatlar” bloklansa:
   *Sozlamalar → Ilovalar → NowEnglish → ⋮ → “Cheklangan sozlamalarga ruxsat berish”*.
3. **Jadval** bo‘limida vaqtlarni qo‘shing va “Avtomatik qulf”ni yoqing.
4. “🔒 Qulfni hozir sinab ko‘rish” bilan tekshiring.

### Eng qat’iy rejim (ixtiyoriy)
Telefonda hech qanday Google akkaunt qo‘shilmagan holatda (yoki zavod sozlamalaridan keyin):
```bash
adb shell dpm set-device-owner uz.tilqulf.app/.lock.AdminReceiver
```
Bekor qilish: ilova ichidan Device Owner’ni olib tashlash yoki zavod sozlamalariga qaytarish.

## Lug‘atni kengaytirish
`app/src/main/assets/words.tsv` — har qator: `inglizcha|o‘zbekcha|inglizcha misol|o‘zbekcha misol|daraja|mavzu|so‘z oilasi` (masalan `B2|ielts|analysis (n), analytical (adj)`).
Qatorlar chastota bo‘yicha tartiblangan: yuqoridagilar birinchi o‘rgatiladi.

## Lugʻat manbalari
Soʻzlarning CEFR darajalari quyidagi ochiq roʻyxatlar asosida belgilangan (tarjima va misollar — NowEnglish jamoasiniki):
- **CEFR-J Vocabulary Profile 1.5** — © Tono Laboratory, Tokyo University of Foreign Studies (TUFS). Tijoriy foydalanish ham bepul, manbani koʻrsatish sharti bilan.
- **Octanove Vocabulary Profile C1/C2 1.0** — © Octanove Labs, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
- Soʻzlarni tartiblash uchun yordamchi sifatida: hermitdave/FrequencyWords (OpenSubtitles chastota roʻyxati).
