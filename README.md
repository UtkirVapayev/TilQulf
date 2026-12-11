# NowEnglish 🇬🇧🔒

Ingliz tilini **noldan C2 (Proficiency) darajasigacha** tez va oson o‘rgatadigan Android ilova:
ilmiy metodikalar (FSRS, faol eslash, tushunarli input, shadowing), gamifikatsiya (XP, darajalar,
nishonlar, oʻyinlar) va **majburiy kunlik intizom** — belgilangan vaqtda telefon qulflanadi va
faqat dars muvaffaqiyatli tugagach ochiladi.

Batafsil reja va metodika: [docs/REJA.md](docs/REJA.md) · IELTS 9 yo‘l xaritasi: [docs/IELTS_REJA.md](docs/IELTS_REJA.md)

## Imkoniyatlar
- 7 xil mashq: tanishish, tarjima tanlash, tinglab tanlash, yozish, bo‘sh joyni to‘ldirish (IELTS uslubi), gap tuzish, gapirish.
- FSRS oraliqli takrorlash (Anki’dagi zamonaviy algoritm), chastotali lug‘at (1086 ta so‘z/ibora, 17 mavzu, jumladan to‘liq IELTS Academic Word List, kollokatsiyalar, so‘z oilalari, A1→B1 darajalar, oʻzbekcha tarjima va misollar).
- IELTS Reading: 6 ta akademik matn, T/F/NG, Multiple Choice, Matching Headings, Sentence Completion; taymer, taxminiy band, oʻzbekcha izohlar; ixtiyoriy ravishda qulfga ulanadi.
- IELTS Listening: 6 ta boʻlim (Part 1–4), bir nechta TTS ovozi (UK/US/AU), imtihon va mashq rejimlari, qatʼiy imlo tekshiruvi, transkript; ixtiyoriy ravishda qulfga ulanadi.
- IELTS Writing va Speaking: Claude API orqali AI baholash (4/3 mezon boʻyicha band, oʻzbekcha izohlar, tuzatishlar, band 9 namunalar). Foydalanuvchi oʻz Anthropic API kalitini “Jadval” boʻlimiga kiritadi.
- Jadval: kuniga istalgancha qulf vaqti, har darsda 3–10 yangi so‘z.
- Qulf: AlarmManager + qulf ekrani ustidagi Activity + Accessibility qo‘riqchi + ixtiyoriy kiosk (Device Owner).
- Xavfsizlik: 112, avto-ochilish, PIN/favqulodda ochish, qo‘ng‘iroq paytida kechiktirish.
- Statistika: 🔥 seriya, o‘rganilgan / mustahkam / takrorlash kerak bo‘lgan so‘zlar.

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
