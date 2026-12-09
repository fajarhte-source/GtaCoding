// ---------- kehidupan karakter: level kedekatan, cerita yang terbuka, keluar ke halaman, hobi, reaksi cuaca ----------
// Dimuat sebelum ui.js (supaya tombol memakai versi yang sudah dibungkus) dan setelah brain/human/chat.
(function(){
  const LVN6=['Baru kenal','Teman','Sahabat','Orang terdekat','Kekasih','Istri'],TH=XPTH;   // XP minimal tiap level
  // Semua karakter, termasuk Sora (24 tahun), memakai jenjang kedekatan yang sama.
  const LV=k=>LVN6,MAXL=k=>6;
  const rnd=a=>a[Math.random()*a.length|0],today=()=>new Date().toDateString();

  // ===== CERITA YANG TERBUKA PER LEVEL (level 2..5), tiap cerita = beberapa balon ucapan =====
  const STY={
  nami:{2:['Eh, mau tahu mimpiku nggak? 😄','Aku mau menggambar peta seluruh dunia, lengkap dari ujung ke ujung! 🗺️'],
        3:['Dulu aku tinggal di desa kecil bareng kakakku, Nojiko 🍊','Mama Bellemere yang menanam pohon jeruk itu. Makanya aku cinta jeruk banget 🥺'],
        4:['Sebenarnya aku sering takut nggak bisa menyelesaikan petaku… 😔','Tapi kalau ada kamu di sini, rasanya aku pasti bisa! 💪'],
        5:['Kamu tahu nggak, rumah ini sekarang terasa seperti keluarga beneran buatku 🥹','Apa pun yang terjadi, aku di sisimu ya. Janji! 🍊💕']},
  and:{2:['…Aku sebenarnya suka tempat yang tenang.','Karena itu aku betah di sofa itu. Jangan bilang siapa-siapa.'],
       3:['…Dulu hidupku tidak seperti ini. Banyak hal yang tidak kupilih.','Sekarang aku punya keluarga. Itu… lebih dari cukup.'],
       4:['Kamu itu aneh. Tiap hari datang, tidak minta apa-apa.','…Aku mulai terbiasa. Jangan hilang tiba-tiba.'],
       5:['Hmph. Dengar baik-baik, aku hanya bilang sekali.','Kamu bagian dari keluarga ini. Aku akan menjaga rumah ini. Dan kamu.']},
  hinata:{2:['A-aku suka sekali menata bunga… 🌸','K-kalau sedang gugup, aku fokus ke bunga… itu menenangkan…'],
          3:['D-dulu aku sering merasa tidak percaya diri… 😳','Tapi ada seseorang yang membuatku ingin terus berusaha… dan sekarang kamu juga…'],
          4:['A-aku mau minta maaf… kadang aku diam saja saat kamu ngobrol… 🥺','Bukan karena tidak senang… hanya… aku malu mengatakannya.'],
          5:['K-kamu tahu… aku merasa jadi diriku sendiri kalau di dekatmu… 🥹','Terima kasih sudah menjadi keluargaku… 💕']},
  tsunade:{2:['Kau tahu aku dulu suka sekali berjudi? Hmph, jangan ditiru. 🎲','Nasibku selalu sial, tapi tetap saja seru. 😏'],
           3:['Aku pernah kehilangan orang-orang yang kusayang.','Itu sebabnya aku keras soal nyawa orang. Kau paham, kan?'],
           4:['Biasanya aku tidak banyak bercerita. Tapi denganmu entah kenapa mudah.','Mungkin karena kau pendengar yang baik, nak. 🍵'],
           5:['Dengar, nak. Rumah ini terasa hangat sejak ada kau.','Anggap saja aku bibimu yang cerewet. Sini, minum teh dulu. 🍶']},
  boa:{2:['Kau sadar sedang bicara dengan wanita tercantik di dunia, bukan? 👑','Wajar kalau kau gugup. Tenang saja, aku murah hati.'],
       3:['Aku tumbuh di pulau yang dihuni para wanita, bersama kedua adikku.','Kami saling menjaga. Aku bangga pada mereka. 💖'],
       4:['Sebenarnya… aku jarang percaya pada orang lain.','Tapi kau berbeda. Jangan sia-siakan kepercayaan itu.'],
       5:['Hmph… aku akui. Rumah ini terasa sempurna karena ada kau.','Kau keluargaku sekarang. Seorang permaisuri tidak melupakan keluarganya. 👑💕']},
  sora:{2:['Aku punya banyak tujuan yang ingin kucapai. Aku akan terus berlatih dan berkembang! 💪','Aku ingin membuktikan bahwa aku bisa berdiri dengan kemampuanku sendiri.'],
          3:['Keluarga dan masa laluku membentuk diriku yang sekarang.','Aku belajar untuk tetap kuat tanpa harus memendam semuanya sendiri.'],
          4:['Kadang aku terlihat selalu tegar, padahal aku juga butuh seseorang untuk bersandar.','Bersamamu, aku bisa menjadi diriku sendiri.'],
          5:['Aku mulai menyadari bahwa perasaanku padamu lebih dari sekadar teman.','Aku ingin kita mencoba menjalani hubungan ini bersama. ❤️'],
          6:['Aku bahagia bisa menjadi pasangan hidupmu.','Aku ingin terus membangun rumah dan masa depan bersama denganmu. 💍']}};
  Object.assign(STY.nami,{5:['Hei… aku mau jujur. Jantungku suka deg-degan kalau kamu datang 😳','Kamu itu orang paling spesial buatku. Beneran! 🍊💕'],
    6:['Kamu tahu nggak, rumah ini sekarang jadi rumah kita berdua 🥹','Aku mau jadi istrimu selamanya. Janji ya, jangan ke mana-mana! 💍💕']});
  Object.assign(STY.and,{5:['…Aku tidak pandai mengatakan ini. Tapi kamu spesial bagiku.','…Jangan tertawa. Aku serius. 😳'],
    6:['…Aku istrimu sekarang. Jangan salah paham, aku tidak menyesal.','Aku akan selalu di sisimu. Rumah ini, dan kamu. 💍']});
  Object.assign(STY.hinata,{5:['A-aku… suka kamu… 😳💕','M-maaf kalau tiba-tiba… tapi aku ingin kamu tahu… 🥹'],
    6:['A-aku bahagia sekali… bisa menjadi istrimu… 🥹💍','A-aku akan selalu menyambutmu pulang ke rumah ini… 💕']});
  Object.assign(STY.tsunade,{5:['Hmph… jangan salah paham. Tapi kau memang menarik.','Aku mulai menunggu kedatanganmu tiap hari. 😏'],
    6:['Kau tahu, sudah lama aku tidak merasa seutuh ini.','Sebagai istrimu, aku akan menjaga rumah ini, dan kau. Selamanya. 🍶💍']});
  Object.assign(STY.boa,{5:['Hmph… aku akui, hatiku condong padamu. 👑💕','Jangan membuatku mengucapkannya dua kali.'],
    6:['Aku kini istrimu, dan kau pendampingku. Permaisuri tidak pernah main-main. 👑💍','Aku akan mendampingimu sampai akhir. 💖']});
  const LUPR={sora:{5:'Jadi… sekarang kita resmi menjadi pasangan? Aku senang sekali. ❤️',6:'Aku sekarang istrimu. Mari kita jalani hidup bersama. 💍'},nami:{5:'Jadi… kita sekarang kekasih?! 🥰',6:'Aku sekarang istrimu! 💍🥹'},and:{5:'…Jadi kita kekasih sekarang. Hm.',6:'…Istrimu. Terserah, aku tidak menyesal. 💍'},
    hinata:{5:'K-kita sekarang… k-kekasih… 😳💕',6:'A-aku sekarang… istrimu… 🥹💍'},tsunade:{5:'Hm, jadi kita kekasih sekarang. 😏',6:'Hm, sekarang aku istrimu. Baiklah. 💍'},
    boa:{5:'Kita kini sepasang kekasih. Bersyukurlah. 👑💕',6:'Aku kini istrimu, permaisurimu. 👑💍'}};
  const LUP={nami:'Sekarang kita {l}! Yeay! 🥳',and:'…{l}, ya. Terserah kamu.',hinata:'K-kita sekarang… {l}… 😳💕',tsunade:'Hm, sekarang kita {l}. Bagus.',boa:'Kita kini {l}. Bersyukurlah. 👑',sora:'Sekarang kita {l}. Senang rasanya! 😊'};

  // ===== HOBI saat duduk, REAKSI CUACA, dan jalan-jalan di halaman =====
  const HB={nami:['Menghitung uang… 💰','Menggambar peta kecil 🗺️','Hmm, rute mana ya yang tercepat…'],
    and:['…Membaca majalah.','…Menikmati ketenangan.','…Diam sebentar.'],
    hinata:['Menyulam pelan… 🧵','Merapikan bunga di meja 🌷','Membaca buku kecil… 📖'],
    tsunade:['Menyeruput teh… 🍵','Memeriksa dokumen lama…','Teh atau sake ya… 🍶'],
    boa:['Mengagumi diri di cermin kecil 👑','Merapikan rambut… 💖','Hmph. Tidak ada yang secantik aku.'],
    sora:['Membaca buku strategi 📖','Mencatat sesuatu ✍️','Meregangkan tangan… nanti latihan!']};
  const WXR={nami:{hujan:'Hujan turun! Bau tanahnya enak ya ☔',badai:'Petir lagi! Aku nggak takut kok… kayaknya 😨',salju:'SALJU!! Ayo main di luar! ❄️😆',cerah:'Cerah lagi! Pas buat jalan-jalan ☀️',kabut:'Kabutnya tebal… kayak pulau misterius 🌫️'},
    and:{hujan:'…Hujan. Suaranya enak didengar.',badai:'…Petirnya berisik. Tetap di dalam.',salju:'…Salju. Lumayan indah.',cerah:'…Cerah. Mungkin keluar sebentar.',kabut:'…Kabut. Jarak pandang jelek.'},
    hinata:{hujan:'A-ah, hujan… suaranya menenangkan… ☔',badai:'P-petirnya… k-keras sekali… 😰',salju:'S-salju… cantik sekali… ❄️',cerah:'C-cerah… bunga-bunga pasti senang… ☀️',kabut:'K-kabutnya tebal… indah, tapi sedikit seram… 🌫️'},
    tsunade:{hujan:'Hujan. Waktunya teh hangat. 🍵',badai:'Badai. Jangan keluar rumah, bocah. ⛈️',salju:'Salju, ya. Dingin tapi bagus. ❄️',cerah:'Cerah. Udara segar, baik untuk badan.',kabut:'Kabut tebal. Hati-hati kalau keluar.'},
    boa:{hujan:'Hujan? Aku tidak mau rambutku basah. ☔',badai:'Petir… tidak akan menakutiku. …Mungkin. 👑',salju:'Salju putih… cocok dengan keanggunanku. ❄️👑',cerah:'Langit cerah, sesuai kecantikanku. ☀️',kabut:'Kabut… misterius dan anggun. 🌫️'},
    sora:{hujan:'Hujan, ya. Latihan di dalam saja. ☔',badai:'Petirnya kuat. Aku tetap tenang!',salju:'Salju! Boleh latihan di luar? ❄️',cerah:'Cerah! Waktunya latihan! ☀️',kabut:'Kabut tebal… latihan menyembunyikan diri nih. 🌫️'}};
  const OUTL={nami:{go:['Aku keluar sebentar ya, cari udara segar! 🌿','Jalan-jalan dulu, bye bye~ 👋'],pond:'Airnya jernih ya! Ada ikannya nggak ya? 🐟',bench:'Duduk di bangku sambil lihat awan ☁️',flowers:'Wah bunganya bagus-bagus! 🌼',stroll:'Muterin halaman dulu~ 🚶‍♀️',back:'Aku masuk lagi ya! Segar banget~ 😄',rush:'Aaa! Masuk masuk! ☔',dark:'Udah gelap, masuk ah~ 🌙'},
    and:{go:['…Aku keluar sebentar.'],pond:'…Tenang di sini.',bench:'…Duduk sebentar. Angin enak.',flowers:'…Bunganya lumayan.',stroll:'…Jalan sedikit.',back:'…Sudah cukup. Masuk.',rush:'…Masuk.',dark:'…Gelap. Masuk.'},
    hinata:{go:['A-aku ke halaman sebentar… 🌸'],pond:'A-airnya jernih… indah… 🥹',bench:'D-duduk di sini… tenang sekali…',flowers:'B-bunganya wangi… 🌷',stroll:'J-jalan-jalan sedikit…',back:'A-aku kembali… segar sekali… 😊',rush:'A-ah! M-masuk! ☔',dark:'S-sudah gelap… masuk dulu… 🌙'},
    tsunade:{go:['Keluar sebentar. Udara segar bagus untuk tubuh.'],pond:'Kolam kecil, tapi menenangkan.',bench:'Duduk dulu. Pinggangku butuh istirahat. 😏',flowers:'Bunga-bunga ini terawat juga.',stroll:'Jalan sebentar, olahraga ringan.',back:'Cukup. Waktunya masuk, minum teh. 🍵',rush:'Masuk, sebelum basah kuyup.',dark:'Sudah gelap. Masuk.'},
    boa:{go:['Aku akan berjalan di halaman. Jangan ikuti. 👑'],pond:'Cermin air yang cukup layak untukku. 💖',bench:'Bangku ini cukup layak kududuki. 👑',flowers:'Bunga pun iri padaku. 💐',stroll:'Halaman ini cukup layak kulewati.',back:'Cukup. Aku masuk. 💖',rush:'Cuaca merusakku! Masuk! ☔👑',dark:'Sudah gelap. Masuk.'},
    sora:{go:['Aku keluar sebentar, cari udara segar! 🌿'],pond:'Tenang di sini. Bagus buat berpikir.',bench:'Istirahat sebentar sambil berpikir… 📖',flowers:'Bunganya cantik! 🌸',stroll:'Lari-lari kecil keliling halaman! 🏃‍♀️',back:'Sudah cukup latihan. Masuk! 😊',rush:'Masuk dulu! ☔',dark:'Sudah gelap, masuk dulu 🌙'}};
  const ACT={nami:{pond:.3,stroll:.3,flowers:.25,bench:.15},and:{bench:.5,stroll:.25,pond:.15,flowers:.1},hinata:{flowers:.5,pond:.2,bench:.15,stroll:.15},
    tsunade:{bench:.5,pond:.2,stroll:.2,flowers:.1},boa:{stroll:.4,bench:.3,flowers:.2,pond:.1},sora:{stroll:.35,pond:.2,bench:.2,flowers:.25}};

  // denah halaman: pintu di dinding ujung rumah (x=.4, z≈11.85), bangku di sisi timur, kolam di depan sebelah barat
  const DIN=[.4,11.35],DC=[.4,11.85],DO=[.4,12.55],GYY=-.26,PXY=[-2.7,13.9],OB={x:4.82,z:7.9,top:.215,yaw:-Math.PI/2,out:true},OBAP=[4.25,7.9];
  const ROUTE={stroll:[[2.4,13.7],[4.3,13.4],[4.3,11.0],[4.2,8.9]],
    bench:[[2.4,13.7],[4.3,13.4],[4.3,11.0],[4.2,8.6]],
    flowers:[[2.4,13.7],[4.3,13.4],[4.3,11.0],[4.3,6.6],[4.9,5.3],[4.9,4.2],[4.3,3.4]],
    pond:[[-.6,13.5],[-1.25,13.9]]};
  const WIN=[[6.8,9.5,'m'],[10.5,12,'n'],[15,17.5,'a'],[17.5,19,'e']];   // jendela waktu keluar (jam)

  // ===== LEVEL KEDEKATAN =====
  const bondLv=c=>{const x=c.C.xp||0;let l=1;for(let i=1;i<TH.length;i++)if(x>=TH[i])l=i+1;return Math.min(l,MAXL(c.k))};
  const xpGain=(c,n,src)=>{if(!c||!c.C||n<=0)return;if(window.BOND){n=BOND.gain(c,n,src);if(n<=0)return}const l0=bondLv(c);c.C.xp=(c.C.xp||0)+n;const l1=bondLv(c);if(l1>l0)c.C.lvUp={lv:l1,at:Date.now()}};   // lewat BOND: anti-spam & pengali pemulihan
  window.bondLv=bondLv;


  // ===== SHIFT MALAM: di jam tidur pun karakter bangun kalau diajak berinteraksi, lalu tertidur lagi bila 5 menit sepi =====
  const WAKE={nami:['Hm? Eh, kamu… aku bangun nih 🥱','Aduh ngantuk… tapi ya udah, ada apa? 😪'],and:['…Ini jam tidur, tahu. …Ada apa?','Hmph. Aku bangun. Cepat bilang.'],
    hinata:['E-eh? A-aku terbangun… ada apa? 🥺','H-halo… maaf, masih mengantuk… 😪'],tsunade:['Hm… jam segini? Ada apa?','Ngh… baiklah, aku bangun. Ada perlu apa?'],
    boa:['Kau membangunkanku… semoga alasannya penting. 👑','Hmph… baiklah, aku bangun. 😪'],sora:['Hm? Aku bangun… ada apa? 🥱','Ngantuk sih… tapi aku temani, ya. 😪']};
  // bangun paksa: dipanggil saat energi <10% = dianggap pemaksaan (mood & kedekatan turun). Di atas 10% aman.
  const FWK={nami:['Hhh… aku capek banget… kenapa dibangunin? 😣','Nggg… aku belum istirahat cukup… 😮‍💨'],and:['…Aku kelelahan. Jangan paksa aku. 😤','Hmph. Aku butuh tidur. Ini keterlaluan.'],
    hinata:['A-aku masih sangat lelah… maaf… 🥺','H-huhu… aku belum cukup tidur… 😣'],tsunade:['Aku kelelahan. Ini memaksa namanya. 😒','Ngh… aku butuh istirahat, tahu.'],
    boa:['Kau memaksaku bangun saat selelah ini? Berani sekali. 👑','Hmph… aku belum selesai beristirahat. 😤'],sora:['Aku capek banget… jangan dipaksa dong. 😣','Huft… padahal masih ngantuk berat… 😮‍💨']};
  window.FWK=FWK;
  const canWake=()=>(S.st==='sleep'||S.nap)&&S.st!=='faint';
  window.wakeUp=wakeUp;
  function wakeUp(speak){const low=st.energy<RATE.eLow;C.li=Date.now();C.wk=Date.now();C.sl=0;S.nap=0;S.talk=0;setState('idle',4);
    let f=null;if(low&&window.BOND)f=BOND.force(CTX);
    if(f&&f.counted){const F=BOND.FW;C.sulk=Date.now()+F.sulk;C.mur=Date.now()+(f.fw>=F.mood?F.mur:F.mur1);st.soc=clamp(st.soc-12);st.love=clamp(st.love-3);
      showToast(f.drop?'💔 Kedekatan dengan '+CHARS[key].name+' turun satu level<br><small>Dia dibangunkan paksa berulang kali saat kelelahan</small>':'😣 '+CHARS[key].name+' dibangunkan paksa saat kelelahan<br><small>Mood & kedekatan turun ('+Math.round(f.fw*10)/10+'/'+F.drop+')</small>')}
    else if(!low){st.soc=clamp(st.soc+3);if(window.MOOD)MOOD.groggy(CTX)}
    if(speak){gest('stretch');say(rnd(low?(FWK[key]||FWK.tsunade):(WAKE[key]||WAKE.tsunade)),3800)}}
  {const s0=sleeping;sleeping=function(msg){if(canWake()){wakeUp(true);return true}return s0(msg)}}   // ketukan pertama membangunkan, ketukan berikutnya diproses biasa
  document.addEventListener('visibilitychange',()=>{if(document.hidden||!window.RES)return;const n=Date.now();
    RES.forEach(r=>{const gap=(n-(r.C.t||n))/36e5;if(!(gap>.004))return;const a=awayEnergy(r.C.st.energy,gap,r.C.zz,r.C.key);r.C.st.energy=a.e;r.C.zz=a.z?1:0;r.C.t=n;
      if(!a.z)withCtx(r,()=>{if(S.st==='sleep'||S.nap){S.nap=0;setState('idle',2)}})})});   // tab tersembunyi = tidak terlihat: pakai laju ditinggal
  const awakeGrace=()=>isNight()&&C.wk&&C.li>=C.wk&&Date.now()-C.li<300000;   // sedang "begadang" menemani: jangan tidur dulu

  // bungkus fungsi lama (dipanggil lewat nama global, jadi cukup ditimpa)
  {const t0=touch;touch=function(n=1){window.BOND&&BOND.touch(CTX);xpGain(CTX,.8*n,'i');return t0(n)}}
  {const cs=csend;csend=function(text){const c=FOCUS;if(c&&(text||'').trim())withCtx(c,()=>{if(canWake())wakeUp(false)});if(c&&(text||'').trim())window.BOND&&BOND.touch(c);if(c&&(text||'').trim()&&Date.now()-(c.xcd||0)>15000){c.xcd=Date.now();xpGain(c,2,'i')}return cs(text)}}
  {const p0=poke;poke=function(){p0();const lv=bondLv(CTX);if(lv>=3&&!S.snap&&S.st!=='sleep'&&!S.nap&&Math.random()<.3){const L=STY[key]&&STY[key][2+(Math.random()*(lv-2)|0)];if(L)say(rnd(L),3800)}}}
  {const w0=where;where=function(){const q=holder.position;return outsideP(q)?'halaman luar rumah':w0()}}
  for(const n of ['sleepBtn','bathBtn','playBtn']){const f=window[n];window[n]=function(){if(S.out){say('Nanti dulu, aku lagi di luar~ 🌿');return}return f()}}
  {const h0=humanCtx;humanCtx=function(){let s=h0(),lv=bondLv(CTX);s+=' Level kedekatan di game hanyalah penanda progres, BUKAN syarat untuk bersikap akrab: sejak level berapa pun kamu boleh hangat, mesra, genit, dan romantis sesuai kepribadianmu (tetap tidak vulgar), dan jangan menyebut nama atau angka level dalam ucapanmu.';
    if(lv===5)s+=' Kamu dan pemain sudah berstatus kekasih: bersikap romantis, manis, dan penuh perhatian sesuai kepribadianmu; boleh lebih berani dan sensual, tetapi tidak perlu vulgar atau eksplisit.';
    if(lv===6)s+=' Kamu adalah istri pemain: hangat, penuh kasih, romantis, dan setia sesuai kepribadianmu; boleh lebih berani dan sensual, tetapi tidak perlu vulgar atau eksplisit.';
    const lines=[];for(let i=2;i<=lv;i++)if(STY[key]&&STY[key][i])lines.push(STY[key][i].join(' '));
    if(lines.length)s+=' Cerita tentang dirimu yang sudah boleh kamu singgung (jangan diulang persis, singgung seperlunya): '+lines.join(' | ')+'.';
    if(S.out)s+=' Saat ini kamu sedang berada di halaman luar rumah ('+(S.oact||'jalan-jalan')+').';
    try{s+=' Cuaca di dunia game sekarang: '+YARD.wx()+', waktu: '+YARD.tm()+'.'}catch(e){}return s}}
  const outsideP=q=>q.z>11.95||q.x>2.65||q.x<-2.4||q.z<-1.1;

  // ===== UI: lencana level, panel cerita, toast =====
  const css=document.createElement('style');css.textContent=`
#bond{flex:1 1 100%;background:rgba(20,24,48,.75);border-radius:10px;padding:4px 8px;font-size:11px;font-weight:800;display:flex;align-items:center;gap:8px;cursor:pointer}
#bond i{flex:1;height:6px;border-radius:4px;background:rgba(255,255,255,.18);overflow:hidden}#bond i b{display:block;height:100%;width:0;background:#ffd24d;transition:width .5s}
#lvt{position:fixed;left:50%;top:calc(110px + env(safe-area-inset-top,0px));transform:translate(-50%,-20px);background:rgba(255,95,162,.95);color:#fff;padding:10px 16px;border-radius:16px;font-weight:800;font-size:14px;text-align:center;z-index:30;opacity:0;pointer-events:none;transition:all .5s;max-width:86vw;box-shadow:0 6px 20px rgba(0,0,0,.5)}
#lvt.on{opacity:1;transform:translate(-50%,0)}
#bp{display:none;position:fixed;inset:0;z-index:12;background:rgba(10,12,28,.85);align-items:center;justify-content:center;padding:16px}
#bp .box{background:#1b1f3a;border-radius:16px;padding:16px;display:flex;flex-direction:column;gap:10px;width:min(360px,100%);max-height:80vh;overflow-y:auto}
#bp .st{background:rgba(255,255,255,.07);border-radius:12px;padding:8px 10px;font-size:13px;line-height:1.45}#bp .st small{opacity:.7;display:block;font-weight:800;margin-bottom:2px}`;
  document.head.appendChild(css);
  const bars=$('bars'),mt=$('mt'),bond=document.createElement('div');
  bond.id='bond';bond.innerHTML='<span>⭐</span><i><b></b></i><span></span>';
  const bondLabel=bond.querySelector('span'),bondFill=bond.querySelector('i b'),bondXp=bond.querySelectorAll('span')[1];
  if(bars){if(mt&&mt.parentNode===bars)bars.insertBefore(bond,mt);else bars.appendChild(bond)}
  const toast=document.createElement('div');toast.id='lvt';document.body.appendChild(toast);let tT=0;
  const showToast=window.showToast=h=>{toast.innerHTML=h;toast.classList.add('on');clearTimeout(tT);tT=setTimeout(()=>toast.classList.remove('on'),4200)};
  const bp=document.createElement('div');bp.id='bp';bp.innerHTML='<div class="box"><b></b><small style="opacity:.8"></small><div style="display:flex;flex-direction:column;gap:8px"></div><button class="q">Tutup</button></div>';document.body.appendChild(bp);
  const bpTitle=bp.querySelector('b'),bpSummary=bp.querySelector('small'),bpList=bp.querySelector('.box div'),bpClose=bp.querySelector('button');
  bpClose.onclick=()=>{bp.style.display='none'};bp.onclick=e=>{if(e.target===bp)bp.style.display='none'};
  bond.onclick=()=>{const c=FOCUS;if(!c)return;const lv=bondLv(c),k=c.k,x=Math.floor(c.C.xp||0),nx=lv<MAXL(k)?TH[lv]:null;
    bpTitle.textContent='⭐ Kedekatan dengan '+CHARS[k].name+': '+LV(k)[lv-1]+' (Lv'+lv+'/'+MAXL(k)+')';
    bpSummary.textContent=(c.C.aiLast?'Keputusan terakhir: '+c.C.aiLast+'  ·  ':'')+(nx?('XP '+x+' / '+nx+' — makin sering ngobrol, elus, peluk, kasih hadiah & ajak joget, makin cepat naik.'):'Level maksimal! Kalian sudah menjadi pasangan suami istri. 💍');
    if(window.BOND&&BOND.div(c)>1)bpSummary.textContent+='  ·  Ada bekas luka setelah menurun: XP masuk dikali '+(1/BOND.div(c)).toFixed(2)+'.';
    bpList.innerHTML=Array.from({length:MAXL(k)-1},(_,i)=>i+2).map(n=>lv>=n?'<div class="st"><small>🔓 Lv'+n+' · '+LV(k)[n-1]+'</small>'+STY[k][n].join('<br>')+'</div>':'<div class="st"><small>🔒 Dibuka di Lv'+n+' · '+LV(k)[n-1]+'</small>…</div>').join('');
    bp.style.display='flex'};
  function badge(){const c=FOCUS;if(!c)return;const lv=bondLv(c),x=c.C.xp||0,p=lv<MAXL(c.k)?(x-TH[lv-1])/(TH[lv]-TH[lv-1]):1;
    if(bars&&bond.parentNode!==bars)bars.appendChild(bond);
    bondLabel.textContent='⭐ Lv'+lv+' '+LV(c.k)[lv-1];bondFill.style.width=Math.max(0,Math.min(1,p))*100+'%';bondXp.textContent=lv<MAXL(c.k)?Math.floor(x)+'/'+TH[lv]:'MAX'}

  // ===== CERITA: dibawakan sendiri oleh karakter saat santai =====
  const canTalk=()=>(S.st==='idle'||S.st==='sit')&&!S.snap&&!S.nap&&!(S.bath>0)&&!(S.talk>now)&&!(S.look>now)&&!sulking()&&!(chatOn&&CTX===FOCUS);
  function tell(c,lv){const L=STY[c.k]&&STY[c.k][lv];if(!L)return;const n=L.length;withCtx(c,()=>{S.talk=now+n*4.8;S.stCd=now+30});
    L.forEach((t,i)=>setTimeout(()=>withCtx(c,()=>{if(S.st==='sleep'||S.nap||S.out&&S.st==='walk')return;if(i===0){gest('look');lookCam(2)}say(t,4300)}),i*4800))}

  // ===== JALAN-JALAN KE HALAMAN =====
  const pickAct=()=>{const w=Object.assign({},ACT[key]||ACT.tsunade);if(taken(OB))delete w.bench;let r=Math.random()*Object.values(w).reduce((a,b)=>a+b,0);for(const k in w){r-=w[k];if(r<=0)return k}return'stroll'};
  function startOut(force){const a=(force&&!(force==='bench'&&taken(OB)))?force:pickAct(),L=OUTL[key]||OUTL.tsunade;{const Q=C.od&&C.od.d===today()?C.od:(C.od={d:today(),w:{}});Q.n=(Q.n||0)+1}
    S.out=1;S.outside=false;S.homing=0;S.trail=[];S.oact=a;
    const W=(p,o)=>({t:'walk',x:p[0],z:p[1],o:1,tr:1}),q=[{t:'say',txt:rnd(L.go)},{t:'inpath',x:DIN[0],z:DIN[1]},{t:'walk',x:DC[0],z:DC[1]},{t:'set',gy:GYY,out:true},{t:'walk',x:DO[0],z:DO[1],o:1,tr:1}];
    ROUTE[a].forEach((p,i)=>{q.push(W(p));if(a==='stroll'&&i===1)q.push({t:'idle',sec:3,g:'stretch',say:L.stroll})});
    if(a==='pond')q.push({t:'face',x:PXY[0],z:PXY[1]},{t:'idle',sec:7,g:'look',say:L.pond},{t:'idle',sec:8,g:'hum'});
    else if(a==='flowers')q.push({t:'idle',sec:7,g:'look',say:L.flowers},{t:'walk',x:4.6,z:3.0,o:1,tr:1},{t:'idle',sec:8,g:'hum'});
    else if(a==='bench')q.push({t:'walk',x:OBAP[0],z:OBAP[1],o:1,tr:1},{t:'sit',sec:28+Math.random()*18,say:L.bench});
    else q.push({t:'idle',sec:3,g:'look'});
    q.push({t:'home'});S.oq=q;S.t=S.dur;outNext()}
  function endOut(){S.out=false;S.outside=false;S.gy=0;S.oq=null;S.homing=0;S.trail=null;S.snap=null}
  window.outNext=function(){
    if(!S.out)return false;
    const q=S.oq;if(!q){endOut();return false}
    if(!S.homing&&(st.energy<18||st.food<12)){q.length=0;q.push({t:'say',txt:(OUTL[key]||OUTL.tsunade).dark},{t:'home'})}
    for(let guard=0;guard<30;guard++){
      const s=q[0];if(!s){endOut();setState('idle',2);return true}
      const p=holder.position;
      switch(s.t){
        case 'say':q.shift();say(s.txt,3300);continue;
        case 'set':q.shift();S.gy=s.gy;S.outside=s.out;continue;
        case 'face':q.shift();holder.rotation.y=Math.atan2(s.x-p.x,s.z-p.z);continue;
        case 'inpath':{const t=nearFree(s.x,s.z,1.5),pa=t&&findPath(p.x,p.z,t[0],t[1]);if(!pa){endOut();setState('idle',2);return true}
          q.shift();S.play=0;goPath(pa,outNext,1);return true}
        case 'walk':{if(Math.hypot(s.x-p.x,s.z-p.z)<.22){q.shift();if(s.tr&&S.trail)S.trail.push([s.x,s.z]);continue}
          if(!S.outside&&s.o){q.unshift({t:'inpath',x:DIN[0],z:DIN[1]},{t:'walk',x:DC[0],z:DC[1]},{t:'set',gy:GYY,out:true});continue}   // teleport/menyimpang: lewat pintu dulu
          S.play=0;walkTo(s.x,s.z,outNext,1);return true}
        case 'idle':q.shift();setState('idle',s.sec);if(s.g)gest(s.g);if(s.say)say(s.say,3600);return true;
        case 'sit':{q.shift();if(taken(OB))continue;enterSpot(OB,'sit',s.sec,OBAP,()=>{if(s.say)say(s.say,3600)});return true}
        case 'home':{q.shift();S.homing=1;const back=[];for(let i=(S.trail||[]).length-1;i>=0;i--)back.push({t:'walk',x:S.trail[i][0],z:S.trail[i][1],o:1});
          back.push({t:'walk',x:DO[0],z:DO[1],o:1},{t:'walk',x:DC[0],z:DC[1]},{t:'set',gy:0,out:false},{t:'walk',x:DIN[0],z:DIN[1]},{t:'say',txt:(OUTL[key]||OUTL.tsunade).back},{t:'end'});
          q.unshift(...back);continue}
        case 'end':q.shift();endOut();setState('idle',3);return true}
      q.shift()}
    return true};
  function outOK(){if(S.out||!window.YARD)return false;const tm=YARD.tm(),wx=YARD.wx();
    if(tm==='malam'||wx==='hujan'||wx==='badai'||wx==='salju'||wx==='kabut'||isNight())return false;
    return !(st.energy<35||st.food<25||st.hyg<20||sulking()||(chatOn&&CTX===FOCUS)||S.talk>now)}
  window.goOut=function(){
    if(!outOK())return 0;
    const h=YARD.hour(),w=WIN.find(x=>h>=x[0]&&h<x[1]);if(!w)return 0;
    const d=today(),Q=C.od&&C.od.d===d?C.od:(C.od={d,w:{}});if(!YARD.manual()&&Q.w[w[2]])return 0;
    if(RES.filter(o=>o.S.out).length>=Math.max(1,Math.ceil(RES.length/2)))return 0;
    if(Math.random()>.35)return 0;Q.w[w[2]]=1;startOut();return 1};
  function rushHome(c,why){withCtx(c,()=>{if(!S.out||S.homing)return;
    if(!S.outside){endOut();setState('idle',2);return}
    S.oq=[{t:'say',txt:(OUTL[key]||OUTL.tsunade)[why]},{t:'home'}];S.homing=1;if(S.st!=='walk')S.t=S.dur})}

  // ===== DETAK KEHIDUPAN (tiap 0,5 detik) =====
  let lastKey='',lastWx='cerah';
  function tick(){if(!window.YARD||!RES.length||!FOCUS)return;const dt=.5,k=YARD.wx()+'|'+YARD.tm(),wx=YARD.wx(),tm=YARD.tm(),changed=lastKey&&k!==lastKey&&wx!==lastWx;
    const prevWx=lastWx;lastKey=k;lastWx=wx;
    for(const c of RES)withCtx(c,()=>{
      if(C.xp==null)C.xp=Math.round(st.love*1.2);if(c.ll==null)c.ll=st.love;if(C.lvx==null)C.lvx=bondLv(c);
      if(window.BOND)BOND.step(c);
      if(C.xd!==today()){C.xd=today();xpGain(c,5,'p')}
      const d=st.love-c.ll;c.ll=st.love;if(d>0)xpGain(c,d*.6,'p');
      if(c===FOCUS&&!document.hidden)xpGain(c,dt/60*.25,'p');
      const lv=bondLv(c);
      if(lv>C.lvx){const pk=C.lvpk||0,fresh=lv>pk;for(let n=Math.max(C.lvx,pk)+1;n<=lv;n++)(C.pend=C.pend||[]).push(n);C.lvx=lv;if(fresh)C.lvpk=lv;   // cerita hanya untuk level yang belum pernah dicapai
        showToast(fresh?'⭐ Kedekatan dengan '+CHARS[key].name+' naik!<br><small>'+LV(key)[lv-1]+(STY[key][lv]?' · cerita baru terbuka 🔓':'')+'</small>':'💞 Kedekatan dengan '+CHARS[key].name+' pulih<br><small>Kembali ke '+LV(key)[lv-1]+'</small>');
        if(canTalk()||S.st==='sit'){gest('cheer');say(fresh?((LUPR[key]&&LUPR[key][lv])||(LUP[key]||LUP.tsunade).replace('{l}',LV(key)[lv-1].toLowerCase())):rnd(LN[key].back||LN[key].hi),4200);S.stCd=now+9}}
      else if(lv<C.lvx){C.lvx=lv;showToast('💔 Kedekatan dengan '+CHARS[key].name+' menurun<br><small>'+LV(key)[lv-1]+' · lama tidak berinteraksi</small>');ev('a','merasa kedekatan dengan pemain menurun karena lama tidak berinteraksi');
        if(canTalk()||S.st==='sit'){say(rnd(LN[key].miss||LN[key].sulk||LN[key].hi),4200);S.stCd=now+9}}
      // keluar halaman: batalkan kalau cuaca/waktu memburuk, atau terdeteksi teleport ke dalam rumah
      if(S.out){const q=holder.position;
        if(!S.homing&&(wx==='hujan'||wx==='badai'||wx==='salju'||wx==='kabut'))rushHome(c,'rush');
        else if(!S.homing&&tm==='malam')rushHome(c,'dark');
        if(S.outside&&q.z<11.4&&q.x>-2.2&&q.x<2.5&&!S.snap)endOut()}
      // cerita yang baru terbuka / sesekali diulang
      if(canTalk()&&now>(S.stCd||0)&&!S.out){
        if(C.pend&&C.pend.length&&STY[key][C.pend[0]]){tell(c,C.pend.shift());return}
        if(lv>=3&&now>(S.rpCd=S.rpCd||now+240)&&Math.random()<.04){S.rpCd=now+300+Math.random()*300;tell(c,2+(Math.random()*(lv-1)|0));return}}
      // hobi saat duduk
      if(S.st==='sit'&&!S.out&&canTalk()&&now>(S.hbCd||0)){S.hbCd=now+30+Math.random()*40;if(Math.random()<.7)say(rnd(HB[key]||HB.tsunade),3200)}
      // komentar cuaca
      if(changed&&!S.out&&canTalk()&&WXR[key]&&WXR[key][wx]&&(wx!=='cerah'||['hujan','badai','salju','kabut'].includes(prevWx))&&Date.now()-(C.wxc||0)>60000){
        C.wxc=Date.now();const cc=c,msg=WXR[key][wx];setTimeout(()=>withCtx(cc,()=>{if(canTalk()||S.st==='sit')say(msg,3800)}),800+Math.random()*5000)}});
    badge()}

  // ===== OTAK AI: model bahasa memilih aktivitas saat waktu luang (refleks tetap aturan lokal: lapar, kotor, tidur, jam makan) =====
  const AIK='tm_aibrain';let aiBusy=0,aiFail=0;
  const aiOn=()=>{try{return localStorage.getItem(AIK)==='1'}catch(e){return false}};
  const aib=document.createElement('button');aib.className='q';aib.id='aib';$('top').insertBefore(aib,$('tp'));
  const aiBtn=()=>{aib.textContent='🧠';aib.style.opacity=aiOn()?1:.45;aib.title='Otak AI: '+(aiOn()?'aktif (Claude/Gemini memilih aktivitas karakter)':'mati (pakai aturan lokal)')};
  aib.onclick=()=>{try{localStorage.setItem(AIK,aiOn()?'0':'1')}catch(e){}aiBtn();aiFail=0;
    if(aiOn()){let k='';try{k=localStorage.getItem(kName())||''}catch(e){}showToast(k?'🧠 Otak AI aktif<br><small>Karakter memutuskan aktivitasnya sendiri</small>':'🧠 Otak AI aktif, tapi API key belum diisi<br><small>Ketuk ⚙ untuk mengisinya</small>')}};
  aiBtn();
  function aiOptions(){const o=[],h=hr();
    o.push(['jalan','jalan-jalan keliling rumah']);
    if(SEATS.some(x=>x.k==='sofa'&&!taken(x)))o.push(['sofa','duduk santai di sofa ruang tamu']);
    if(SEATS.some(x=>x.k==='kursi'&&!taken(x)))o.push(['kursi','duduk di kursi meja makan']);
    if(st.food<88)o.push(['makan','makan atau ngemil di meja makan']);
    if(st.hyg<88)o.push(['mandi','mandi atau bersih-bersih']);
    if((st.energy<20||h>=21)&&!awakeGrace()&&!stayUp())o.push(['tidur','tidur atau rebahan di kasur']);   // siklus: tidur saat energi menipis (bukan sejak <70)
    o.push(['kamar','ke kamar tidur sebentar']);
    if(RES.length>1)o.push(['temui','menghampiri teman serumah untuk ngobrol']);
    if(outOK()&&YARD.tm()!=='malam'){o.push(['keluar_jalan','jalan-jalan keliling halaman'],['keluar_kolam','melihat kolam di halaman'],['keluar_bunga','menikmati bunga di halaman']);if(!taken(OB))o.push(['keluar_bangku','duduk di bangku taman'])}
    if(h>=9&&SEATS.some(x=>x.k==='sofa'&&!taken(x)))o.push(['nonton','nonton TV di sofa ruang tamu']);
    if(st.food<80&&st.food>=25)o.push(['camilan','mengambil camilan dari kulkas']);
    if(st.food<85&&!(h>=21||h<5))o.push(['masak','memasak sesuatu di dapur lalu memakannya']);
    if(h>=6&&h<22)o.push(['baca','membaca buku di depan rak buku']);
    o.push(['berdoa','berdoa atau menenangkan diri sebentar']);
    if(st.energy>35&&h>=6&&h<21)o.push(['jogging','berolahraga lari-lari kecil keliling rumah'],['situp','berolahraga sit-up di lantai'],['senam','senam aerobik (gerakan dansa olahraga) di lantai kosong']);
    if(h>=8&&h<21)o.push(['telepon','menelepon seseorang sebentar']);
    if(A.phone_walk&&h>=8&&h<21)o.push(['telepon_jalan','menelepon sambil jalan keliling rumah']);
    if(A.typing&&OFF.typing&&h>=7&&h<23&&SEATS.some(x=>x.k==='kursi'&&!taken(x)))o.push(['ngetik','mengetik di laptop di meja makan']);
    o.push(['regang','meregangkan badan'],['senandung','bersenandung kecil'],['diam','berdiam melamun sebentar']);return o}
  function runAct(P){const a=(window.isSick&&isSick()&&['jogging','situp','senam'].includes(P.act))?'sofa':P.act;let ok=true;S.play=0;S.speed=1;
    switch(a){
      case 'jalan':ok=wander(1);break;
      case 'sofa':ok=sitSomewhere(8+Math.random()*8,'sofa');break;
      case 'kursi':ok=sitSomewhere(8+Math.random()*8,'kursi');break;
      case 'makan':eatAt('Makan dulu~ 🍙');break;
      case 'mandi':goBath();break;
      case 'tidur':goSleep();break;
      case 'kamar':goPlace(-.08,.62);break;
      case 'temui':ok=socialize();break;
      case 'regang':gest('stretch');setState('idle',3.3);break;
      case 'senandung':gest('hum');setState('idle',3.3);break;
      case 'diam':if(hasClip('change_pose')&&Math.random()<.5)act('pose',16+Math.random()*2,()=>setState('idle',2));else setState('idle',4+Math.random()*4);break;   // melamun: kadang ganti-ganti pose santai
      case 'masak':ok=goCook(true);break;
      case 'camilan':ok=goSnack();break;
      case 'nonton':{const sp=pickSeat('sofa');ok=!!sp&&goSpot(sp,'sit',14+Math.random()*10,()=>{say(pick(['Nonton TV~ 📺','Ada acara bagus nih 📺']),3000);st.fun=clamp(st.fun+4)});break}
      case 'baca':ok=goRead();break;
      case 'berdoa':ok=goPray();break;
      case 'jogging':ok=goJog();break;
      case 'situp':ok=goSitup();break;
      case 'senam':ok=goSenam();break;
      case 'telepon':ok=goPhone();break;
      case 'telepon_jalan':ok=goPhoneWalk();break;
      case 'ngetik':ok=goType();break;
      default:if(a.startsWith('keluar_')&&outOK())startOut(a.slice(7)==='jalan'?'stroll':a.slice(7)==='kolam'?'pond':a.slice(7)==='bunga'?'flowers':'bench');else ok=false}
    if(!ok)return false;
    ev('a',ACTD[a]||a);   // ingatan: aksi yang baru dilakukan
    if(P.ekspresi){const f={senyum:'smile',sedih:'sad',marah:'angry'}[P.ekspresi];if(f){C.face=f;C.faceT=Date.now()+7000}}
    if(P.gerak&&GZ[P.gerak]&&S.st!=='walk')gest(P.gerak);
    if(P.say&&a!=='makan'&&a!=='mandi'&&a!=='tidur')say(P.say,3800);
    const c=CTX;c.aiH=(c.aiH||[]);c.aiH.push(a);if(c.aiH.length>6)c.aiH.shift();return true}

  // ===== PENJADWAL SKOR (utility AI ala The Sims): tiap aksi dinilai dari kebutuhan, kepribadian, jam, cuaca, suasana hati, dan riwayat =====
  function scored(){const o=aiOptions(),h=YARD.hour(),p=PER[key],w=p.w,n=x=>Math.pow(Math.max(0,100-x)/100,1.4),hist=CTX.aiH||[],m=moodOf(),bed=p.bed%24,
      late=(h>=bed-1.5&&h<24)||h<p.wake,mealT=(h>=11.5&&h<14)||(h>=17.5&&h<20.5),out=[];
    for(const [id,desc] of o){let v=0;
      switch(id){
        case 'makan':v=95*n(st.food)+(mealT&&st.food<92?12:0);break;
        case 'mandi':v=75*n(st.hyg)+(h>=bed-1&&st.hyg<92?12:0);break;
        case 'tidur':v=(awakeGrace()||stayUp())?0:100*n(st.energy)+(late?45:0);break;
        case 'sofa':v=14+w[1]*40+n(st.fun)*22+(h>=19&&!late?12:0)+n(st.energy)*14;break;
        case 'kursi':v=8+w[1]*18+n(st.food)*14;break;
        case 'jalan':v=8+w[0]*38+n(st.fun)*28+(m==='ceria'?8:m==='murung'?-16:0);break;
        case 'kamar':v=4+w[4]*45+n(st.energy)*12;break;
        case 'temui':v=RES.length>1?10+n(st.soc)*55+(m==='murung'?8:0):0;break;
        case 'regang':v=6+(S.st==='sit'?10:0);break;
        case 'senandung':v=6+(m==='ceria'?14:0);break;
        case 'diam':v=8+w[3]*30+(m==='murung'?12:0);break;
        case 'masak':v=10+60*n(st.food)+(mealT?20:0);break;
        case 'nonton':v=8+w[1]*30+n(st.fun)*20+((h>=18&&!late)?14:0);break;
        case 'camilan':v=6+40*n(st.food)+(mealT?-10:6);break;
        case 'baca':v=6+w[1]*28+n(st.fun)*16+((h>=19&&!late)?10:0);break;
        case 'berdoa':v=4+w[3]*14+(((h>=5&&h<7.5)||(h>=18&&h<19.5))?14:0)+(m==='murung'?8:0);break;
        case 'jogging':v=5+w[0]*26+n(st.fun)*20+(st.energy>60?10:-20)+((h>=15&&h<18)?8:0);break;
        case 'situp':v=4+w[0]*14+n(st.fun)*16+(st.energy>65?10:-15);break;
        case 'senam':v=4+w[0]*12+n(st.fun)*18+(st.energy>65?10:-15);break;
        case 'telepon':v=4+n(st.soc)*30+(RES.length>1?0:6);break;
        case 'telepon_jalan':v=3+n(st.soc)*22+w[0]*12;break;
        case 'ngetik':v=5+w[1]*20+n(st.fun)*10+((h>=9&&h<22&&!late)?8:-8);break;
        default:if(id.startsWith('keluar_')){const a=id==='keluar_jalan'?'stroll':id==='keluar_kolam'?'pond':id==='keluar_bunga'?'flowers':'bench',
            pref=(ACT[key]||ACT.tsunade)[a]||.1,gd=(YARD.wx()==='cerah'?8:2)+((h>=7&&h<9.5)||(h>=15.5&&h<18.5)?12:0),dn=(C.od&&C.od.d===today()&&C.od.n)||0;
          v=dn>=2?0:6+pref*50+gd+n(st.fun)*20}}
      if(window.isSick&&isSick()){if(id==='jogging'||id==='situp'||id==='senam')v=0;else if(id==='sofa'||id==='tidur'||id==='kamar')v+=60}   // sakit: tidak olahraga, memilih istirahat
      const i=hist.lastIndexOf(id);if(i>=0){const age=hist.length-i;v-=age===1?30:age===2?16:age<=4?7:0}   // jangan mengulang terus
      out.push({id,desc,s:Math.max(0,v+Math.random()*8)})}
    return out.sort((a,b)=>b.s-a.s)}
  // pilih acak berbobot di antara 3 skor tertinggi (bukan selalu yang tertinggi, supaya tidak monoton)
  window.utilAct=function(){if(!window.YARD)return 0;const sc=scored().filter(x=>x.s>0).slice(0,3);if(!sc.length)return 0;
    const mn=sc[sc.length-1].s;let r=Math.random()*sc.reduce((a,x)=>a+(x.s-mn+3),0),pk=sc[0];for(const x of sc){r-=x.s-mn+3;if(r<=0){pk=x;break}}
    if(!runAct({act:pk.id,say:''}))return 0;CTX.C.aiLast='📊 '+pk.id.replace('_',' ')+' (skor '+Math.round(pk.s)+')';return 1};
  window.scoreDebug=()=>RES.map(c=>withCtx(c,()=>[c.k,scored().slice(0,14).map(x=>x.id+':'+Math.round(x.s)).join(' ')]));
  function aiAsk(c){
    if(aiBusy||document.hidden||Date.now()<aiFail||Date.now()<(c.aiNext||0)||S.out||(typeof busy!=='undefined'&&busy))return;
    if(!aiBudget('act'))return;
    c.aiNext=Date.now()+(150+Math.random()*120)*1000;aiBusy=1;
    const sc=scored().slice(0,6),opts=sc.map(x=>[x.id,x.desc+' (skor '+Math.round(x.s)+')']),ids=opts.map(x=>x[0]),k=key,h=new Date();
    const sys=(PER[k]||PER.tsunade).p+'\nKamu tinggal di rumah virtual bersama pemain. Sekarang kamu sedang punya waktu luang dan memutuskan sendiri apa yang kamu lakukan. Pilih SATU aksi yang paling wajar sesuai kepribadian, kebutuhan, jam, cuaca, dan suasana hatimu. Hindari mengulang aksi yang baru saja kamu lakukan; variasikan seperti orang sungguhan. Balas HANYA satu objek JSON: {"aksi":"<id dari daftar>","alasan":"maks 10 kata","say":"gumaman singkat dalam karakter, maks 60 huruf, boleh kosong","gerak":"nod|shy|cheer|stretch|hum|look atau kosong","ekspresi":"senyum|sedih|marah atau kosong"}';
    const yh=YARD.hour(),user='Jam '+String(Math.floor(yh)).padStart(2,'0')+':'+String(Math.round((yh%1)*60)%60).padStart(2,'0')+', hari '+h.toLocaleDateString('id-ID',{weekday:'long'})+'. Suasana di dunia game: waktu '+YARD.tm()+', cuaca '+YARD.wx()+'. Kebutuhanmu (0-100): makan '+(st.food|0)+', energi '+(st.energy|0)+', happy '+(st.fun|0)+', bersih '+(st.hyg|0)+', sosial '+(st.soc|0)+'. Suasana hati: '+moodOf()+'. Kedekatan dengan pemain: '+LV(k)[bondLv(c)-1]+'. Posisimu: '+where()+'.'+housemates()+' Aksi terakhirmu: '+((c.aiH||[]).join(', ')||'belum ada')+'.'+(window.mindCtx?mindCtx(c):'')+'\nPilihan aksi, sudah diurutkan oleh penilaian skor (kebutuhan, jam, cuaca, riwayat); boleh pilih yang mana pun di daftar bila lebih cocok dengan karakter dan suasana hatimu:\n'+opts.map(x=>'- '+x[0]+': '+x[1]).join('\n');
    aiCall([{role:'user',content:user}],sys,170).then(t=>{const m=(t||'').match(/\{[\s\S]*\}/);if(!m)return;const o=JSON.parse(m[0]),a=String(o.aksi||'').trim();
      if(ids.includes(a)){c.aiPlan={act:a,say:String(o.say||'').slice(0,90),gerak:String(o.gerak||'').trim(),ekspresi:String(o.ekspresi||'').trim(),at:Date.now()};c.C.aiLast='🧠 '+a.replace('_',' ')+(o.alasan?' ('+String(o.alasan).slice(0,60)+')':'')}})
    .catch(e=>{aiFail=Date.now()+(/key|auth|x-api-key/i.test(e.message||'')?600000:120000);if(/key|auth|x-api-key/i.test(e.message||''))showToast('🧠 Otak AI butuh API key<br><small>Ketuk ⚙ untuk mengisinya</small>')})
    .finally(()=>{aiBusy=0})}
  window.aiAct=function(){if(!aiOn()||!window.YARD)return 0;const c=CTX,P=c.aiPlan;
    if(P){c.aiPlan=null;if(Date.now()-P.at<60000&&runAct(P))return 1}
    aiAsk(c);return 0};
  const ACTD={jalan:'jalan-jalan keliling rumah',sofa:'duduk santai di sofa',kursi:'duduk di meja makan',makan:'makan',mandi:'mandi',tidur:'tidur',kamar:'istirahat di kamar',temui:'ngobrol dengan teman serumah',keluar_jalan:'jalan-jalan di halaman',keluar_kolam:'melihat kolam di halaman',keluar_bunga:'menikmati bunga di halaman',keluar_bangku:'duduk di bangku taman',regang:'meregangkan badan',telepon_jalan:'menelepon sambil jalan keliling rumah',ngetik:'mengetik di laptop di meja makan',senandung:'bersenandung',diam:'melamun sebentar',masak:'memasak lalu makan',baca:'membaca buku',berdoa:'berdoa atau menenangkan diri',jogging:'lari-lari kecil',situp:'olahraga sit-up',senam:'senam aerobik',telepon:'menelepon',nonton:'nonton TV',camilan:'ngemil dari kulkas'};
  // anggaran panggilan AI per hari (hemat biaya): aksi waktu luang, agenda, cerita pulang, obrolan antar karakter
  const AIB={act:120,ag:10,st:24,tk:48,jl:6,sp:8};
  function aiBudget(kind){let c={d:today(),n:{}};try{const j=JSON.parse(localStorage.getItem('tm_aib')||'null');if(j&&j.d===today())c=j}catch(e){}
    if((c.n[kind]||0)>=(AIB[kind]||0))return false;c.n[kind]=(c.n[kind]||0)+1;try{localStorage.setItem('tm_aib',JSON.stringify(c))}catch(e){}return true}
  const parseJ=t=>{const m=(t||'').match(/\{[\s\S]*\}/);if(!m)return null;try{return JSON.parse(m[0])}catch(e){return null}};
  window.LIFE={TH,opts:aiOptions,run:runAct,on:aiOn,budget:aiBudget,parse:parseJ,desc:ACTD,bond:c=>LV(c.k)[bondLv(c)-1]};
  setInterval(tick,500);
  window.YARDLIFE={out:()=>{withCtx(FOCUS,()=>{if(!S.out)startOut()})},lv:()=>RES.map(c=>[c.k,bondLv(c),Math.floor(c.C.xp||0)]),addXp:n=>{window.BOND&&BOND.touch(FOCUS);xpGain(FOCUS,n)}};
})();
