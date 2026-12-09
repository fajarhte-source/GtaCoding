// ---------- pikiran karakter: ingatan kejadian, agenda harian, cerita saat pemain pergi, obrolan antar karakter ----------
// Dimuat setelah life.js. Memakai window.LIFE (opts/run/on/budget/parse/desc/bond) dari life.js.
(function(){
  const L=()=>window.LIFE,today=()=>new Date().toDateString();
  const kk=()=>{try{return localStorage.getItem(kName())||''}catch(e){return''}};
  const fmtH=h=>{const m=Math.round(h*60);return String(Math.floor(m/60)%24).padStart(2,'0')+':'+String(m%60).padStart(2,'0')};
  const agoTxt=ms=>{const m=Math.round(ms/60000);return m<2?'baru saja':m<90?m+' menit lalu':Math.round(m/60)+' jam lalu'};
  const wx=()=>window.YARD?YARD.wx():'cerah';

  // ===== 4. ingatan kejadian: apa yang pemain lakukan & apa yang aku lakukan =====
  window.mindEv=function(k,t){const c=CTX;if(!c||!c.C)return;const e=c.C.ev=c.C.ev||[],n=Date.now(),l=e[e.length-1];
    {const dc=(c.C.dc&&c.C.dc.d===today())?c.C.dc:(c.C.dc={d:today(),n:{}}),kk=k+'|'+t;dc.n[kk]=(dc.n[kk]||0)+1}   // hitungan pasti hari ini (tidak ikut disaring dedup)
    if(l&&l.t===t&&n-l.at<600000)return;e.push({k,t,at:n});if(e.length>40)e.splice(0,e.length-40)};
  window.mindCtx=function(c){const C=c.C,n=Date.now();let s='';
    if(C.ag&&C.ag.d===today()&&C.ag.goal)s+=' Niat hari ini: '+C.ag.goal+'.';
    const pe=(C.ev||[]).filter(e=>e.k==='p'&&n-e.at<864e5).slice(-4).map(e=>e.t+' ('+agoTxt(n-e.at)+')');
    if(pe.length)s+=' Yang pemain lakukan padamu baru-baru ini: '+pe.join('; ')+'.';
    if(window.bondLv&&window.LIFE){const lv=bondLv(c);s+=' Kemajuan kedekatan di game saat ini Lv'+lv+' (hanya penanda progres, bukan batas sikapmu; jangan menyebut levelnya dalam ucapan).';
      const u=c.C.lvUp;if(u&&Date.now()-u.at<108e5)s+=' Baru saja ('+agoTxt(Date.now()-u.at)+') kedekatan kalian NAIK ke Lv'+u.lv+'. Kamu sudah tahu level kalian, jadi jangan bertanya level berapa; tanggapi kabar naik level itu dengan senang dan sesuai karaktermu.'}
    if(window.bondLv&&c.C.lvpk>bondLv(c))s+=' Kedekatan kalian sempat turun karena pemain lama tidak berinteraksi; kamu boleh sedikit merajuk manja karena lama ditinggal, tapi tetap hangat.';
    {const dc=C.dc&&C.dc.d===today()?C.dc.n:{},P=[],A=[];let gifts=0;
      for(const kk in dc){const i=kk.indexOf('|'),k=kk.slice(0,i),t=kk.slice(i+1);(k==='p'?P:A).push(t+' '+dc[kk]+'x');if(k==='p'&&/^kamu memberinya hadiah/.test(t))gifts+=dc[kk]}
      s+=' CATATAN PASTI HARI INI (dihitung sistem, bukan perkiraan; kalau pemain menanyakan jumlah atau apa yang terjadi hari ini, pakai angka ini persis dan jangan menebak): '+
        'yang pemain lakukan padamu: '+(P.length?P.slice(-14).join('; ')+(gifts?'; total hadiah '+gifts+'x':''):'belum ada')+'. '+
        'yang kamu lakukan: '+(A.length?A.slice(-14).join('; '):'belum ada catatan')+'. '+
        'Jika sesuatu tidak ada di catatan ini, katakan terus terang bahwa kamu tidak mencatatnya.'}
    return s+ptInfo(c)};
  {const hc=window.humanCtx;if(hc)window.humanCtx=function(){return hc()+(CTX?mindCtx(CTX):'')}}   // obrolan biasa juga ingat

  // ===== 2. agenda harian =====
  const AGW=1.25;   // jendela waktu tiap slot (jam)
  const agHours=c=>{const p=PER[c.k],b=p.bed>p.wake?p.bed:p.bed+24;return[p.wake+1.5,b-1.5]};
  function localAgenda(c){const p=PER[c.k],w=p.w;let[t0,t1]=agHours(c);t0=Math.max(t0,hr()+.25);
    const pool=[['baca',.35+w[1]*.8],['nonton',.25+w[1]*.6],['jogging',.2+w[0]*.6],['situp',.15+w[0]*.4],['senam',.12+w[0]*.35],['telepon',.25],['telepon_jalan',.12+w[0]*.3],['ngetik',.2+w[1]*.4],['masak',.3],['berdoa',.15+w[3]*.3],['jalan',.2+w[0]*.8],['keluar_bunga',.2],['keluar_kolam',.15],['senandung',.15],['camilan',.25],['regang',.1],['kamar',.08+w[4]]];
    const nS=Math.max(2,Math.round(6*Math.min(1,Math.max(0,t1-t0)/(t1-agHours(c)[0]))));const ids=[];
    while(ids.length<nS&&pool.length){let tot=pool.reduce((a,x)=>a+x[1],0),r=Math.random()*tot,i=0;for(;i<pool.length;i++){r-=pool[i][1];if(r<=0)break}i=Math.min(i,pool.length-1);ids.push(pool[i][0]);pool.splice(i,1)}
    const sp=Math.max(.5,(t1-t0)/nS);return{d:today(),slots:ids.map((a,i)=>({h:+(t0+i*sp+Math.random()*sp*.6).toFixed(2),a})),goal:''}}
  function ensureAgenda(c){const C=c.C;if(C.ag&&C.ag.d===today())return C.ag;C.ag=localAgenda(c);askAgenda(c);return C.ag}
  function askAgenda(c){const A=L();if(!A||!A.on()||!kk()||document.hidden||c.C.ag.ai||!A.budget('ag'))return;c.C.ag.ai=1;
    const k=c.k,p=PER[k],[t0,t1]=agHours(c),skip=['makan','mandi','tidur','temui','keluar_bangku','diam','sofa','kursi'],ids=Object.keys(A.desc).filter(x=>!skip.includes(x));
    const sys=p.p+'\nKamu tinggal di rumah virtual bersama pemain. Susun rencana santai harianmu (makan, mandi, tidur diurus otomatis) sesuai kepribadianmu. Pilih 5 sampai 7 aksi BERBEDA dari daftar, tiap aksi dengan jam (HH:MM) antara '+fmtH(t0)+' dan '+fmtH(t1)+', urut waktu. Balas HANYA satu objek JSON: {"niat":"satu niat hari ini, maks 60 huruf, dalam karakter","slots":[{"jam":"HH:MM","aksi":"<id>"}]}';
    const user='Hari '+new Date().toLocaleDateString('id-ID',{weekday:'long'})+', sekarang jam '+fmtH(hr())+'. Cuaca: '+wx()+'. Kedekatan dengan pemain: '+A.bond(c)+'.'+mindCtx(c)+'\nDaftar aksi:\n'+ids.map(x=>'- '+x+': '+A.desc[x]).join('\n');
    aiCall([{role:'user',content:user}],sys,420).then(t=>{const o=A.parse(t);if(!o||!Array.isArray(o.slots))return;
      const ag=c.C.ag;if(!ag||ag.d!==today())return;const n=hr(),keep=ag.slots.filter(s=>s.x&&s.h<=n),fut=[];
      for(const s of o.slots){const m=String(s.jam||'').match(/^(\d{1,2}):(\d{2})$/),a=String(s.aksi||'');if(!m||!ids.includes(a))continue;const h=+m[1]+(+m[2])/60;
        if(h<=n||h<t0-.1||h>t1+.1||fut.some(f=>f.a===a))continue;fut.push({h:+h.toFixed(2),a})}
      if(fut.length>=3)ag.slots=keep.concat(fut.sort((a,b)=>a.h-b.h)).slice(0,10);
      if(o.niat)ag.goal=String(o.niat).slice(0,70)}).catch(()=>{})}
  // dipanggil decide(): jalankan slot yang waktunya tiba
  window.agendaAct=function(){const A=L();if(!A||!window.YARD)return 0;const c=CTX,ag=ensureAgenda(c),h=hr();
    for(const s of ag.slots){if(s.x)continue;if(h>=s.h+AGW){s.x=2;continue}if(h<s.h)continue;
      s.n=(s.n||0)+1;const ok=A.opts().some(o=>o[0]===s.a);
      if(ok&&A.run({act:s.a,say:''})){s.x=1;c.C.aiLast='📅 '+s.a;return 1}
      if(s.n>=4)s.x=2}
    return 0};

  // ===== 3. cerita "selama kamu pergi" (dari agenda; AI merangkainya bila aktif) =====
  const STORY={baca:'Tadi aku sempat baca buku 📖',nonton:'Tadi aku nonton TV sebentar 📺',jogging:'Tadi aku lari-lari kecil 🏃',situp:'Tadi aku olahraga sit-up 💪',senam:'Tadi aku senam aerobik 💃',telepon:'Tadi aku telepon seseorang 📱',telepon_jalan:'Tadi aku telepon sambil jalan-jalan 📞',ngetik:'Tadi aku ngetik-ngetik di laptop 💻',masak:'Tadi aku masak sesuatu 🍳',berdoa:'Tadi aku berdoa sebentar 🙏',jalan:'Tadi aku jalan-jalan keliling rumah 🚶',keluar_bunga:'Tadi aku lihat bunga di halaman 🌼',keluar_kolam:'Tadi aku lihat kolam di halaman 🐟',senandung:'Tadi aku bersenandung sendiri 🎵',camilan:'Tadi aku ngemil dari kulkas 🍪',regang:'Tadi aku sempat meregangkan badan~',kamar:'Tadi aku istirahat di kamar 🛏️'};
  function awaySlots(aw){const ag=CTX.C.ag;if(!ag||ag.d!==today()||aw>=1440)return[];const n=hr(),a=n-aw/60;if(a<0)return[];return ag.slots.filter(s=>s.h>=a-.5&&s.h<=n).map(s=>s.a)}
  window.awayTell=function(aw){const c=CTX,A=L(),ids=awaySlots(aw).slice(-2),loc=ids.map(x=>STORY[x]).filter(Boolean)[0],fb=loc||awayLine(aw);
    const out=t=>withCtx(c,()=>{if(S.st==='sleep'||S.nap||S.snap)return;say(t,4800)});
    if(!A||!A.on()||!kk()||document.hidden||aw<30||aw>=1440||!A.budget('st')){out(fb);return}
    const sys=PER[c.k].p+'\nPemain baru kembali setelah beberapa waktu. Ceritakan dalam SATU kalimat pendek (maks 90 huruf) apa yang kamu lakukan selama ia pergi, hangat dan sesuai kepribadianmu, tanpa mengarang hal besar. Balas HANYA JSON: {"say":"..."}';
    const user='Pemain pergi sekitar '+Math.round(aw)+' menit. Sekarang jam '+fmtH(hr())+'. Cuaca: '+wx()+'. Kegiatan sesuai jadwalmu selama itu: '+(ids.map(x=>A.desc[x]).join(', ')||'bebas, santai di rumah')+'. Kedekatan: '+A.bond(c)+'.'+mindCtx(c);
    aiCall([{role:'user',content:user}],sys,140).then(t=>{const o=A.parse(t);out(o&&o.say?String(o.say).slice(0,110):fb)}).catch(()=>out(fb))};

  // ===== 6. obrolan antar karakter: satu panggilan menghasilkan dua baris =====
  const pairCd=new Map(),origCP=window.chatPair;
  function aiPair(me,o){const A=L(),ka=me.k,kb=o.k;
    const sys='Tulis percakapan SANGAT singkat antara dua penghuni rumah virtual yang sedang ngobrol santai. Karakter A: '+PER[ka].p+'\\nKarakter B: '+PER[kb].p+'\\nBalas HANYA JSON: {"a":"ucapan A, maks 60 huruf","b":"balasan B, maks 60 huruf"} sesuai kepribadian dan kedekatan masing-masing.';
    const user='Jam '+fmtH(hr())+', cuaca '+wx()+'. A ('+CHARS[ka].name+') menghampiri B ('+CHARS[kb].name+') di '+withCtx(o,where)+'. Kedekatan A ke B: '+affLbl(aff(me,kb))+'; B ke A: '+affLbl(aff(o,ka))+'. Suasana hati A: '+withCtx(me,moodOf)+'; B: '+withCtx(o,moodOf)+'.';
    return aiCall([{role:'user',content:user}],sys,150).then(t=>{const j=A.parse(t);if(!j||!j.a||!j.b)throw new Error('x');return{a:String(j.a).slice(0,80),b:String(j.b).slice(0,80)}})}
  function showPair(o,r){const me=CTX;S.talk=now+7;o.S.talk=now+7;st.soc=clamp(st.soc+10);st.fun=clamp(st.fun+5);affUp(me,o.k);affUp(o,me.k);say(r.a,3200);
    setTimeout(()=>withCtx(o,()=>{if(S.st==='sleep'||S.nap||S.snap)return;S.faceTo={o:me,until:now+5};gest(key==='hinata'?'shy':'nod');say(r.b,3000);st.soc=clamp(st.soc+10);st.fun=clamp(st.fun+5)}),2100)}
  window.chatPair=function(o){const me=CTX,A=L(),pk=[me.k,o.k].sort().join('|');
    if(!A||!A.on()||!kk()||document.hidden||Date.now()<(pairCd.get(pk)||0)||!A.budget('tk'))return origCP(o);
    pairCd.set(pk,Date.now()+8*60000);S.talk=now+9;o.S.talk=now+9;let done=0;
    const fb=()=>{if(done)return;done=1;withCtx(me,()=>origCP(o))},tm=setTimeout(fb,3800);
    aiPair(me,o).then(r=>{if(done)return;done=1;clearTimeout(tm);withCtx(me,()=>showPair(o,r))}).catch(()=>{clearTimeout(tm);fb()})};

  // ===== waktu main per karakter (tidak ditampilkan; hanya dipakai logika dan AI) =====
  // dihitung per detik untuk karakter yang sedang dipilih, hanya saat tab terlihat dan ada sentuhan/ketikan dalam 3 menit terakhir
  let lastIn=Date.now();['pointerdown','keydown','touchstart','wheel','mousemove'].forEach(e=>window.addEventListener&&window.addEventListener(e,()=>{lastIn=Date.now()},{passive:true}));
  setInterval(()=>{if(document.hidden||!FOCUS||!FOCUS.C||Date.now()-lastIn>180000)return;const C=FOCUS.C,d=today();
    C.pt=(C.pt||0)+1;if(!C.ptd||C.ptd.d!==d)C.ptd={d,s:0};C.ptd.s++},1000);
  const ptDay=C=>(C&&C.ptd&&C.ptd.d===today())?C.ptd.s:0;
  const dur=s=>s<5400?Math.max(1,Math.round(s/60))+' menit':(Math.round(s/360)/10).toString().replace('.',',')+' jam';
  function ptInfo(c){const o=Object.keys(DB).filter(k=>k!==c.k&&CHARS[k]&&(DB[k].pt||0)>=300).sort((a,b)=>(DB[b].pt||0)-(DB[a].pt||0)).slice(0,3);if(!o.length)return'';
    return' Waktu pemain bermain denganmu: hari ini '+dur(ptDay(c.C))+', total '+dur(c.C.pt||0)+'. Dengan karakter lain: '+o.map(k=>CHARS[k].name+' hari ini '+dur(ptDay(DB[k]))+', total '+dur(DB[k].pt||0)).join('; ')+'. Kamu boleh sesekali menyinggungnya (cemburu kecil atau senang) hanya bila bedanya besar; jangan berlebihan.'}
  const JL={
    nami:['Hmph! Kamu main sama {n} {t}, sama aku cuma {m}! 😤 Aku ngambek dulu ya~','Eh, {n} dapat {t}, aku cuma {m}?! Curang~ 😝 Aku ngambek!'],
    and:['Hm. {n}, {t}. Aku, {m}. …Bukan berarti aku peduli. 😒','Oh, jadi {n} lebih seru ya. {t} lawan {m}. Terserah. 😒'],
    hinata:['A-anu… kamu bermain dengan {n} {t}… aku cuma {m}… 🥺 m-maaf, aku jadi sedikit sedih…','K-kamu lebih lama bersama {n}… {t}, sedangkan aku {m}… 🥺'],
    tsunade:['Hm. {t} dengan {n}, dan aku cuma kebagian {m}? Jangan kira aku tidak menghitung. 😏','Jadi {n} yang kau temani {t}, sedangkan aku {m}. Menarik sekali. 😒'],
    boa:['Hmph! {n} kau temani {t}, aku hanya {m}?! Berani sekali kau… 😤','Aku cuma kebagian {m}, sementara {n} {t}? Tidak bisa dibiarkan! 😤'],
    sora:['Hei, kamu main sama {n} sampai {t}, aku cuma {m}. Itu… agak menyebalkan. 😤','{n} {t}, aku {m}. Aku nggak iri… ya, sedikit. 😒']};
  function jealous(c){if(c!==FOCUS||document.hidden||(window.TIM&&TIM.on))return;withCtx(c,()=>{
    if(S.st==='sleep'||S.nap||S.snap||sulking()||st.love<25||Date.now()-(C.jl||0)<10*36e5)return;
    const md=ptDay(C),mt=C.pt||0;let bD=null,bT=null;
    for(const k of Object.keys(DB)){if(k===c.k||!CHARS[k])continue;const o=DB[k],od=ptDay(o),ot=o.pt||0;
      if(od>=900&&md<od*.25&&(!bD||od>bD.s))bD={k,s:od,m:md,w:'hari ini'};
      if(ot>=7200&&mt<ot*.25&&(!bT||ot>bT.s))bT={k,s:ot,m:mt,w:'selama ini'}}
    const top=bD||bT;if(!top)return;
    C.jl=Date.now();C.sulk=Date.now()+90000;lookCam(3);ev('a','ngambek karena pemain lebih lama bermain dengan '+CHARS[top.k].name);
    const v={n:CHARS[top.k].name,t:dur(top.s),m:dur(top.m)},canned=()=>pick(JL[key]||JL.tsunade).replace(/\{(\w)\}/g,(_,x)=>v[x]),A=L();
    if(A&&A.on()&&kk()&&A.budget('jl')){let done=0;const out=t=>{if(done)return;done=1;withCtx(c,()=>say(t,5200))};setTimeout(()=>out(canned()),3500);
      const sys=PER[key].p+'\nKamu cemburu kecil: pemain lebih lama bermain dengan karakter lain daripada denganmu. Ungkapkan sambil ngambek dalam SATU kalimat (maks 100 huruf), sebut nama karakter itu dan lamanya, sesuai kepribadianmu; tetap sayang, jangan kasar atau menyalahkan berlebihan. Balas HANYA JSON: {"say":"..."}';
      aiCall([{role:'user',content:'Pemain baru memilihmu. '+top.w+': dengan '+v.n+' '+v.t+', denganmu '+v.m+'. Kedekatan: '+A.bond(c)+'.'}],sys,140).then(t=>{const o=A.parse(t);if(o&&o.say)out(String(o.say).slice(0,120))}).catch(()=>{})}
    else say(canned(),5200)})}
  {const of=window.focusChar;window.focusChar=function(c,force){const prev=FOCUS,r=of(c,force);if(r&&c&&c!==prev&&FOCUS===c)setTimeout(()=>jealous(c),2500);return r}}
  {const og=window.greet;window.greet=function(c,delay){og(c,delay);if(c===FOCUS)setTimeout(()=>jealous(c),(delay||0)+12000)}}

  // sesi pendek: simpan saat tab ditutup atau disembunyikan supaya detik terakhir tidak hilang
  if(window.addEventListener){addEventListener('pagehide',()=>{try{save()}catch(e){}});document.addEventListener&&document.addEventListener('visibilitychange',()=>{if(document.hidden)try{save()}catch(e){}})}
  window.mindDebug=()=>RES.map(c=>[c.k,c.C.ag,(c.C.ev||[]).slice(-6),c.C.pt,c.C.ptd]);
})();
