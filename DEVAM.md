# Devam notları (son güncelleme: 1 Aralık 2026, H1-H12 yapıldı)

Yeni sohbette Claude'a şunu yaz:
"haber-bulteni projesine devam ediyoruz, DEVAM.md dosyasını oku. Sıradaki işlerden başla."

Kullanıcı tercihleri: her şey Türkçe yazılsın (wrap_up kutusu dahil); emoji ve uzun tire yok; DeepSeek'e ek para vermek
istemiyor (günlük bülten Claude Pro aboneliğiyle); yerel testleri ve ücretli API çalıştırmalarını kullanıcı demeden başlatma.
Büyük bir karar gerektiren işte önce sor ("önce karar verelim sonra yap dicem" dediği oldu).

## Genel yapı
- Depo (public): https://github.com/marjinalbaykus/haber-bulteni , yerel: `C:\Users\gokbe\Documents\compare\haber-bulteni`
- Site: https://marjinalbaykus.github.io/haber-bulteni/ (GitHub Pages, `/docs`). Uygulama için JSON:
  `/api/index.json` (tüm bültenler ve araştırmalar), `/api/b/<tarih>.json`, `/api/r/<id>.json`, `/api/topics.json`.
- Python paketi `bulten/`: `daily.py` (DeepSeek ile tek seferde bülten), `staged.py` (Claude rutini için adımlı, API'siz),
  `sources.py` (Google News, Bing, RSS, Hacker News, Hugging Face), `topics.py` (uygulamadan konu değişikliği),
  `research.py` (araştırma), `render.py` (site + api), `markets.py`. Yerelde çalıştırmak için `.venv\Scripts\python.exe`.

## Bülten nasıl hazırlanıyor
- **Her akşam 21:00 TR:** Claude bulut rutini "Günlük bülten (Sonnet)" (`trig_01F4ckY2JzmUQUwEMrvdLyV4`, cron `0 18 * * *`),
  https://claude.ai/code/routines/trig_01F4ckY2JzmUQUwEMrvdLyV4 . Akış: `python3 -m bulten staged prep --variant sonnet`
  -> paket başına bir Sonnet alt ajan -> `staged next` -> `data/bulletins/<tarih>.json` + `data/history.json` push.
  25 Kasım'da 08:30'dan 21:00'e alındı: bülten o günün gündemi olsun diye. İlk akşam çalışması 25 Kasım ~21:05.
- **publish.yml:** `data/bulletins/**` main'e gelince siteyi üretir (`scripts/commit_push.sh`).
- **daily.yml (DeepSeek, elle, ücretli ~0,08 dolar):** uygulamada Ayarlar > "Bülteni şimdi hazırla" ile başlar.
  `date` girdisi: verilirse SADECE o günün haberleri (TR 00:00-24:00), bülten o tarihi alır; boşsa dün ve bugün birlikte,
  bülten bugünün tarihini alır. Geçmiş gün için Google News `after:/before:` tarih aralığıyla aranır (test edildi:
  24 Kasım için 2.252 haber o günün içinden geldi), Hacker News de aralıkla sınırlanır. RSS ve Bing sadece son
  haberleri verdiği için çok eski günlerde haber sayısı azalır.
- **Saklama:** config.yaml `retention_days: 730`. render, daha eski bültenleri ve karşılığı kalmayan sayfaları siler.
- **Haber metni kuralları (kullanıcı isteği, 25 Kasım):** haberde kullanıcının hiçbir kişisel bilgisi (donanım, telefon,
  takım vb.) geçmez; bu yüzden `detail_prompt` konu kriterini (criteria) modele VERMEZ, kriter sadece seçimde kullanılır.
  Detay 2-4 paragraf, yaklaşık 150-250 kelime (malzeme azsa kısa), gerekli arka plan (kişiler, öncesi) dahil, tekrar yok. "Öne çıkanlar" (key_points) kaldırıldı: modelden istenmiyor,
  site ve uygulama göstermiyor (eski bültenlerde alan dursa da görünmez).
  Konuya özel yazım talimatı gerekiyorsa config.yaml'da `detail_note` alanı kullanılır (kişisel bilgi içermemeli);
  detail_prompt bunu "TOPIC NOTES" olarak verir. Local LLM: seçim okuyucunun VRAM'ine göre elemez, detayda
  parametre sayısı ve yaklaşık 4-bit/8-bit VRAM ihtiyacı yazılır (kaynakta yoksa "yaklaşık" tahmin).
- **Puan kalibrasyonu ve elenenler (1 Aralık):** SELECT_SYSTEM puan ölçeği 10/9/8/7/6/5/3 olarak tarif edilir (Sonnet'in
  puanları düşük kalıyordu); DEDUPE_SYSTEM kararsızlıkta haberi tutar. Bülten JSON'unda her konunun altında `dropped`
  listesi ({headline, importance, why: esik/sinir/tekrar/kopya}, puanı >= 5, konu başına en fazla 10) bulunur;
  uygulama Akış'ın altında gösterir. history.json'a yazılmaz. Ücretsiz çevrimdışı test: sahte seçim verisiyle
  `keep_stories(..., drops)`, `apply_dedupe(..., drops)`, `assemble(..., drops)`, `merge_bulletin`.
- **Tekrar önleme:** `data/history.json` son 7 günün başlık ve kaynaklarını tutar.
- Aynı olay birden fazla başlığa girerse tekilleştirme birini tutar, habere `also: [başlık id]` ekler.
- Telegram tamamen kaldırıldı (25 Kasım): `telegram.py`, poll.yml, resend.yml, iş akışlarındaki Telegram adımları,
  `notify`/`poll`/`resend`/`chatid` komutları silindi. Bildirim sadece uygulamada (NewsJob). GitHub'daki
  `TELEGRAM_*` secret'ları artık kullanılmıyor, istenirse silinebilir.

## Konular (config.yaml + data/user_topics.json)
- Başlıklar: Arda Güler (Çok), Real Madrid (Orta), Şampiyonlar Ligi, Premier Lig, Donanım ve Çipler (Çok), Local LLM,
  AI Gündemi, AI Kodlama Araçları, Teknoloji Gündemi (Çok), Akıllı Telefonlar, Soulslike ve Aksiyon RPG, Oyun Dünyası,
  CS2 (Az), Türkiye Ekonomisi, Dünya Ekonomisi; kullanıcının eklediği: Türkiye Siyaseti, Barcelona, Türkiye Milli Futbol Takımı.
  Juventus kullanıcı tarafından kaldırıldı.
- Gruplar (sadece uygulamadaki görünüm): Futbol, Yapay Zeka, Teknoloji, Oyun, Ekonomi, Gündem.
- Seviyeler: Az (>=8 puan, en fazla 3), Orta (>=7, 5), Çok (>=6, 8).
- Uygulamadaki değişiklikler `data/user_topics.json`'a yazılır (levels, titles, removed, added, groups); `load_config()`
  bunu config.yaml'ın üstüne uygular. topics.yml `action=save`, `text=JSON` (`topics.save_all`). Yeni konu eklenirken
  sorgu ve kriter DeepSeek ile üretilir; kısa ad yazılırsa (5 kelimeye kadar) başlık aynen o olur.
- KURAL: iş akışı (.yml) dosyası değişince push'tan önce `python -c "import yaml;yaml.safe_load(open(F))"` ile kontrol et.
  İki kez tırnaksız ": " yüzünden iş akışı bozuldu (publish.yml ve topics.yml).

## Android uygulaması (`android/`)
- Kotlin + Jetpack Compose, paket `com.marjinalbaykus.bulten`, minSdk 26, AGP 9.5.2, ek kütüphane yok.
  Kod: `MainActivity.kt` (ekran yığını, alt çubuk, sağ üst sıralama/yenile, klavye payı), `data/Model.kt`, `data/Repo.kt`,
  `ui/Screens.kt` (Akış, haber kartı, grup sıralama, Elenen haberler, detay, ayarlar), `ui/Research.kt` (Araştır),
  `ui/History.kt` (Geçmiş), `ui/Topics.kt` (Konular), `ui/Keyboard.kt`, `ui/Icons.kt`, `ui/Format.kt`, `notify/NewsJob.kt`.
- Alt çubuk (5 sekme): Akış, Geçmiş (saat simgesi), Araştır, Konular (etiket simgesi), Ayarlar. Üç çizgili menü yok.
  Sekmeye ikinci basış (Akış) başa kaydırır. Üst çubukta (Akış ve Geçmiş'te açılan bülten) küçük Sırala ve Yenile simgeleri; aşağı çekip yenileme de var.
  Ekran yığını: `Screen.Bulletin(date)` Geçmiş sekmesinin içinde açılır (Akış'a geçmez, geri tuşu listeye döner); Akış her zaman en son bülteni gösterir.
- Akış: tarih/gün/hazırlanma saati, sağda küçük piyasa tablosu, "N haber tarandı, M haber seçildi". Haberler baloncuklu kart:
  "Önem X/10" rozeti (>=8 vurgulu), gruplu/puan modunda başlık etiketi, sadece haber başlığı. Okunan haber soluk
  (okundu bilgisi telefonda, "tarih/sid" anahtarıyla, 90 gün). Sırala menüsü: Gruplara göre (varsayılan, gruplar Konular'daki
  sırayla, sonra grupsuz başlıklar) / Puana göre (tek liste, puan azalan), "Sadece okunmamışlar", "Grupları sırala".
  Grup başlığına 1 sn basılı tutunca da sıralama modu açılır (titreşim): sadece grup adları, tutup sürükle, Vazgeç/Bitti.
  Sıra telefonda saklanır ve sunucuya (topics.yml) da kaydedilir; Konular ile aynıdır. En altta: hazırlayan model,
  maliyet (Claude rutininde "abonelik içinde"), süre ve token.
- Araştır: sadece DeepSeek araştırması (research.yml, ort. 3-4 dk, ~0,005-0,02 dolar). Yazı alanı (placeholder yok), solda
  "Araştır" (önce "Ücretli araştırma" onay diyaloğu: Vazgeç/Araştır, onaysız istek gitmez), sağda küçük "!" (açıklama),
  altında "Önceki araştırmalar" (yazdıkça süzülür). Araştırma detayının altında model, token, maliyet.
- Geçmiş: en üstte arama alanı (placeholder yok, büyüteç simgeli; yazdıkça telefondaki bültenlerde arar, ilk aramada
  bültenler indirilir), sonuçlara dokununca Detay. Arama boşken "Tarih seç" (sadece bülteni olan günler) ve tarihe
  göre liste; bir tarih o bülteni Geçmiş sekmesinde açar.
- Akış'ın altında katlanmış "Elenen haberler (N)" (puanı 5 ve üstü, bültene girmeyen haberler: başlık adı, haber
  başlığı, puan, neden: eşik altı / sınır doldu / önceden verildi / başka başlıkta; tıklanmaz). Sunucudaki `dropped`
  alanından gelir; eski bültenlerde yoktur, bölüm görünmez. Geçmiş'te açılan bültende de aynı.
- Silinen konu: konusu aktif konu listesinde olmayan haberler Akış'ta, Geçmiş'te açılan bültende ve Geçmiş aramasında
  gösterilmez (`Bulletin.withTopics`; konu listesi alınamadıysa süzme yok). Sayaçlar buna göre.
- Konular: değişiklikler taslak (TopicsDraft, sekme değişince kaybolmaz), alttaki sabit çubukta Kaydet. "Yeni konu ekle"
  kartının altında küçük "+ Yeni grup" (yeni grup en üste eklenir). Kart açıkken "İptal" (metni siler, kapatır), kartın
  dışına kısa dokunuş (kaydırma sayılmaz) veya geri tuşu kartı kapatır (yazılan metin kalır). Grup başlığında "⋮" menü (uzun basınca da): Adını
  değiştir, Yukarı/Aşağı taşı, Sil. Konu "⋮" menüsü: Adını değiştir, Yukarı/Aşağı taşı (gruptaysa), "Başka gruba taşı" (alt
  menü: gruplar + Gruptan çıkar), Kaldır (onay sorar).
  Hızlı kaydetme: Kaydet'e basınca değişiklik ekranda hemen uygulanır; arka planda iş akışı durumu (GitHub runs API,
  3 sn) ve site (her istekte taze adres, 5 sn) beklenir. Alt çubuk "Kaydediliyor..." sonra "Kaydedildi". İş akışı
  başarısız olursa değişiklik geri alınır ve hata yazılır.
- Ayarlar (sekme): tema, bildirim, GitHub anahtarı (kullanıcı girdi, çalışıyor), saklama süresi (telefonda, gün; boş = sınırsız),
  "Bülteni şimdi hazırla" (tarih seçici: bir gün seç veya "Bugün"; iki onay; DeepSeek, ücretli).
- Bildirim: JobScheduler, yaklaşık 30 dakikada bir. 20:45 öncesi dünkü, sonrası bugünkü bülteni bekler; o bülten
  görüldü/bildirildiyse internete çıkmaz; 01:00-07:00 arası bakmaz. Firebase ertelendi (kullanıcı "lazım olursa").
- Simge: gazete okuyan baykuş (gece mavisi zemin).
- Derleme: android klasöründe `$env:JAVA_HOME="$env:ProgramFiles\Android\Android Studio\jbr"; .\gradlew.bat assembleRelease`
  (release, R8 ile optimize, debug anahtarıyla imzalı; debug sürüm Compose'da takılıyordu. `packageScope` ayarı çöktürdü, kaldırıldı).
- Telefon: OnePlus 12R (adb seri c34465ef). Kullanıcı kabloyu takınca:
  `adb -s c34465ef install -r app/build/outputs/apk/release/app-release.apk`. Kullanıcı Play Protect'te "her zaman gönder"
  seçti, artık sormuyor; yine de yükledikten sonra `dumpsys window | grep mFocusedApp` ile PlayProtectDialogsActivity kontrol et.
- Emülatör: `Medium_Phone_API_37.0` (İngilizce). İki cihaz bağlıyken `-s` ver.

## İş listesi (1 Aralık istekleri) - yaptıkça [x] işaretle

Çalışma standardı: çok deneyimli kıdemli yazılım mühendisi gibi çalış, dikkatsiz hata yok. Derle, dene, sonucu kendin
gör (emülatörde ekran görüntüsü), kenar durumları düşün, en basit doğru tasarımı seç. Ücretli API (DeepSeek) ve rutin
çalıştırma YOK. Commit yap, PUSH YAPMA (mimar kontrol edip kullanıcıya soracak). Telefona yükleme yok.

### Teşhis (mimar, 1 Aralık)
- Az haber: kod 25 Kasım'dan beri aynı. 25-26 Kasım'da DeepSeek ~2.600 haberden 54 ve 33 haber seçti; Sonnet rutini
  27-30 Kasım'da 11, 15, 14, 6. Rutin günlüğü (30 Kasım): Türkiye Siyaseti'nin en iyi haberine Sonnet 7 verdi, seviye
  "az" (eşik 8) olduğu için atıldı; Arda Güler 5, Brent -%7 haberi 7 (eşik 8), oyun haberleri 6. Yani Sonnet puanları
  DeepSeek'ten belirgin düşük; SELECT_SYSTEM'deki "Be strict; most items are noise" bunu artırıyor. Tekilleştirme
  "When unsure, treat it as a repeat" ile 2 haber daha attı (o gün ikisi de gerçekten tekrardı).
- Özet (detay) sadece seçilen haberlere yazılıyor, bu doğru. 1.200 -> 2.500 taranan haber: konu sayısı 9'dan 16'ya
  çıktı, normal. 25-26 Kasım'daki ~5.300 iki çalıştırmanın toplamı.
- Barcelona: 29 Kasım bülteni 21:13'te hazırlandı, konu 21:21'de silindi; 30 Kasım'da aranmadı. Kod hatası yok.

### Sunucu (Python)
- [x] H1. Puan kalibrasyonu (`bulten/daily.py` SELECT_SYSTEM, staged ve daily ortak): puan satırını ve "Be strict; most
      items are noise" cümlesini şununla değiştir (anlamı koru, İngilizce):
      "Score importance 1-10 for a reader who follows this topic every day, using the criteria: 10 = historic,
      9 = the day's top story in this field, 8 = big news widely covered, 7 = clearly worth knowing today,
      6 = notable but secondary, 5 = minor, 3 = noise. Most raw items are noise, but do not deflate real news:
      a concrete official decision, ruling, vote, result, launch or deal in the topic, or an event reported by several
      independent outlets, is normally 7 or higher. On an ordinary day an active topic usually has 1-4 stories at 7+."
      Seviye eşikleri (topics.py LEVELS) DEĞİŞMEZ.
- [x] H2. Tekilleştirme (DEDUPE_SYSTEM): "When unsure, treat it as a repeat." yerine "When unsure, keep it (do not
      list it as a repeat)." ve bir cümle: "In an ongoing story (a court case, a transfer saga, a conflict), a new
      ruling, official statement, vote, result or a new phase IS a significant new development."
- [x] H3. Elenenler kaydı: her başlığın çıktısına `dropped` listesi ekle (bülten JSON'unda topic altında):
      `[{"headline", "importance", "why"}]`, why: "esik" (eşik altı), "sinir" (seviye sınırı doldu), "tekrar"
      (önceki günlerde verilmiş), "kopya" (aynı gün başka başlıkta). Sadece importance >= 5, başlık başına puana göre
      en fazla 10. keep_stories ve apply_dedupe hangi haberi neden attığını döndürsün (imzayı bozmadan, ör. ek dönüş
      değeri ya da ayrı yardımcı fonksiyon); assemble `dropped`'ı yazar. staged ve daily ikisi de. merge_bulletin:
      eski ve yeni `dropped` birleşir, başlığı aynı olan tekrarlar ve artık stories içinde olan başlıklar çıkarılır.
      render.py: site sayfasında gösterme gerekmez, /api/b JSON'una geçtiğini doğrula. history.json'a YAZILMAZ.
- [x] H4. Çevrimdışı test (ücretsiz): sahte sel/flat verisiyle keep_stories + apply_dedupe + assemble + merge_bulletin
      çağrılarında `dropped` doğru mu; `python -c "import bulten.daily, bulten.staged"`; mevcut bir bülten JSON'u
      üzerinde render çalışıyor mu. Eski bültenler (`dropped` yok) sorunsuz okunmalı.

- [x] H13. Detay uzunluğu 2 katı: DETAIL_SYSTEM "2-4 short paragraphs ... about 150-250 words" ve arka plan cümlesi
      (uydurma ve tekrar yasağı aynen).
- [x] H14. SELECT_SYSTEM puan satırının ardına "Use the high end when it is deserved ..." (siyasi/hukuki/rekabet
      belirleyici gelişme 9-10; rutin açıklama, polemik, dedikodu 5 ve altı). Türkiye Siyaseti seviyesi "az" (8+) kalır.
- [ ] H15. Push (kullanıcı "bitince direkt push yap" demiş, mimar iletti): `git pull --rebase`, yaml kontrolü (yml
      değiştiyse), `git push`, sonra `gh run list -L 5` ile iş akışlarının başarısını kontrol et. 21:00 TR'den önce
      yetişmezse önce sadece Python commit'i. Telefona kurulum YOK.

### Uygulama (Android)
- [x] H5. Araştır'a maliyet uyarısı: Araştır'a basınca AlertDialog: başlık "Ücretli araştırma", metin "Bu araştırma
      DeepSeek ile yapılır ve yaklaşık 0,005-0,02 dolar tutar. Sonuç 3-4 dakikada gelir. Başlatılsın mı?",
      butonlar "Vazgeç" / "Araştır". Onaysız istek gitmez.
- [x] H6. Alt çubuk 5 sekme: Akış, Geçmiş, Araştır, Konular, Ayarlar (Geçmiş için takvim/saat benzeri bir simge
      `ui/Icons.kt`'ye eklenir). `Screen.Search` "Araştır" olur (başlık da "Araştır").
- [x] H7. Araştır sayfası: yazı alanında placeholder YOK (şu an "Örn: Arda Güler"). Sadece DeepSeek araştırması:
      yazı alanı, Araştır butonu (H5 onayı), "!" açıklaması (metin: bülten araması kalktığı için güncelle), altında
      önceki araştırmalar listesi (yazdıkça bu liste süzülebilir, şimdiki "Araştırmalarda" mantığı). Bültenlerde arama
      ve "Geçmiş bültenler" butonu bu sayfadan KALKAR.
- [x] H8. Geçmiş sayfası (sekme): en üstte arama alanı (placeholder yok, büyüteç simgesi olabilir); yazdıkça telefondaki
      bültenlerde arar (Research.kt'deki `searchBulletins`/`wordMatchers` buraya taşınır veya ortak kullanılır),
      sonuçlar haber kartı olarak listelenir, dokununca Detay açılır. Arama boşken: "Tarih seç" + tarihe göre liste
      (şimdiki HistoryScreen). Bir tarihe dokununca O BÜLTEN GEÇMİŞ SEKMESİNİN İÇİNDE açılır (yeni `Screen.Bulletin(date)`
      yığına eklenir; Akış'a GEÇMEZ, alt çubukta Geçmiş seçili kalır, geri tuşu listeye döner). Bu ekran
      BulletinScreen'i kullanır (kendi yükleme durumu, `repo.bulletin(date)`); sıralama/okundu/katlanma aynı. Akış her zaman en
      son bülteni gösterir; MainActivity'deki `date` değişkeni ve "Geçmiş bülten" başlık mantığı kaldırılır.
      Bildirim için `repo.lastSeenDate` sadece Akış'ta güncellenmeye devam eder.
- [x] H9. Konular > "Yeni konu ekle" kartı: açıkken "Listeye ekle"nin solunda "İptal" (TextButton) olsun: metni
      temizler, kartı kapatır. Kart açıkken kartın DIŞINDA bir yere dokununca kart kapanır (yazılan metin kalır);
      geri tuşu da önce kartı kapatır. Kartın içine dokunmak (yazı alanı, seviye, grup menüsü) kapatmaz. Davranış
      "+ Yeni grup" diyaloğundaki gibi kolayca vazgeçilebilir olmalı ama kart yerinde büyüyerek açılır.
- [x] H10. Akış'ın en altında (StatsFooter'ın üstünde) katlanmış "Elenen haberler (N)" bölümü: dokununca açılır,
      her satırda başlık adı, haber başlığı, puan ve neden ("eşik altı", "sınır doldu", "önceden verildi",
      "başka başlıkta"). Tıklanmaz. `dropped` yoksa bölüm görünmez. Model.kt'ye `dropped` alanı (varsayılan boş).
      Geçmiş'te açılan bültende de aynı.
- [x] H11. Silinen konu: Akış'ta (ve Geçmiş'te açılan bültende) konusu şu an aktif konular listesinde olmayan
      haberler gösterilmez (topics bilgisi alınamadıysa süzme yapılmaz). Sayaçlar buna göre.
- [x] H12. `assembleRelease` başarılı; emülatörde (`Medium_Phone_API_37.0`) Akış, Geçmiş (arama + tarih açma + geri),
      Araştır (onay diyaloğu, Vazgeç'e basınca istek gitmemeli), Konular (yeni konu kartı açma/dış dokunuş/İptal)
      ekran görüntüleriyle denenir. DEVAM.md "Android uygulaması" bölümü yeni yapıya göre güncellenir, bu liste [x].
      Commit (push yok).

## İş listesi (25 Kasım istekleri) - yaptıkça [x] işaretle
Kararlar: alt çubuk = Akış, Ara, Konular, Ayarlar. Geçmiş bültenler Ara sayfasında: "Araştır" kutunun altında solda,
"!" daha küçük ve sağda; altında tam genişlik "Geçmiş bültenler" butonu -> Geçmiş sayfası (tarihe göre sıralı liste +
tarih seçici; tarihe dokununca o günün bülteni açılır). Kullanıcı cevaplamadı, varsayılan alındı: sayfa adı "Akış",
uzun basma 1 sn + titreşim (kullanıcı ilk mesajda "mesela 3 sn" dedi), grup sırası tek (ana sayfa = Konular, sunucuda).

Sunucu tarafı (Python):
- [x] 1. Tekrar önleme sıkılaştırılacak: son 5 günün TÜM başlıkları (sadece aynı konu değil, ilgili konular da;
      örn. Arda Güler ve Real Madrid aynı olayı verebiliyor) seçim adımına verilsin. Seçimden sonra ayrı bir kontrol
      adımı: yeni haber önceki 5 günden biriyle aynı olaysa ve gerçekten yeni gelişme yoksa çıkarılsın. Şu an:
      history.json 7 gün tutuyor ama modele konu başına son 25 başlık gidiyor ve karar tamamen seçim modelinde.
- [x] 11. Seviye sınırı esnesin: Az/Orta/Çok en fazla 3/5/8 haber ama 9-10 puanlı haberler sınıra takılmasın
      (5 tane 9 puan varsa 5'i de gelsin). daily.py ve staged.py ikisinde de.

Uygulama (Android):
- [x] 2. Okunan haberler soluk görünsün (okundu bilgisi telefonda, haber kimliğiyle).
- [x] 3. Ana sayfa yenilensin: "önem 9/10" rozeti ve baloncuklu kart görünümü (Tüm haberler'deki gibi), sadece başlık,
      içerikten 1-2 cümle yok. Sayfanın adı "Ana sayfa" değil: "Akış" / "Özet" / "Haberler" (karar: ...).
- [x] 4. Tüm haberler sekmesi silinecek, yerine Ayarlar. Geçmiş bültenler Ara sayfasından (yukarıdaki kararlar).
- [x] 5. Konular kaydetme yavaşlığı: (ölçüldü) iş akışı ~20 sn, GitHub Pages yayını ~20-25 sn, uygulama 20 sn'de bir
      bakıyor ve adres dakikalık önbellek anahtarı kullanıyor (aynı dakika içinde eski veri). Çözüm: kaydedince
      değişiklik ekranda hemen uygulanmış görünsün (iyimser güncelleme), arka planda sunucu onayı 5 sn aralıkla ve
      her istekte yeni önbellek anahtarıyla beklensin.
- [x] 6. Konular: grup ve konular üç noktadan yukarı/aşağı taşınabilsin (sıralama). "Yeni grup" en üste,
      "Yeni konu ekle"nin hemen altına, daha küçük.
- [x] 7. Konu menüsü: her grup için ayrı "şu gruba taşı" satırı yerine tek "Başka gruba taşı" (ok simgeli),
      tıklayınca grup listesi açılsın. Gruba uzun basınca taşıma / yer değiştirme.
- [x] 8. Ana sayfada gruba uzun basınca sıralama modu: sadece grup adları görünür, sürükleyip sıralanır.
      Sıra telefonda saklanır (ve/veya Konular'daki grup sırasıyla aynı olur, karar: ...).
- [x] 9. Ana sayfanın en altında: hangi modelle hazırlandı, maliyet (stats.model, stats.cost_usd; Claude rutininde
      maliyet yerine "abonelik" yazılır).
- [x] 10. Hamburger menü (üç çizgi) her sayfadan kalkacak. Ana sayfada sağ üstte küçük sıralama/filtre simgesi
      (varsayılan: grup başlıkları altında; "puana göre": en yüksek puan en üstte) ve yanında yenile simgesi.
- [x] 12. Bu liste.

### Durum (25 Kasım)
Hepsi kodlandı, `assembleRelease` başarılı, Python içe aktarma (`bulten.daily`, `bulten.staged`) tamam.
Commit/push YOK, telefona yüklenmedi, cihazda denenmedi (kullanıcı onayı bekleniyor).
- Python: `daily.py` DEDUPE_SYSTEM "repeats" de döndürür; `recent_history`, `previous_headlines`, `needs_dedupe`,
  `dedupe_listing`, `apply_dedupe`; `keep_stories`: puan >= 9 ise sınır max_stories + 5; `update_history` aynı günü
  yeniden yazınca eskisini siler. `staged.py` aynı fonksiyonları kullanır (state'e "prev"). config.yaml `repeat_days: 5`.
  Push öncesi: `.venv\Scripts\python.exe -c "import bulten.daily, bulten.staged"`.
- Android: yukarıdaki "Android uygulaması" bölümü yeni yapıyı anlatır. Cihazda bakılacaklar: grup sürükleyerek sıralama
  hissi, 1 sn uzun basma, tarih seçici, hızlı kaydetme süreleri (Kaydediliyor -> Kaydedildi), okundu soluklaşma.
- Sıradaki: kullanıcıdan onay alınca commit + push, telefon takılınca adb ile yükleme.
- Kullanıcı 9-10 puan kuralını onayladı: sınır + en fazla 5 ek (mevcut `HIGH_EXTRA = 5`), değişiklik gerekmez.

### F. [x] Aynı günü yeniden çalıştırınca BİRLEŞTİR (yapıldı, 25 Kasım; push yok, cihazda denenmedi)
Amaç: bir günün bülteni varken o gün tekrar çalıştırılırsa (elle DeepSeek veya rutin) bülten değiştirilmez,
sadece eksik/yeni haberler eklenir. Örn. 21:00 rutini + 23:00'te elle çalıştırma: 23:00 olayı da görünür. Günde tek bülten.
Hem `daily.run_daily` hem `staged` (prep + son aşama) aynı ortak fonksiyonları kullanmalı. `--compare` modunda birleştirme YOK.
1. Hazırlık: `existing = read_json(DATA/"bulletins"/f"{date}.json")` (yoksa None).
   - existing'in tüm kaynak adresleri (`S.norm_url`) `cited` kümesine eklenir (aynı haberler aday olmasın).
   - existing'in başlıkları "zaten bugünkü bültende" olarak tekrar kontrolüne girer: `previous_headlines` listesinin
     başına `[date, başlık adı, headline]` olarak eklenir; seçim isteminde konu başına `prev_headlines`'a da eklenir.
     DEDUPE_SYSTEM'e bir cümle: "Headlines dated today are already in today's bulletin; the same repeat rule applies."
2. Sınır: `keep_stories(topics, sel, existing_counts)`: konu sınırı = sınır - mevcut haber sayısı (9-10 için +5 kuralı
   mevcut sayı dahil toplamda geçerli: toplam en fazla max_stories + 5).
3. Birleştirme: yeni ortak fonksiyon `merge_bulletin(old: dict, new: dict) -> dict` (daily.py):
   - Konu başına: eski haberler AYNEN kalır (sid değişmez: uygulamadaki okundu bilgisi "tarih/sid" ile tutuluyor);
     yeni haberlere sid = `{konu}-{eski en büyük numara + 1}`, `+2`, ... verilir ve `"added_at": new["generated_at"]` eklenir.
     Liste önem puanına göre sıralanır. Yeni konu (eskide yoksa) olduğu gibi eklenir. Konu notu: haber varsa "".
   - `generated_at` eskisi kalır, `updated_at` = yeni çalıştırmanın zamanı. `markets`/`market_alarms` yeniden alınır.
   - `stats`: `runs` listesi tutulur (her çalıştırma: at, model, cost_usd varsa, items); üst düzey `cost_usd` toplam,
     `model` son çalıştırmanınki, `items` toplam, token toplam.
   - Sonra `update_history(merged["topics"], date)` (zaten o günü silip yeniden yazıyor, doğru).
4. (Telegram bildirimi vardı, kaldırıldı.)
5. Uygulama: `Model.kt` Bulletin'e `updatedAt`, Story'ye `addedAt`. Akış başlığında "Hazırlandı ..." altına
   "Güncellendi HH:MM" (varsa). `addedAt` dolu ve okunmamış haberde kartta küçük `Tag("Yeni", highlight = true)`.
   StatsFooter: birden çok çalıştırma varsa "2 çalıştırma, toplam maliyet ..." ve modeller. Ayarlar > Bülteni şimdi
   hazırla onay metni: "Bu günün bülteni zaten var; sadece yeni haberler eklenir."
6. Test (ücretli çalıştırma YOK): `merge_bulletin` ve `keep_stories(existing_counts)` için sahte verilerle çevrimdışı
   Python denemesi (sid'ler korunuyor mu, added_at, toplam maliyet, sınır). `assembleRelease`. Sonra commit; push
   için kullanıcıya sor.

Uygulama notu (F): `daily.py` içinde `merge_bulletin`, `with_existing`, `existing_counts`, `keep_stories(..., existing_counts)`;
`staged.py` aynı fonksiyonları kullanır (prep'te `existing_counts` state'e yazılır, son aşamada taze okunup birleştirilir).
Eski bültende olmayan başlığın haberleri de `added_at` alır. Android: `Güncellendi` satırı ve "Yeni" etiketi sadece bir haber `added_at` taşıyorsa görünür.
Çevrimdışı Python denemesi geçti (sid korunumu, added_at, maliyet toplamı, sınır, render); ücretli çalıştırma yapılmadı.

### G. Akış kartı son tasarım ve katlanan gruplar (kullanıcı seçti, 25 Kasım)
- `StoryCard` (Screens.kt): Card kalır. İçerik Row: solda Column(weight 1) { üstte konu etiketi DÜZ YAZI
  (labelSmall, onSurfaceVariant, yuvarlak/çerçeve YOK; varsa yanında `Tag("Yeni", highlight)`), altında title
  (titleSmall SemiBold) }, SAĞ ÜSTTE puan: büyük renkli sayı (16.sp SemiBold) + küçük "/10" (11.sp, onSurfaceVariant).
  Akış'taki "Önem X/10" Tag'i kalkar (Detay ekranındaki kalabilir).
- Puan renkleri mavi tonları, üç kademe: 9-10 koyu mavi (açık tema `0xFF185FA5`, koyu tema `0xFF85B7EB`),
  8 açık mavi (`0xFF378ADD` iki temada), 7 ve altı `onSurfaceVariant`. Koyu tema: `MaterialTheme.colorScheme.background.luminance() < 0.5f`.
- Grup modunda grup başlığına DOKUNUNCA haberleri kapanır/açılır. Başlığın solunda ok (ChevronRight; açıkken 90 derece
  döndürülmüş). Kapalıyken başlığın yanında küçük "15 haber, 12 okunmamış". Kapalı gruplar telefonda saklanır
  (Repo: `collapsedGroups: Set<String>`, prefs "kapali_gruplar", bölüm anahtarıyla). 1 sn basılı tutma = sıralama modu, aynen kalır.
  Puana göre modunda grup yok, etkilenmez.
- Bitince assembleRelease, commit (push için kullanıcıya sor), emülatörde (`Medium_Phone_API_37.0`) açıp ekran görüntüsü al.

### Öneriler (kullanıcıya soruldu, cevap bekliyor)
- Tekrar yerine "Gelişme" etiketi: önceki günün devamı olan haber gizlenmek yerine "dünkü haberin devamı" rozetiyle.
- Haberde "ilgimi çekmedi" geri bildirimi: konu kriterine eklenir, seçim zamanla öğrenir.
- Akış'ta "Hepsini okundu say", yazı boyutu, ana ekran widget'ı.

## Sıradaki işler (eski)
1. Kullanıcı Salı (24 Kasım) bültenini Ayarlar > Bülteni şimdi hazırla ile elle çalıştıracak (yeni sürüm telefonda).
   Sonucu kontrol et: tarih 2026-11-24, haberler o günden mi, yeni başlıklar (Barcelona, Milli Takım, Türkiye Siyaseti,
   ayrı futbol başlıkları) ve `also` etiketi düzgün mü.
2. 25 Kasım akşamı 21:00: ilk akşam rutin bülteni, publish.yml ve telefona bildirim geldi mi kontrol et
   (`RemoteTrigger list_runs`, `gh run list`).
3. Öneriler (kullanıcı henüz istemedi): okundu işareti, kaydetme (şimdilik istemiyor), yazı boyutu, widget.
4. Uzun vade: Play Store, çok kullanıcı: hazır konular merkezde "Çok" seviyesinde üretilir, uygulama seviyeye göre
   süzer; kişiye özel konular ücretli abonelik olabilir (sonra konuşulacak).

## Geçmiş özet (ayrıntı git geçmişinde)
- 24 Kasım 02:58'de hazırlanan bülten aslında pazartesinin haberleriydi, 23 Kasım olarak yeniden adlandırıldı.
- Haiku/Sonnet/DeepSeek karşılaştırması: puanlar DeepSeek 7,5, Sonnet 7, Haiku 5,5. Model denemeleri sitede.
- DeepSeek bülten maliyeti ~0,08 dolar, araştırma ~0,005 dolar. Pro kotası: bir Sonnet bülteni ~1 puan haftalık.
