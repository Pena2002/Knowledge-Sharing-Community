# KnowledgeHub · Web dersiniň goragy

## Taýýarlyk

Java 17 ýa-da has täze görnüşi gerek. Taslamanyň ýygnalan JAR faýly target papkasynda. Serwer eýýäm işleýän bolsa, diňe salgyny aç. Täzeden başlatmak üçin Start.cmd faýlyny aç we http://127.0.0.1:8081/?lang=zh salgysyna gir. Görkeziliş gutaranda penjirede Ctrl+C bas.

Saýt 8081 portunda data/exam-demo-zh bazasyny ulanýar. Ýazgylar kompýuterde saklanýar.

## Goragda aýdyp biljek sözlerim

Salam, hormatly mugallymlar! Taslamamyň ady KnowledgeHub. Bu saýtda agzalar bilýän zatlaryny makala görnüşinde paýlaşýarlar, sorag berýärler we test arkaly bilimlerini barlaýarlar.

Ilki gözlege CSS ýazýaryn. Görşüňiz ýaly, sahypany täzeden açmazdan degişli makalalar çykýar. Munuň üçin JavaScript serwere sorag iberýär we gelen netijeleri gözleg meýdanynyň aşagynda görkezýär.

Indi Web 基础 testini açýaryn. Jogaplary iberenimde Java serweri olary bazadaky dogry jogaplar bilen deňeşdirýär. Mysal üçin, üç soragyň ikisine dogry jogap bersem, 70 göterime ýetmeýärin. Üçüsine hem dogry jogap bersem, PDF şahadatnama alyp bilýärin.

Saýtyň görünýän bölegini HTML, CSS we JavaScript bilen taýýarladym. Serwerde Java we Spring Boot ulanýaryn. H2 maglumat bazasy makalalary, teswirleri we test netijelerini şu kompýuterde saklaýar. Şonuň üçin saýty internetsiz hem görkezip bilýärin.

Indi özüňiz hem gözlegi ýa-da testi synap görüp bilersiňiz. Üns bereniňiz üçin sag boluň!

| Diňe demo üçin | E-poçta | Açar söz |
|---|---|---|
| Okuwçy | student@demo.test | WebDemo2027! |
| Administrator | admin@demo.test | WebDemo2027! |

Bular hemmelere belli synag hasaplary. Olarda şahsy maglumat goýma. Iki hasaby bilelikde görkezmek üçin ikinjisini brauzeriň gizlin penjiresinde aç.

## Bäş minutlyk görkeziliş

1. Baş sahypada CSS ýaz. Tekliplerden makalany aç. Hala we teswir ýaz. Network bölüminde GET we POST soraglaryny görkez.
2. Okuwçy hökmünde sorag ber. Administrator hökmünde jogap ýaz. Okuwça gaýdyp, jogaby iň gowy diýip belle.
3. Testler bölüminde täze test döredip, iki sorag goş. Her soraga üç dürli jogap we bir dogry jogap saýla.
4. Web 基础 testinde A, B, A saýla. 2/3 netije şahadatnama bermeýär. Täzeden A, B, C saýla we PDF al. Netijelerim bölüminde iki synanyşygy hem görkez.
5. Dolandyryş panelinde grafikden okalyş sanyny saýla. Iň öňdäki 10 bölüminde utuklary görkez. Administratoryň panelinde makalalary tassyklamak we ätiýaçlyk nusga almak mümkinçiliklerini görkez.

## Kod boýunça ýol görkeziji

- src/main/resources/templates içinde shared.html menýuny, read.html makalany, quiz.html test formasyny görkezýär. messages faýllary dört dil üçin interfeýs tekstlerini saklaýar.
- static/js/app.js gözlegde öňki haýyşy ýatyrýar. Teswir iberilende Fetch arkaly POST edýär we HTML jogabyndan discussion bölümini çalyşýar.
- controller/KnowledgeController.java makalalary we sesleri, AccountController.java şahsy paneli dolandyrýar.
- controller/LearningController.java içindäki grade her soragyň jogabyny bazadaky correct bilen deňeşdirýär. result usuly synanyşygyň agza degişlidigini barlaýar. service/Certificate.java netijäni bir sahypalyk PDF görnüşine geçirýär.
- schema.sql we community.sql tablisalary döredýär. learning_scores her agzanyň utuklaryny hasaplaýar. service/DemoData.java diňe demo profilinde işleýär.
- CommunityTest.java içinde hasaplar, gözleg, agzalaryň rugsatlary, test netijeleri we jogap saýlamak boýunça barlaglar bar. Maven gurlan bolsa, taslamanyň düýbünde mvn test bilen işlet.

## Mugallymyň sorap biljek soraglary

**MVC näme?** Model maglumatlary saklaýar, View olary görkezýär, Controller brauzerden gelen soragy işleýär.

**AJAX nähili işleýär?** JavaScript serwere sorag iberýär we jogap gelende sahypanyň gerekli bölegini täzeleýär. Gözleg JSON, teswir bolsa HTML alýar.

**Näme üçin hem brauzerde, hem serwerde barlag bar?** Brauzer ulanyja derrew duýduryş berýär. Serwer her gelen maglumaty özbaşdak barlaýar.

**Parol nähili saklanýar?** BCrypt parolyň heşini döredýär. Girişde ýazylan parol şol heş bilen barlanýar.

**CSRF näme üçin gerek?** Spring Security forma iberilende sessiýa degişli belgini barlaýar. Şeýlelikde başga saýtdan rugsatsyz iberilýän amallara garşy gorag döredýär.

**Daşarky açar näme?** Mysal üçin, answers.question_id soragyň questions.id belgisine salgylanýar. Bir soraga birnäçe jogap degişli bolup biler.

**Utuk nähili hasaplanýar?** Çap edilen makala 10, başga agzanyň halamagy 2, jogap berlen her aýratyn sorag 5, üstünlikli geçilen her aýratyn test 20 utuk berýär. Bir testiň gaýtalanýan synanyşyklary goşmaça utuk bermeýär.

**Işjeň agzalar nähili kesgitlenýär?** Açyk we görünýän sahypa 40 sekuntdan bir habar iberýär. Soňky 90 sekuntda habar beren agzalar görkezilýär. Penjire ýapylanda at biraz wagtlap sanawda galyp biler.

**Çäklendirmeler näme?** Bu ýerli okuw taslamasy. Testi döreden agza hem ony çözüp bilýär. PDF okuw netijesini görkezýär we resmi hünär şahadatnamasy hökmünde niýetlenmeýär. Mysal makalalaryň dili türkmençe, menýunyň dili aýratyn üýtgeýär.
