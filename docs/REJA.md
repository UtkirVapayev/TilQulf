# TilQulf — loyiha rejasi

## 1. Gʻoya
Belgilangan vaqtda telefon **qulflanadi** va ingliz tili darsi ochiladi. Dars to‘liq va
to‘g‘ri bajarilgandagina telefon ochiladi. Intizom ilovaning o‘zida — “keyinroq” degan bahona yo‘q.

## 2. Metodika (ilmiy asoslangan usullar)
| Usul | Qanday qoʻllanadi | Nega samarali |
|---|---|---|
| Chastotali lugʻat | Eng ko‘p ishlatiladigan ~2000 so‘z/ibora birinchi o‘rgatiladi | 2000 so‘z oddiy matnlarning ~80% ini qoplaydi |
| Oraliqli takrorlash (SRS, SM-2) | Har so‘z unutilish arafasida qaytariladi (1 → 6 → 15 → … kun) | Ebbinghaus unutish egri chizig‘iga qarshi |
| Faol eslash (active recall) | Tanlash → tinglash → yozish → gap tuzish → gapirish | Eslab chiqarish xotirani o‘qishdan ko‘ra kuchliroq mustahkamlaydi |
| Interleaving + pogʻonali tartib | So‘zlar va mashq turlari aralash, kengayib boruvchi oraliqlarda | Chalg‘itmasdan farqlashni o‘rgatadi |
| Kontekst (chunks) | Har so‘z tayyor gap ichida | So‘z alohida emas, ishlatilishi bilan o‘rganiladi |
| Shadowing + nutqni tanish | TTS talaffuzi → foydalanuvchi takrorlaydi → tekshiriladi | Talaffuz va gapirish ko‘nikmasi |
| Mastery learning | Xato mashq qayta navbatga qo‘yiladi, hammasi to‘g‘ri bo‘lmaguncha dars tugamaydi | Har dars yakunida 100% o‘zlashtirish |
| Odat (habit) + seriya | Kunlik qat’iy jadval, 🔥 streak | Barqarorlik — tez o‘rganishning asosi |

## 3. Arxitektura
```
core/   — sof Kotlin mantiq (testlangan): Word, SM-2, LessonPlanner, LessonSession, TextMatch, TimeUtil
data/   — WordRepository (assets/words.tsv + progress), AppSettings, Stats
lock/   — AlarmScheduler, AlarmReceiver, BootReceiver, LockManager, LockGuardService, AdminReceiver
speech/ — Speaker (TTS), SpeechListener (SpeechRecognizer, ilova ichida)
ui/     — MainActivity (Bosh sahifa / Jadval / Ruxsatlar / Mashq), LockActivity, LessonScreen
```

### Qulf qanday ishlaydi (3 qatlam)
1. **AlarmManager** (aniq vaqt) → `AlarmReceiver` → `LockManager.lock()` → `LockActivity` (qulf ekrani ustida ham ochiladi) + toʻliq ekranli bildirishnoma.
2. **LockGuardService** (Accessibility): qulf paytida boshqa ilovaga (Home, Recents, Sozlamalar) o‘tilsa — darhol darsga qaytaradi. Telefon/112 ruxsat etilgan.
3. **Device Owner / Lock Task** (ixtiyoriy, eng qat’iy): haqiqiy kiosk rejimi — tizim tugmalari ishlamaydi.

### Xavfsizlik
- 📞 112 tugmasi doim mavjud, telefon ilovasi bloklanmaydi.
- Maksimal qulf vaqti (standart 60 daqiqa) — keyin avtomatik ochiladi.
- Favqulodda ochish: PIN (ota-ona nazorati) yoki PINsiz kuniga 1 marta.
- Qo‘ng‘iroq paytida qulf 5 daqiqaga kechiktiriladi.
- Qayta yuklashdan keyin qulf holati saqlanadi.

## 4. Bosqichlar
- [x] **1-bosqich (MVP)**: yadro mantiq + testlar, 130 ta so‘z/ibora, 6 xil mashq, qulf mexanizmi, jadval, ruxsatlar, statistika, CI.
- [x] **2-bosqich (qisman)**: lug‘at 489 ta so‘zga kengaytirildi, 14 mavzu va CEFR darajalari (A1→B1), mavzu tanlash, oson→qiyin tartib.
- [ ] **2b**: lug‘atni 2000+ so‘zga yetkazish; Room bazasi.
- [ ] **3-bosqich**: FSRS algoritmi (SM-2 dan ~20–30% samaraliroq), adaptiv qiyinlik, haftalik jadval (kunlar bo‘yicha).
- [ ] **4-bosqich**: grammatika mini-darslari, qisqa audio-hikoyalar (comprehensible input), dialog-mashqlar.
- [ ] **5-bosqich**: AI suhbatdosh (gapirish amaliyoti, xatolarni tushuntirish), talaffuz baholash.
- [ ] **6-bosqich**: ota-ona paneli, bulutli sinxronlash, Play Market’ga chiqarish (siyosatga moslash).

## IELTS maqsadi
Asosiy maqsad — IELTS 9.0. Batafsil yo‘l xaritasi: [IELTS_REJA.md](IELTS_REJA.md).

## 5. Muhim cheklovlar
- Android oddiy ilovaga telefonni **to‘liq** qulflashga ruxsat bermaydi; eng kuchli variant — Device Owner rejimi.
- Google Play Accessibility API va `USE_EXACT_ALARM` dan foydalanishni qat’iy tekshiradi — Play’ga chiqarishda
  ilovani “ota-ona nazorati / raqamli farovonlik” sifatida tavsiflash va deklaratsiya to‘ldirish kerak bo‘ladi.
