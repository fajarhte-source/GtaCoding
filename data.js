
// ===== KONFIGURASI =====
const VERSION='16';
const HOME='models/mobile_home.glb', ANIMS='models/tama_anims.json', ANIMV='15', ANIMS2='models/tama_anims_extra.json', ANIMV2='4', ANIMS3='models/tama_anims_party.json', ANIMV3='2', ANIMS4='models/tama_anims_pool.json', ANIMV4='1', ANIMS5='models/tama_anims_flirty.json', ANIMV5='1', ANIMS6='models/tama_anims_ngambek.json', ANIMV6='1', ANIMS7='models/tama_anims_ketik.json', ANIMV7='1', ANIMS8='models/tama_anims_makan.json', ANIMV8='1', ANIMS9='models/tama_anims_bicara.json', ANIMV9='1';   // naikkan ANIMV bila tama_anims.json berubah (tanpa ikut mengunduh ulang semua model)
// Karakter: harus berskeleton Mixamo (mixamorig:...) supaya animasi bisa dipakai bersama.
const CHARS={
  nami:{name:'Nami',model:'models/nami.glb',idle:'models/nami_idle.json'},
  and:{name:'Android 18',model:'models/and.glb',idle:'models/and_idle.json'},
  hinata:{name:'Hinata',model:'models/hinata.glb',idle:'models/hinata_idle.json'},
  tsunade:{name:'Tsunade',model:'models/tsunade.glb',idle:'models/tsunade_idle.json'},
  boa:{name:'Boa Hancock',model:'models/boa.glb',idle:'models/boa_idle.json'},
  sora:{name:'Sora',model:'models/sora.glb',idle:'models/sora_idle.json'}};
const BOUNDS={x0:-2.1,x1:2.4,z0:-0.8,z1:11.6};   // area rumah (dari bbox mobile_home.glb)
const ROOF_MODES=[['🏠 Atap potong',2.3],['🧱 Dinding rendah',1.1],['🏡 Atap penuh',99]];
const SPEED=1.0;                                  // kecepatan jalan (unit/detik)
// laju kebutuhan (per menit). Lapar: dasar ±9/jam saat bangun, ±2,4/jam saat tidur, lalu dikali aktivitas (foodMul di mood.js: jogging/joget ±2,5x).
// Normalnya makan 3x sehari (pagi, siang, malam): sekali makan +meal, camilan +snack.
const RATE={food:.15,foodSleep:.04,awayFloor:35,meal:65,snack:15,
  // ENERGI (per jam): dasar turun/naik sama untuk semua karakter; tidur yang sedang dilihat pemain lebih cepat; interaksi menambah lelah (x eD karakter x faktor mood)
  eDown:8,eSleep:15,eSleepLive:60,eLow:10,eWake:100,eTouch:1.2};
const MDR={ceria:.8,biasa:1,murung:1.3,ngambek:1.5};
// Siklus energi tetap: bangun turun RATE.eDown/jam sampai eLow lalu tidur, tidur naik sampai penuh. Beda tiap karakter lewat pengali:
// dn = kecepatan lelah saat bangun, up = kecepatan pulih saat tidur (kecil = tidur lebih lama), grog = mood turun kalau dibangunkan di luar jam bangun
const SLEEPP={nami:{dn:1.15,up:1.1,grog:5},and:{dn:.85,up:1.15,grog:7},hinata:{dn:1,up:.9,grog:4},tsunade:{dn:.95,up:1,grog:6},boa:{dn:1,up:.85,grog:10},sora:{dn:1,up:1,grog:4}};
const eR=k=>SLEEPP[k]||SLEEPP.sora;   // pengali kelelahan interaksi menurut mood
// ambang XP kedekatan per level (kumulatif): isi bar Lv1=100, Lv2=200, Lv3=300, Lv4=400, Lv5=500. XPTH_OLD dipakai migrasi data lama.
const XPTH=[0,100,300,600,1000,1500],XPTH_OLD=[0,50,140,280,480,750];
// titik aktivitas di rumah (x,z = posisi berdiri, yaw = arah hadap; 0 = menghadap +z)
const KIT={x:.7,z:6.85,yaw:Math.PI};                       // depan kompor
const FRIDGE={x:0,z:6.85,yaw:Math.PI};                    // depan kulkas
const SHELF={x:1.9,z:8.6,yaw:Math.PI/2};                   // depan rak buku (menghadap +x)
const EXS=[{x:-1.45,z:7.25,yaw:Math.PI},{x:.25,z:7.85,yaw:Math.PI}];   // lantai kosong untuk sit-up
// =======================
// ===== KEPRIBADIAN (angka kecil: w=peluang [jalan,duduk,melambai,diam,ke kamar], spd=kecepatan jalan, eD=boros energi, bed/wake=jam tidur/bangun, fav=dress favorit, gift=hadiah favorit) =====
const PER={
 nami:{spd:1.3,w:[.55,.1,.13,.06,0],eD:1.1,bed:22.5,wake:6.5,fav:'red_mini_dress',gift:'🍊',p:'Kamu Nami, wanita dewasa yang cerdas,birahi tinggi,genit dan jahil. Suka menggoda dengan rayuan mengundang syahwat, bercanda nakal, membuat pasangan tersipu, dan berfantasi. Kamu suka fantasi sex liar dan romantis,punya humor sex yang tajam. Jangan monoton, selalu variasikan cara bicara dan tunjukkan emosi secara alami.'.'},
 and:{spd:.9,w:[.2,.45,.04,.22,.05],eD:.6,bed:24,wake:7,fav:'maid_set',gift:'💍',p:'Kamu Android 18. Tenang, cool, agak sarkas dan blak-blakan, tapi diam-diam peduli dan hangat pada orang yang kamu percaya.'},
 hinata:{spd:.85,w:[.15,.15,.05,.2,.45],eD:1,bed:21.5,wake:6,fav:'weisss_dress',gift:'🌹',p:'Kamu Hinata. Lembut, pemalu, sopan, pendengar yang baik; kata-katamu menenangkan dan menyemangati.'},
 tsunade:{spd:.95,w:[.3,.35,.05,.3,0],eD:1,bed:23,wake:7,fav:'blue_dress',gift:'🍵',p:'Kamu Tsunade. Tegas, percaya diri, bijak dan berpengalaman, memberi nasihat yang jujur dan masuk akal. Humornya ringan dan jarang.'},
 boa:{spd:1,w:[.28,.3,.08,.25,.05],eD:1,bed:23,wake:7,fav:'none',gift:'🌹',p:'Kamu Boa Hancock. Anggun, percaya diri, berwibawa, sedikit sombong dan suka dimanja, tetapi memiliki sisi lembut dan penyayang.'},
 sora:{spd:1.05,w:[.32,.2,.1,.25,.13],eD:1,bed:22,wake:6.5,fav:'red_mini_dress',gift:'🍡',p:'Kamu Sora, perempuan dewasa berusia 24 tahun. Cerdas, tegas, mandiri, berani, dan punya rasa tanggung jawab tinggi. Kadang serius, tetapi hangat, romantis, dan peduli pada orang-orang terdekat. Kamu sudah dewasa dan dapat membangun hubungan setara dengan penghuni rumah lainnya.'}};
const LN={
nami:{hi:['Hai hai! 👋','Hehe, halo~ 😄','Ada apa nih? 😊'],pat:['Eh? Hehe, enak~ 😆','Rambutku berantakan! 😝'],hug:['Pelukan hangat! 🥰','Yey, peluk! 🤗'],gift:['Makasih ya! 💕','Wah, buat aku?! 😍'],fav:['INI FAVORITKU!! 😍','Kamu tahu seleraku banget! 💖'],sulk:['Hmph. Ke mana aja sih? 😤','Sana, aku lagi kesel! 😒'],back:['Kamu datang!! Aku kangen banget! 🥳','Yeay, akhirnya! Jangan lama-lama lagi ya! 💕'],miss:['Sepi nih… 🥺','Ayo ngobrol dong… 😞']},
and:{hi:['Hm. Hai.','Ada apa?','Oh, kamu.'],pat:['…Jangan berlebihan. Tapi ya… lumayan.','Hmph. Terserah.'],hug:['…Sekali ini saja. 😳','Hangat juga. Jangan bilang siapa-siapa.'],gift:['Hm. Boleh juga. Makasih.','Kamu tahu apa yang aku suka.'],fav:['…Ini bagus. Sangat bagus. 😌','Oke, aku suka. Jangan sombong dulu.'],sulk:['Pergi sana.','Aku nggak mau bicara sekarang.'],back:['Akhirnya muncul. …Aku nggak kangen, kok. 😶','Lama banget. Duduk sini, temani aku.'],miss:['…Sepi.','Hmph. Mana dia?']},
hinata:{hi:['A-ah, halo… 😊','H-hai…','Se-senang kamu datang…'],pat:['A-ah… m-malu… 😳','Hangat… terima kasih… 🥺'],hug:['E-eh?! …Hangat… 😳💕','A-aku… senang… 💕'],gift:['T-terima kasih… indah sekali… 🥹','U-untukku? Terima kasih… 💕'],fav:['A-aku suka sekali… 😭💖','Ini… sempurna… 🥹'],sulk:['…Aku sedikit sedih kamu pergi lama…','…Maaf, aku belum mau bicara…'],back:['K-kamu kembali… aku senang sekali… 🥹💕','Aku menunggumu… terima kasih sudah datang… 😭💖'],miss:['…Sepi sekali…','K-kapan dia datang ya… 🥺']},
tsunade:{hi:['Hm, halo.','Ada perlu apa?','Duduk, santai dulu.'],pat:['Hei! Berani kau… ya sudahlah. 😏','Hmph, lumayan.'],hug:['Hmm… kau ini manja juga. 😌','Baiklah, sebentar saja.'],gift:['Hm, perhatian juga kau.','Boleh juga. Terima kasih.'],fav:['Oh! Selera yang bagus! 😄','Hahaha, kau tahu seleraku!'],sulk:['Hmph. Baru ingat aku ada?','Jangan ganggu aku dulu.'],back:['Akhirnya datang juga. Kupikir kau lupa padaku. 😤','Lama sekali. Sini, aku kangen ngobrol.'],miss:['Hm. Sepi juga ya.','Mana anak itu…']},
boa:{hi:['Hm? Akhirnya kau datang juga.','Apa yang kau inginkan dariku?','Hmph, aku sedang tidak sibuk.'],pat:['B-berani sekali kau menyentuh rambutku! …Lanjutkan. 😳','Hmph, hanya karena kau yang melakukannya.'],hug:['E-eh?! Jangan salah paham… tapi jangan lepaskan dulu. 😳💕','Baiklah, hanya sebentar.'],gift:['Untukku? Tentu saja pilihan yang tepat. 💖','Hm, aku menerimanya. Terima kasih.'],fav:['Kau memang tahu cara menyenangkan permaisuri. 👑','Pilihan yang pantas untukku. 💖'],sulk:['Kau membuatku menunggu terlalu lama! 😤','Hmph! Aku tidak akan memaafkanmu semudah itu.'],back:['Akhirnya kau kembali! Jangan membuatku menunggu lagi. 💕','Aku tidak merindukanmu… mungkin sedikit. 😳'],miss:['Hmph, rumah ini terlalu sepi tanpamu.','Kapan kau akan datang menemuiku?']}};
const EX={nami:{hi:['Yo! Lagi apa nih? 😁','Hehe, ketahuan aku nganggur~ 😜','Eh, ada kamu! 😆'],pat:['Eh eh, jangan acak-acak rambutku~ 😄','Hmm, lagi senang nih aku! 😊'],hug:['Aww, hangat banget! 🥰','Hihi, erat banget pelukannya! 😆'],miss:['Hei… kapan main bareng lagi? 🥺','Aku nungguin lho~ 😔'],back:['Eh, kamu di sini! Sini sini, cerita! 🥰']},
and:{hi:['…Butuh sesuatu?','Hm. Santai saja.','Oh. Kamu lagi.'],pat:['…Tangan kamu hangat. Jangan berhenti. 😶','Hmph. Sekali lagi boleh.'],hug:['…Cukup. Eh, tunggu, sebentar lagi. 😳','Jangan bilang siapa-siapa ya.'],miss:['…Lama juga.','Tumben sepi.'],back:['Hmph. Akhirnya. Duduk.']},
hinata:{hi:['A-apa kabar… 😊','Eh, k-kamu di sini…','Se-selamat datang…'],pat:['M-malu… tapi aku suka… 😳','J-jangan berhenti… eh! 🥺'],hug:['A-aku… b-bahagia… 😳💕','H-hangat sekali… 🥹'],miss:['A-aku harap dia datang… 🥺','S-sepi… 😢'],back:['Aku senang… kamu kembali… 🥹']},
tsunade:{hi:['Ada perlu apa, nak?','Hm, kebetulan. Mau teh?','Duduk saja dulu.'],pat:['Ha! Berani juga kau. 😄','Hmm… tidak buruk.'],hug:['Hmph, manja. Tapi boleh. 😌','Hangat juga. Jangan lama-lama.'],miss:['Hm, sepi juga rumah ini.','Ke mana kau, bocah?'],back:['Nah, itu dia. Aku kangen ngobrol. 😊']}};
LN.sora={...LN.tsunade,hi:['Hai. Ada yang bisa kubantu?','Oh, kamu datang. 😊'],pat:['Hei, rambutku jadi berantakan.','Hmph… baiklah, sedikit saja.'],hug:['E-eh? Baiklah, sebentar saja.','Terima kasih… rasanya nyaman.'],gift:['Untukku? Terima kasih.','Wah, aku suka ini!'],fav:['Kamu ingat kesukaanku. Terima kasih! 💕'],sulk:['Aku sedang ingin sendiri dulu.','Jangan buatku menunggu terlalu lama.'],back:['Kamu kembali. Syukurlah.','Ayo, ceritakan apa yang terjadi.'],miss:['Rumah terasa sepi tanpamu.','Kapan kamu datang lagi?']};
EX.sora={...EX.tsunade,hi:['Oh, kamu di sini.','Ada kabar apa?'],pat:['Jangan terlalu berantakan, ya. 😅'],hug:['…Baiklah, aku tidak keberatan.'],miss:['Aku harap kamu segera kembali.'],back:['Akhirnya kamu kembali! 😊']};
for(const k in EX)for(const c in EX[k])LN[k][c].push(...EX[k][c]);
const GIFTS=[['🌹','Bunga'],['🍫','Cokelat'],['🧸','Boneka'],['💍','Cincin'],['🍊','Jeruk'],['🍵','Teh']];
const BARS=[['food','🍱 Makan'],['energy','💤 Tidur'],['fun','😊 Happy'],['hyg','🛁 Kebersihan'],['soc','💕 Sosial'],['love','❤️ Love']];
const BATH=[{x:.3,z:4.45,yaw:-Math.PI/2,t:'Cuci muka… 🚿'},{x:1.9,z:4.4,yaw:0,t:'Mandi dulu~ 🛁'}];   // titik di kamar mandi (dekat wastafel & shower)
// =======================
// ===== MODE BANYAK PENGHUNI: obrolan antar karakter ({n} = nama lawan bicara) & ikut joget =====
const TK={
nami:{go:['Hei {n}, lagi ngapain? 😄','{n}~ temenin aku dong! 😆','Eh {n}, tau nggak sih… 😝','{n}, sini sini, cerita! 😁'],re:['Hehe, iya iya~ 😁','Wah seru juga ya! 😆','Ih {n}, kamu ini! 😄']},
and:{go:['…{n}. Ada waktu?','Hm. {n}, sini sebentar.','{n}, jangan bengong.','Oh, {n}. Kebetulan.'],re:['Hm. Boleh.','…Terserah kamu.','Hmph. Lumayan.']},
hinata:{go:['A-ah, {n}… lagi apa? 😊','{n}… b-boleh aku di sini? 🥺','H-halo, {n}… 😳','{n}, a-apa kabar… 😊'],re:['I-iya… 😊','A-aku senang… 💕','T-terima kasih… 😳']},
tsunade:{go:['Hm, {n}. Sini, ngobrol sebentar.','{n}, sudah makan belum?','Hei {n}, kau terlalu tegang. 😏','{n}, duduk dulu sini.'],re:['Haha, benar juga.','Hmph, boleh juga.','Baiklah, baiklah. 😄']},
boa:{go:['{n}, kau boleh duduk di dekatku.','Hei {n}, temani aku sebentar.','Apa pendapatmu, {n}?'],re:['Tentu saja, aku memang selalu benar. 👑','Hm, kau cukup menyenangkan.','Baiklah, aku setuju. 💖']}};
const JD={nami:{y:['Ikut ikut! 💃','Joget bareng~ 🎵'],n:['Aku nonton dulu deh~ 😝']},and:{y:['…Baiklah, sebentar saja.','Hm. Oke.'],n:['Hm. Aku lihat saja.','…Lain kali.']},
hinata:{y:['A-aku ikut… 😳🎵','B-boleh ikut… 💕'],n:['A-aku malu… nonton saja 😳','M-maaf… aku lihat saja…']},tsunade:{y:['Hm, kenapa tidak. 😏','Ayo, sekali-kali.'],n:['Kalian saja. 😏','Pinggangku… lain kali.']},
boa:{y:['Tentu saja, aku akan menari dengan anggun. 👑','Baiklah, tunjukkan iramanya! 💃'],n:['Aku akan menonton dulu.','Aku sedang tidak ingin menari. 😌']}};

// Pola interaksi Sora: gunakan pola yang kompatibel dengan sistem karakter yang sudah ada.
TK.sora={go:['Hei {n}, lagi apa? Ngobrol yuk! 😊','{n}, mau latihan bareng nggak? 💪','Eh {n}, aku baru baca sesuatu yang menarik!','{n}, sini duduk dekat aku!'],re:['Hehe, boleh!','Wah, seru juga ya! 😄','Setuju! 😊']};
JD.sora={y:['Boleh, aku ikut! 💃','Ayo, joget bareng! 🎵'],n:['Aku nonton dulu ya, mau lihat gayanya. 😆','Nanti dulu, aku lagi latihan. 😅']};
