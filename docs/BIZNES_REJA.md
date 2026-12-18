# NowEnglish — biznes reja (daromadga chiqishgacha)

> Holat: 2026-yil dekabr, ilova versiyasi 0.29.x. Barcha raqamlar **faraz**: ular sinov bosqichidagi
> haqiqiy koʻrsatkichlar bilan almashtirilishi kerak. Huquqiy va soliq masalalarini mutaxassis bilan tasdiqlang.

## 1. Qisqacha

**NowEnglish** — oʻzbek tilida tushuntiradigan, 0 dan C2 gacha ingliz tilini oʻrgatadigan Android ilova.
Asosiy farqi — **intizom mexanizmi**: belgilangan vaqtda telefon qulflanadi va dars bajarilgachgina ochiladi.

- **Muammo:** odamlar ingliz tilini oʻrganmoqchi, lekin muntazam shugʻullanmaydi; telefon vaqtni yeydi.
  Ota-onalar bolasining telefonda oʻtkazgan vaqtidan norozi.
- **Yechim:** telefonga sarflanadigan vaqtni oʻqishga aylantirish — har kuni 2–4 marta 5–10 daqiqalik dars.
- **Kimga:** ota-onalar (bolalar uchun), oʻquv markazlari, oʻzini intizomga solmoqchi talaba va kattalar.
- **Daromad:** Premium obuna + oilaviy tarif + oʻquv markazlariga litsenziya.
- **Maqsad (faraz):** 12 oyda oyiga ~35 mln soʻm, 24 oyda ~150 mln soʻm takroriy daromad (5-boʻlim).

## 2. Mahsulot: hozir nima bor

| Yoʻnalish | Holat |
|---|---|
| Kurs 0 → C2 (lugʻat, grammatika, oraliqli takrorlash FSRS) | ✅ |
| Qulf: jadval, cheksiz rejim, PIN, favqulodda ochish, ekranni mahkamlash | ✅ |
| Qulfda qoʻshimcha: hikoya, talaffuz, shadowing, diktant, mini oʻyin | ✅ |
| Gamifikatsiya: XP, daraja, nishonlar, seriya + seriya himoyasi, kunlik vazifalar | ✅ |
| Diagnostika va haftalik hisobot | ✅ |
| Bosh ekran vidjeti (soat soʻzi) | ✅ |
| Internetsiz ishlaydi, maʼlumot faqat telefonda | ✅ (afzallik ham, cheklov ham) |
| Profil, bulutda saqlash, ota-ona paneli, toʻlov | ❌ — 4-boʻlimda |
| IELTS (Reading/Listening/Writing/Speaking, AI baholash) | 🗄️ `arxiv/ielts` shoxchasida — alohida loyiha uchun |

## 3. Bozor va raqobat

**Bozor:** Oʻzbekistonda yoshlar ulushi katta, ingliz tiliga talab yuqori (oʻqish, ish, xorijga chiqish),
oʻquv markazlari koʻp. Aniq bozor hajmini (smartfon egalari, til oʻrganuvchilar soni) sinov oldidan
rasmiy statistika va soʻrovnoma bilan aniqlash kerak.

**Raqobatchilar va ulardan farqimiz:**

| Raqobatchi turi | Kuchli tomoni | Bizning farqimiz |
|---|---|---|
| Global ilovalar (Duolingo, Babbel, Busuu, Memrise) | Brend, sifat, oʻyin elementlari | Oʻzbekcha tushuntirish; telefon qulfi; mahalliy narx |
| Lugʻat/qulf ekrani ilovalari (WordBit va shunga oʻxshashlar) | Har ochishda bitta soʻz | Biz toʻliq kurs beramiz, faqat soʻz emas |
| Fokus/bloklash ilovalari (Forest, Opal turidagi) | Diqqatni boshqarish | Biz bloklash vaqtini oʻqishga aylantiramiz |
| Oʻquv markazlari | Jonli oʻqituvchi | Biz ularning raqibi emas, **hamkori**: uydagi mashqni taʼminlaymiz |
| Telegram kanallar/botlar | Bepul, ommabop | Tizimli kurs, takrorlash, nazorat |

**Raqobatdan himoya:** qulf + kurs + oʻzbek tili + ota-ona/markaz nazorati birikmasi.
Har biri alohida koʻchirilishi mumkin, birgalikda — qiyinroq.

## 4. Yoʻl xaritasi (bosqichlar)

### 0-bosqich. Sinov (hozir → 1-oy)
- 20–50 ta real foydalanuvchi: tanishlar, 1–2 ta oʻquv markazi guruhi, 5–10 ta oila.
- Oʻlchanadi: 1-kun, 7-kun, 30-kun qaytish; kunlik darslar soni; qulfni favqulodda ochish chastotasi;
  foydalanuvchilar fikri (qisqa soʻrovnoma + 10 ta intervyu).
- **Oʻtish sharti:** 7-kun qaytish ≥ 35%, 30-kun ≥ 15% (faraz — sinovdan keyin qayta koʻriladi).

### 1-bosqich. Asos (2–3-oy)
- **Google Play'ga mos qulf.** Ikki rejim:
  1) “Ekranni mahkamlash” (Android'ning ochiq funksiyasi, maxsus ruxsatsiz) — Play versiyasida asosiy;
  2) Maxsus imkoniyatlar xizmati — Play Console'da deklaratsiya, ilovada aniq oshkor qilish va rozilik bilan.
     Google rad etsa — faqat 1-rejim qoladi.
- **Profil va bulutda saqlash** (Firebase: Google orqali kirish, Firestore) — telefon almashsa progress yoʻqolmaydi.
- Maxfiylik siyosati, maʼlumotni oʻchirish imkoniyati, Play Console “Data safety” boʻlimi.
- Ilovaning ochiq testi (Play: internal → closed testing).

### 2-bosqich. Daromad (3–5-oy)
- **Premium** (Google Play Billing obunasi). Bepul versiya foydali boʻlib qoladi.
- **Oilaviy tarif + ota-ona paneli:** ota-ona telefonidan qulf vaqti, PIN, haftalik hisobot (Telegram bot orqali ham).
- **Oʻquv markazi paneli (veb):** guruh, oʻquvchi faolligi, uy vazifasi (qulfga biriktiriladi). Toʻlov — shartnoma, Payme/Click.

### 3-bosqich. Oʻsish (6–12-oy)
- Haftalik ligalar va doʻst bilan duel (server tekshiruvi bilan — aldashga qarshi).
- “Mening soʻzlarim” (oʻz kartochkalarini qoʻshish), maktab dasturiga mos boʻlimlar.
- Referal: doʻstini taklif qilsa — 1 hafta Premium.
- iOS versiyasi faqat Android'da isbotlangandan keyin (iOS'da telefonni qulflash imkoniyatlari ancha cheklangan).

### 4-bosqich. Kengayish (12–24-oy)
- Qoʻshni bozorlar: qozoq, qirgʻiz, tojik, rus tilidagi interfeys.
- IELTS alohida mahsulot sifatida (`arxiv/ielts` asosida) — Premium+ yoki alohida ilova.
- B2B: maktablar, kollejlar, xususiy universitetlar.

## 5. Daromad modeli va hisob (faraz)

### Narxlar (sinov bilan aniqlanadi)

| Tarif | Narx (taxminan) | Nima beradi |
|---|---|---|
| Bepul | 0 | Kurs, qulf, oʻyinlar (cheklangan qoʻshimcha mashqlar) |
| Premium | 29 000 soʻm/oy yoki 249 000 soʻm/yil | Barcha mashqlar, batafsil hisobot, bulut, reklama yoʻq |
| Oilaviy | 49 000 soʻm/oy | 4 tagacha bola + ota-ona paneli |
| Oʻquv markazi | 10 000–15 000 soʻm/oʻquvchi/oy | Oʻqituvchi paneli, uy vazifasi, guruh hisobotlari |

### Ssenariy (12-oy oxiri)

| Koʻrsatkich | Faraz | Natija |
|---|---|---|
| Faol foydalanuvchilar (oylik) | 8 000 | — |
| Pullik obunachilar | 4% → 320 | 320 × 29 000 ≈ **9,3 mln** |
| Oilaviy | 80 oila | 80 × 49 000 ≈ **3,9 mln** |
| Oʻquv markazlari | 15 markaz × 100 oʻquvchi | 1 500 × 12 000 ≈ **18 mln** |
| Google komissiyasi (obunalar, 15%) | — | −2 mln |
| **Jami oylik (taxminan)** | | **~29–35 mln soʻm** |

24-oy ssenariysi: 30 000 faol foydalanuvchi, 5% pullik, 60 ta markaz → **~120–150 mln soʻm/oy**.

**Eng kuchli richag — oʻquv markazlari:** bitta kelishuv yuzlab foydalanuvchi olib keladi, mijozni jalb qilish narxi past.

### Xarajatlar (oylik, taxminan)

| Modda | 0–6 oy | 6–12 oy |
|---|---|---|
| Server (Firebase) | 0 (bepul tarif) | 0,5–2 mln |
| Marketing (Telegram, Instagram, blogerlar) | 2–5 mln | 8–15 mln |
| Kontent (metodist, ovoz yozish) | 0–3 mln | 5–8 mln |
| Jamoa (1–2 kishi qisman) | oʻz kuchi | 15–30 mln |
| Google Play dasturchi akkaunti | $25 bir marta | — |

**Zararsizlik nuqtasi (faraz):** 9–12-oy, agar markazlar bilan kamida 10 ta shartnoma boʻlsa.

## 6. Marketing va sotuv

1. **Ota-onalar:** “Farzandingiz telefonni faqat ingliz tilidan dars qilgach ochadi” — 15–30 soniyalik video
   (Instagram Reels, TikTok, Telegram). Ota-onalar guruhlari, maktab chatlari.
2. **Oʻquv markazlari:** 1 oy bepul pilot → natija hisoboti (oʻquvchilar uyda necha daqiqa shugʻullandi) → shartnoma.
   Har bir markaz — reklama kanali (oʻquvchilar ota-onasiga tavsiya qiladi).
3. **Talaba/kattalar:** Telegram kanal: kunlik soʻz, mini test, ilovaga havola; blogerlar bilan hamkorlik.
4. **Ilova ichida:** seriya va vazifalar, doʻstni taklif qilish, haftalik hisobotni ulashish.
5. **Play Store optimallashtirish:** oʻzbekcha tavsif, skrinshotlar, “ingliz tili”, “qulf”, “ota-ona nazorati” kalit soʻzlari.

## 7. Huquqiy va texnik xavflar

| Xavf | Ehtimol | Choralar |
|---|---|---|
| **Google Play** Maxsus imkoniyatlar (Accessibility) yoki qurilma administratori ruxsatini rad etadi | Yuqori | Play versiyasida “ekranni mahkamlash” rejimi; Accessibility — deklaratsiya va oshkor qilish bilan, ixtiyoriy |
| Android dasturchi tasdigʻi (2027-yilda butun dunyoda kutilmoqda) | Oʻrta | Play Console'da dasturchi sifatida tasdiqdan oʻtish |
| Play Protect ogohlantirishlari (APK orqali tarqatishda) | Oʻrta | Play orqali tarqatish; doimiy imzo kaliti (bor) |
| Foydalanuvchi qulfdan bezib, ilovani oʻchiradi | Oʻrta | Yumshoq sozlamalar, qulf vaqtini foydalanuvchi tanlaydi, favqulodda ochish |
| Bolalar maʼlumoti (ota-ona paneli) | Oʻrta | Minimal maʼlumot, ota-ona roziligi, Google'ning bolalar ilovalari talablari |
| Oʻxshash ilova chiqishi | Oʻrta | Markazlar bilan shartnomalar, oʻzbekcha kontent sifati, tezkor rivojlanish |
| Toʻlov: Google Play Billing va mahalliy toʻlov tizimlari | Past–oʻrta | Play obunalari + B2B uchun Payme/Click shartnoma; Play Console'da toʻlov profili holatini tekshirish |

Maʼlumot uchun: Google hujjatlariga koʻra Oʻzbekiston Play Console'da sotuvchi (merchant) sifatida roʻyxatdan
oʻtishni qoʻllab-quvvatlaydi, toʻlovlar USD da bank oʻtkazmasi bilan. Buni oʻz Play Console'ingizda tasdiqlang.
IT Park rezidentligi soliq imtiyozlari beradi, lekin 2026-yil dekabrdagi oʻzgarishlarga koʻra Toshkentdagi
kompaniyalar uchun shartlar (eksport) kuchaygan — yuridik maslahatchi bilan aniqlang.

## 8. Asosiy koʻrsatkichlar (KPI)

| Koʻrsatkich | Maqsad (faraz) |
|---|---|
| 7-kun qaytish | ≥ 35% |
| 30-kun qaytish | ≥ 15% |
| Kunlik faol / oylik faol | ≥ 30% |
| Bir foydalanuvchiga kunlik darslar | ≥ 2 |
| Bepuldan pullikka oʻtish | 3–5% |
| Oylik obunadan chiqib ketish | ≤ 8% |
| Markaz pilotidan shartnomaga oʻtish | ≥ 40% |
| Foydalanuvchini jalb qilish narxi | ≤ 5 000 soʻm |

## 9. Jamoa

- **Hozir:** asoschi (mahsulot, sotuv) + AI yordamida dasturlash.
- **6-oygacha:** metodist (yarim stavka) — kontent sifati va C1–C2 materiallari; SMM (yarim stavka).
- **12-oygacha:** backend dasturchi, markazlar bilan ishlovchi sotuv menejeri.

## 10. Keyingi 30 kun — aniq vazifalar

1. 20–50 kishilik sinov guruhini yigʻish (2 ta markaz, 10 ta oila, 10–20 ta talaba).
2. Har hafta: koʻrsatkichlarni yozib borish (8-boʻlim), 5 ta intervyu.
3. Google Play dasturchi akkauntini ochish ($25) va dasturchi tasdigʻidan oʻtish.
4. Maxfiylik siyosati sahifasini tayyorlash.
5. Firebase loyihasini ochish → profil va bulutda saqlash (1-bosqich).
6. 1 ta oʻquv markazi bilan pilot shartnoma (bepul, 1 oy) va natija hisoboti shabloni.
7. 3 ta qisqa reklama videosini tayyorlash va sinab koʻrish (qaysi xabar yaxshi ishlaydi).

## Manbalar

- Google Play: [Merchant registration countries](https://support.google.com/googleplay/android-developer/answer/9306917),
  [wire transfer payouts](https://support.google.com/googleplay/android-developer/answer/2700656)
- Google Play: [AccessibilityService API policy](https://support.google.com/googleplay/android-developer/answer/10964491)
- Android: [Lock task mode / screen pinning](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode),
  [Pin & unpin screens](https://support.google.com/android/answer/9455138)
- Android: [Developer verification](https://support.google.com/android-developer-console/answer/16561738)
- IT Park: [soliq imtiyozlari](https://outsource.gov.uz/en/media/tax-incentives-for-startups-and-foreign-investors-in-uzbekistans-it-sector),
  [2026-yil dekabr oʻzgarishlari (kun.uz)](https://kun.uz/en/news/2026/12/04/it-park-residents-to-receive-full-tax-exemptions-for-opening-businesses-in-remote-areas-63470)
- Raqobatchilar va odatlar: [Duolingo — seriya qanday odat yaratadi](https://blog.duolingo.com/how-duolingo-streak-builds-habit),
  [WordBit (Play)](https://play.google.com/store/apps/details?id=net.wordbit.enth)
