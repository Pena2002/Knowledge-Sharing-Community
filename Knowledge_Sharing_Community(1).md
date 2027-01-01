# Knowledge Sharing Community

## Taslamanyň maksady
Dünýäniň dürli ýurtlaryndaky adamlaryň registrasiýa edip, bilimlerini makala görnüşinde paýlaşyp we beýleki adamlaryň makalalaryny okap bilýän global web saýtyny döretmek.

## Ulanylýan tehnologiýalar
- Java 17, Spring Boot 3.5.8
- IntelliJ IDEA, Maven
- HTML, CSS, JavaScript, Thymeleaf
- MySQL, Spring Data JPA, Spring Security

## Edilen işler
- [x] Spring Boot taslamasy döredildi.
- [x] MySQL maglumatlar bazasy birikdirildi.
- [x] `users` we `knowledge_articles` tablisalary döredildi.
- [x] Registrasiýa we login işleýär.
- [x] Dashboard sahypasy açylýar.
- [x] Makala ýazmak we çap etmek synagdan geçirildi.
- [x] Çap edilen makalalar Explore Knowledge sahypasynda görkezilýär.
- [x] Makala gözlegi synagdan geçirildi: Education tapyldy, Physics üçin netije ýok.
- [x] 404 we makala saklamakdaky 500 ýalňyşlyklarynyň degişli ýagdaýlary düzedildi.
- [x] GitHub hasabyna girildi.

## Edilmeli işler
- [x] GitHub 2FA sazlamasyny tamamlamak we dikeldiş kodlaryny ygtybarly saklamak.
- [x] My Articles, My Profile we Logout funksiýalaryny doly barlamak.
- [x] Boş gözlegde ähli makalalaryň görkezilýändigini barlamak.
- [x] `Knowledge.java` faýlyndaky content sütüniniň görnüşini MySQL-däki MEDIUMTEXT bilen sazlaşdyrmak.
- [x] MySQL paroly koddan aýryldy. Programma MYSQLUSER we MYSQLPASSWORD ulanýar.
- [ ] Öň görkezilen MySQL parolyny täzelemek.
- [x] `.gitignore` faýlyny barlamak we gizlin maglumatlary GitHub-a ýüklemezlik.
- [x] IntelliJ IDEA-daky bar bolan taslamany GitHub repository-sine ýüklemek.
- [ ] Render Free-de GitHub repository-sini birikdirmek we Spring Boot programmasyny deploy etmek.
- [ ] Aiven Free-de PostgreSQL hyzmatyny döretmek we programma bilen birikdirmek.
- [ ] Maglumatlar bazasynyň gurluşyny ygtybarly döretmek we zerur maglumatlary geçirmek.
- [x] Serwer portuny Railway sazlamasyna laýyk getirmek.
- [ ] Public Domain döretmek we HTTPS arkaly saýty açmak.
- [ ] Başga telefondan, kompýuterden we internet torundan registrasiýa, login, makala çap etmek we gözleg funksiýalaryny barlamak.
- [x] Iňlis, hytaý, türkmen we rus dilleriniň goldawyny tamamlamak we barlamak.
- [ ] Howpsuzlygy, ulanyjy rugsatlaryny, makalalaryň eýeçilik barlagyny we maglumatlaryň ätiýaçlyk nusgasyny sazlamak.
- [x] Railway Free nyrhy barlandy. Diňe mugt hyzmat ulanylmaly. Resurs çägi we boş wagty durmak mümkinçiligi bar. https://docs.railway.com/pricing
- [ ] Hasapdaky mugt çägiň Spring Boot we PostgreSQL üçin ýeterlikdigini barlamak.
- [ ] Google Search Console arkaly saýty tassyklamak, sitemap.xml we robots.txt sazlamak, indekslenmegini soramak.

## Häzirki ädim
Render Free we Aiven PostgreSQL birikmesini sazlamak. Öňki paroly çalyşmak we maglumatlary göçürmezden öň ätiýaçlyk nusgasyny almak.

## Peýdaly linkler
- GitHub: https://github.com
- Render: https://dashboard.render.com/
- Aiven: https://console.aiven.io/
- Google Search Console: https://search.google.com/search-console
- Local saýt: http://localhost:8080

## Häzirki netije
H2 synagynda sekiz sahypa dört dilde barlandy. MySQL üçin MYSQLUSER we MYSQLPASSWORD gerek. robots.txt we sitemap.xml taýýar. Makala çap etmek we gözlemek synagdan geçirildi. Global public link entek döredilmedi. Google-da görünmek hem entek tassyklanmady; indekslenmek kepillendirilmeýär.

## MySQL 8.4.13 synagy
- [x] Aýratyn boş bazada JAR işe girizildi we tablisalar döredildi.
- [x] HTTP arkaly hasap açmak, giriş, profil, makala çap etmek, gözleg, öz makalalaryňy görmek we çykyş barlandy.
- [x] Synag maglumatlary mysqldump bilen göçürilip, başga boş baza dikeldildi. Makala teksti we eýesi deňeşdirildi.
- [ ] Öňden bar bolan ýerli bazanyň nusgasyny almak we dikeltmegi barlamak.

## Render Free we Aiven PostgreSQL
- [x] Railway ýerine Render saýlandy. Ýerli MySQL goldawy saklandy.
- [x] PostgreSQL 18 bilen ýerli HTTP synagynda hasap açmak, giriş, profil, makala çap etmek, gözleg, çykyş we sitemap barlandy.
- [ ] Aiven TLS sertifikatyny Render-de ca.pem hökmünde sazlap, daşarky HTTPS birikmesini barlamak.

## Ýerleşdirişiň ýagdaýy
- [x] Aiven PostgreSQL 18 Free döredildi. Hyzmat işleýär, başlangyç ätiýaçlyk nusgasy bar.
- [x] Programma üçin aýratyn ulanyjy we shema döredildi. USAGE we CREATE rugsatlary SQL arkaly tassyklandy.
- [x] Render Free, Docker, main we TLS sertifikaty ýerleşdiriş formasynda sazlandy.
- [ ] Render $0 meýilnamasynda hem kart bilen tassyklama sorady. Kart goşulmady. Web hyzmaty işe girizilmedi.
- [ ] Tablisalary, köne maglumatlaryň geçirilmegini, HTTPS we Google Search Console barlaglaryny tamamlamak.
