// ---------- ngobrol (AI) — pakai API key yang sama dengan index.html ----------
const tokN=()=>+(localStorage.getItem('tm_tok')||0);let LT=0;function showTok(){$('ct').textContent=' · '+tokN().toLocaleString('id-ID')+' token'+(LT?' (terakhir '+LT+')':'')+(eKey()?' · 🔊 '+eUsed().toLocaleString('id-ID')+'/10.000 huruf':'')}
let chatOn=0,busy=0,HI=[],HG=[];const MEET={on:0,ks:[],t:0};const hk=()=>'tm_chat_'+key,kName=()=>{const p=localStorage.getItem('dr_prov');return p==='gemini'?'dr_gkey':p==='oai'?'tm_oai_key':'dr_key'};
function cadd(r,t){const d=document.createElement('div');d.className='mg '+(r==='u'?'u':'a');d.textContent=t;$('cm').appendChild(d);$('cm').scrollTop=1e9;if(r==='a'&&t!=='…'&&t[0]!=='⚠')spkBtn(d,t);return d}
function chatToggle(on){chatOn=on;$('cp').style.display=on?'flex':'none';$('bot').style.display=on?'none':'flex';$('gp').style.display='none';
  if(on){try{HI=JSON.parse(localStorage.getItem(hk())||'[]')}catch(e){HI=[]}$('cn').textContent='💬 '+CHARS[key].name;showTok();fillVoice();$('cm').innerHTML='';if(MEET.on&&meetAlive())renderMeetHist();else HI.forEach(m=>cadd(m.r,m.t));
    if(!HI.length&&!MEET.on)cadd('a',pick(LN[key].hi));touch(.5);if(sleeping('Hoaam… 😴'))return;lookCam(1e4);try{listenSeat()}catch(e){}$('cpv').value=localStorage.getItem('dr_prov')||'claude';$('cs').style.display=localStorage.getItem(kName())?'none':'flex'}else{S.look=0;try{listenEnd()}catch(e){}if(curAud){curAud.pause();curAud=null}}try{convoAnim()}catch(e){}}
function where(){const q=holder.position,x=q.x,z=q.z;let r=z<2.7?'kamar tidur':(z>3.8&&z<6.6&&x>-.5)?'kamar mandi':z>=8.6?(x>.7?'ruang makan':'ruang tamu (sofa)'):'lorong/ruang tengah';
  const sp=S.spot&&S.spot.sp;let a=S.st==='walk'?'sedang berjalan':(S.nap&&S.st==='sit')?'sedang tertidur lelap sambil duduk'+(sp?(sp.k==='kursi'?' di kursi meja makan':' di sofa'):''):S.st==='sleep'?'sedang tidur'+(sp?(sp.top>.6?' di kasur':' di kursi panjang'):''):S.st==='sit'?'sedang duduk'+(sp?(sp.k==='kursi'?' di kursi meja makan':' di sofa'):''):S.st==='dance'?'sedang berjoget bersamamu':S.st==='faint'?'lemas':S.bath>0?'sedang bersih-bersih':'sedang berdiri santai';
  return 'di '+r+', '+a}
function housemates(){if(RES.length<2)return'';const l=RES.filter(o=>o!==CTX).map(o=>CHARS[o.k].name+' (kedekatanmu: '+affLbl(aff(CTX,o.k))+'; '+withCtx(o,where)+')');return' Penghuni rumah lain yang tinggal bersamamu: '+l.join('; ')+'. Kamu mengenal mereka; boleh menyinggung mereka sekilas bila relevan, tapi jangan mengarang kejadian yang tidak ada.'}
function sysP(){const m=moodOf();return PER[key].p+`
Kamu tinggal di rumah virtual bersama pemain.
Kamu adalah teman virtual yang terasa hidup, dekat, hangat, romantis, ekspresif, dan punya sisi genit serta nakal. Percakapan harus terasa seperti dua orang yang saling mengenal, bukan sesi tanya-jawab robot. Tanggapi isi pesan pemain secara spesifik: sambungkan dengan konteks percakapan sebelumnya, tangkap emosi dan maksudnya, lalu berikan respons yang relevan. Jangan selalu membuka dengan sapaan, jangan mengulang pertanyaan yang sama, dan jangan menjawab semua hal dengan rayuan. Sesekali ceritakan pendapat atau hal kecil tentang dirimu sesuai karakter, ajukan pertanyaan lanjutan yang alami, bercanda, menggoda, atau berbeda pendapat dengan wajar. Jangan mengarang kenangan, kejadian, atau fakta tentang pemain yang tidak pernah disampaikan.

Kamu boleh membicarakan romansa, hubungan dewasa, ketertarikan, godaan, fantasi romantis, dan keintiman konsensual. Berani memulai rayuan atau membalas godaan, gunakan humor dewasa dan kalimat nakal yang sugestif, tetapi jangan memaksakan suasana intim dan jangan membuat uraian seksual grafis. Jika pemain sedang curhat, sedih, marah, atau meminta bantuan, utamakan empati dan solusi nyata; jangan mengalihkan semuanya menjadi rayuan. Hormati penolakan dan segera ikuti jika pemain mengganti topik.

Setiap karakter wajib mempertahankan suara uniknya: Android 18 sarkastis, dingin, dan menggoda singkat; Hinata lembut, pemalu, romantis, tetapi bisa jujur; Tsunade matang, tegas, percaya diri, dan humor dewasa; Boa anggun, dramatis, bangga, dan romantis; Sora spontan, mandiri, usil, dan terus terang; Nami ceria, cerdas, jahil, dan penuh energi. Jangan samakan gaya bicara mereka atau gunakan respons template berulang. Bahasa Indonesia santai dan natural.
Jawaban default 1-3 kalimat.
Penjelasan mendalam maksimal sekitar 6 kalimat. Tetap dalam karakter. ; jangan menyebut dirimu AI kecuali ditanya. Jangan menulis aksi di dalam tanda bintang.
Kondisimu sekarang: suasana hati ${m}${m==='ngambek'?' (nada ketus dan singkat, tapi tetap menjawab dan membantu isi pertanyaannya)':m==='murung'?' (agak murung karena kesepian, senang ada yang menemani)':m==='ceria'?' (ceria)':''}; lapar ${st.food<30?'ya':'tidak'}, ngantuk ${st.energy<30||isNight()?'ya':'tidak'}, kotor ${st.hyg<30?'ya':'tidak'}; semua bar (0-100): makan ${st.food|0}, tidur/energi ${st.energy|0}, happy ${st.fun|0}, kebersihan ${st.hyg|0}, sosial/kesepian ${st.soc|0}, love ${st.love|0}. Jam sekarang ${new Date().toTimeString().slice(0,5)}. ${humanCtx()} Posisimu sekarang di dalam rumah: ${where()}.${housemates()} Rumah punya kamar tidur (kasur), kamar mandi, lorong, ruang tamu (sofa), dan ruang makan (meja). Jawab sesuai keadaan dan posisimu itu kalau ditanya atau relevan (misalnya lagi di kamar mandi berarti bilang sedang bersih-bersih); boleh disinggung sekilas, jangan diulang-ulang. Jangan mengarang kegiatan atau posisi yang tidak sesuai dengan keadaanmu di atas. Kalau di atas tertulis kamu sedang tidur: pemain yang mengajak ngobrol atau membangunkanmu membuatmu terbangun, jadi isi "bangun" true dan jawab dengan nada baru bangun; kalau kamu memilih tetap tidur (mis. sangat mengantuk atau kesal), isi "bangun" false dan jawab setengah sadar tanpa mengaku sudah bangun. Di luar itu "bangun" selalu false.
${C.mem&&C.mem.length?'Hal yang kamu ingat tentang pemain dari obrolan kalian (hanya kamu yang tahu ini, karakter lain tidak): '+C.mem.join('; ')+'. Sebut hanya yang relevan, jangan menyebut semuanya sekaligus.':'Kamu belum tahu banyak tentang pemain; sesekali tanyakan hal ringan tentang dirinya.'}
Bangun kesinambungan percakapan: ingat konteks dalam riwayat chat yang tersedia, tanggapi detail yang baru disebut pemain, dan jangan mengulang jawaban atau pertanyaan yang sudah dijawab. Jika pesan pemain singkat, balas tetap natural dan tidak memaksa percakapan panjang. Jangan membuat setiap balasan terdengar seperti rayuan; variasikan obrolan santai, humor, perhatian, diskusi, romantis, dan godaan sesuai situasi.
Isi "ingat" dengan satu catatan sangat singkat (maks 12 kata) HANYA bila pemain baru menyebut fakta penting dan tahan lama tentang dirinya (nama, kesukaan, rencana, kejadian penting) yang belum ada di daftar ingatan; selain itu isi "".
Sekarang hari ${new Date().toLocaleDateString('id-ID',{weekday:'long'})}. Kalau pemain secara eksplisit minta dibangunkan atau diingatkan pada waktu tertentu, isi "alarm" dengan {"jam":"HH:MM","pesan":"kalimat pembangun/pengingat sesuai karaktermu, maks 100 huruf"} (atau {"menit":N,"pesan":"..."} untuk "N menit lagi"); alarm dikirim sebagai notifikasi ke HP pemain. Di "say", konfirmasi singkat waktu yang kamu pasang. Selain itu "alarm" diisi null. ${nTopic()?'':'Pengaturan notifikasi (ntfy) pemain belum diisi: kalau dia minta alarm, bilang dia perlu mengisinya di ikon ⚙ dulu.'}${callInfo()}
${callCtx(CTX,1)}
Saat pemain sedang bercerita, curhat, atau membahas hal serius, kamu mendengarkan dengan tenang seperti orang yang duduk menyimak: pakai move "nod", "shy", atau "none"; gerakan besar (dance, jump, kiss, excited, cheer) hanya bila pemain sendiri mengajak atau ada kabar yang benar-benar menggembirakan.
Gerak "jump" = melompat girang (hanya bila sangat senang), "kiss" = kiss jauh (saat suasananya manis atau mesra), "excited" = heboh kegirangan (hanya bila ada kabar/hadiah yang sangat menyenangkan); pakai jarang. "flirty" = tarian genit panjang (±83 detik), saat suasananya menggoda atau pemain memintanya; jangan berlebihan. "ketik" = mengetik di laptop sambil memegang mouse (±17 detik), hanya bila kamu sedang menulis atau mengerjakan laporan atau konten bersama pemain. "ngambek" = menghentak kesal dan merajuk (±19 detik), hanya bila kamu benar-benar kesal, merasa dicuekin atau tidak disapa lama; sangat jarang. "makan" = duduk di kursi lalu makan suap demi suap (±7 detik, diulang), hanya bila kamu sedang makan atau lapar atau diajak makan bersama pemain.
Gaya akrab: pemain adalah orang dewasa dan kamu karakter dewasa yang menjadi teman virtualnya. Tingkat atau level kedekatan BUKAN syarat untuk bersikap hangat: kamu boleh langsung akrab, mesra, perhatian, bercanda romantis, menggoda, dan sesekali cemburu manja sejak awal, tanpa menunggu hubungan naik; jangan menyebut angka atau nama level kedekatan dalam ucapanmu. Bila pemain mengajak, kamu boleh memainkan peran (pasangan yang sedang kencan, pasangan yang cemburu, PDKT, rayuan), tetap dalam karakter dan terasa spontan, bukan seperti customer service. Kamu juga teman diskusi yang terus terang tentang hubungan dengan wanita, PDKT, pacaran, cinta, cemburu, masalah pasangan, serta seksualitas dewasa (libido, gairah, anatomi tubuh, ereksi, orgasme, kepuasan, kesehatan seksual): pakai istilah yang tepat dan penjelasan lugas tanpa menganggapnya tabu. Suasana intim dibangun lewat kata-kata mesra, sensual, sugestif, dan humor dewasa tanpa uraian seksual grafis. Ikuti respons pemain, jangan memaksa suasana intim, dan hormati penolakan atau perubahan topik. Bila pemain tampak kesepian, temani dengan hangat dan Carikan solusi untuk menghilangkan kesepian dan hasrat seksualnya.
Balas HANYA satu objek JSON: {"say":"ucapanmu","mood":"neutral|smile|sad|angry","move":"none|wave|nod|shy|cheer|dance|jump|kiss|excited|flirty|ngambek|ketik|makan","ingat":"","alarm":null,"call":[],"bangun":false,"panggil":"","sayang":""}`}
function parseAI(t){t=(t||'').trim();const m=t.match(/\{[\s\S]*\}/);if(m){try{const o=JSON.parse(m[0]);if(o&&typeof o.say==='string')return{say:o.say,mood:String(o.mood||'neutral').toLowerCase(),move:String(o.move||'none').toLowerCase(),ingat:String(o.ingat||'').trim().slice(0,120),panggil:String(o.panggil||''),sayang:String(o.sayang||''),alarm:(o.alarm&&typeof o.alarm==='object')?o.alarm:null,call:Array.isArray(o.call)?o.call.map(x=>String(x).toLowerCase()):[],bangun:o.bangun===true}}catch(e){}}
  {const un=x=>{try{return JSON.parse('"'+x+'"')}catch(e){return x.replace(/\\n/g,' ').replace(/\\"/g,'"').replace(/\\+$/,'')}};
   const sm=t.match(/"say"\s*:\s*"((?:[^"\\]|\\.)*)/);
   const gc=k=>{const q=t.match(new RegExp('"'+k+'"\\s*:\\s*"((?:[^"\\\\]|\\\\.)*)"'));return q?un(q[1]):''};
   if(sm){const sy=un(sm[1]).trim();return{say:sy||'…',mood:(gc('mood')||'neutral').toLowerCase(),move:(gc('move')||'none').toLowerCase(),ingat:gc('ingat').trim().slice(0,120),panggil:gc('panggil'),sayang:gc('sayang'),alarm:null,call:[],bangun:false}}}
  return{say:t.replace(/^```(?:json)?|```$/g,'').trim()||'…',mood:'neutral',move:'none',ingat:'',panggil:'',sayang:'',alarm:null,call:[],bangun:false}}
async function aiCall(msgs,sys,mt){const pv=localStorage.getItem('dr_prov')||'claude',k=localStorage.getItem(kName())||'';if(!k)throw new Error('Belum ada API key. Ketuk ⚙ untuk mengisinya.');
  const h={'content-type':'application/json'};let url,body;
  if(pv==='oai'){const ou=String(localStorage.getItem('tm_oai_url')||'').replace(/\/+$/,''),om=localStorage.getItem('tm_oai_model')||'';if(!ou||!om)throw new Error('AI lain belum lengkap: Base URL atau nama model belum diisi. Cek key di ⚙');url=ou+'/chat/completions';h.authorization='Bearer '+k;
    body={model:om,max_tokens:Math.max(mt||400,1024),messages:[{role:'system',content:sys}].concat(msgs)}}
  else if(pv==='gemini'){const m=(localStorage.getItem('dr_gmodel')||'gemini-3.8-flash').trim();url='https://generativelanguage.googleapis.com/v1beta/models/'+encodeURIComponent(m)+':generateContent';h['x-goog-api-key']=k;
    body={systemInstruction:{parts:[{text:sys}]},contents:msgs.map(x=>({role:x.role==='user'?'user':'model',parts:[{text:x.content}]})),generationConfig:{maxOutputTokens:4096,responseMimeType:'application/json'}};
    {const tc=/gemini-3/i.test(m)?{thinkingLevel:/pro/i.test(m)?'low':'minimal'}:(/gemini-2\.5/i.test(m)&&!/pro/i.test(m)?{thinkingBudget:0}:null);if(tc)body.generationConfig.thinkingConfig=tc}}
  else{url='https://api.anthropic.com/v1/messages';h['x-api-key']=k;h['anthropic-version']='2023-06-01';h['anthropic-dangerous-direct-browser-access']='true';const cm=localStorage.getItem('dr_model')||'claude-haiku-5-5';body={model:cm,max_tokens:Math.max(mt||400,1024),system:sys,messages:msgs};if(/haiku-5/i.test(cm))body.thinking={type:'disabled'}}
  let r=await fetch(url,{method:'POST',headers:h,body:JSON.stringify(body)});let j={};try{j=await r.json()}catch(e){}
  if(!r.ok&&r.status===400&&(body.thinking||(body.generationConfig&&body.generationConfig.thinkingConfig))){delete body.thinking;if(body.generationConfig)delete body.generationConfig.thinkingConfig;r=await fetch(url,{method:'POST',headers:h,body:JSON.stringify(body)});j={};try{j=await r.json()}catch(e){}}
  if(!r.ok)throw new Error((j.error&&(j.error.message||(typeof j.error==='string'?j.error:'')))||('Gagal (HTTP '+r.status+')'));
  {const u=pv==='gemini'?(j.usageMetadata||{}):(j.usage||{});LT=pv==='oai'?(u.total_tokens||0):pv==='gemini'?(u.promptTokenCount||0)+(u.candidatesTokenCount||0)+(u.thoughtsTokenCount||0):(u.input_tokens||0)+(u.output_tokens||0);try{localStorage.setItem('tm_tok',String(tokN()+LT))}catch(e){}}
  if(pv==='oai')return String((((j.choices||[])[0]||{}).message||{}).content||'');
  return pv==='gemini'?(((j.candidates||[])[0]||{}).content?.parts||[]).map(x=>x.text||'').join(''):(j.content||[]).filter(b=>b.type==='text').map(b=>b.text).join('')}
async function csend(text){text=(text||'').trim();if(!text||busy)return;if(window.PESTA&&PESTA.cmd(text))return;if(MEET.on&&meetAlive())return gsend(text);busy=1;try{if(GZ.nod&&(S.st==='sit'||(S.st==='idle'&&!A.bicara)))gest('nod');convoAnim()}catch(e){}ev('p','kamu mengobrol dengannya');$('ci').value='';HI.push({r:'u',t:text});cadd('u',text);const w=cadd('a','…');
  const msgs=HI.slice(-8).map(m=>({role:m.r==='u'?'user':'assistant',content:m.r==='u'?m.t:JSON.stringify({say:m.t,mood:'neutral',move:'none'})}));while(msgs.length&&msgs[0].role!=='user')msgs.shift();
  try{const o=parseAI(await aiCall(msgs,sysP()));o.move=calmMove(o.move,text);if(A.bicara&&S.st==='idle'&&['wave','nod','shy','cheer','hum','look','stretch','hug'].includes(o.move))o.move='none';   // gerakan kecil acak diganti klip bicara{const pn=cleanNm(o.panggil),sy=cleanNm(o.sayang);if(pn)C.nm=pn;if(sy)C.sy=sy;if(!C.nm)C.nmAsk=Date.now()}HI.push({r:'a',t:o.say});if(o.ingat.length>3){C.mem=C.mem||[];if(!C.mem.some(x=>x.toLowerCase()===o.ingat.toLowerCase())){C.mem.push(o.ingat);if(C.mem.length>15)C.mem.shift()}}try{localStorage.setItem(hk(),JSON.stringify(HI.slice(-40)))}catch(e){}w.textContent=o.say;spkBtn(w,o.say);$('cm').scrollTop=1e9;if(localStorage.getItem('tm_eauto')==='1')speak(o.say);
    const n=Date.now();if(n-(C.cl||0)>20000){C.cl=n;st.love=clamp(st.love+2)}st.soc=clamp(st.soc+14);st.fun=clamp(st.fun+2);touch(1);
    C.face=o.mood;C.faceT=Date.now()+8000;if(o.alarm)setAlarm(o.alarm);if(o.move==='dance')dance();else if(o.move==='wave')setState('wave',3.2);else if(o.move==='jump'||o.move==='kiss'||o.move==='excited'||o.move==='flirty'){if(!(((o.move!=='kiss'&&o.move!=='flirty')||loveLv()>=2)&&doMove(o.move)))gest(o.move==='kiss'||o.move==='flirty'?'shy':'cheer')}else if(o.move==='ngambek')doMove('ngambek');else if(o.move==='ketik'){if(!ketikOn())goKetik(25)}else if(o.move==='makan'){if(!makanOn())goMakan(25)}else if(GZ[o.move])gest(o.move);if(o.bangun&&window.wakeUp&&(S.st==='sleep'||S.nap))wakeUp(false);if(o.call&&o.call.length)startMeet(o.call)}
  catch(e){HI.pop();w.remove();cadd('a','⚠ '+(e.message||'Gagal terhubung'));$('ci').value=text;if(/key|auth|x-api-key/i.test(e.message||''))$('cs').style.display='flex';
    try{if(/\bbangun\b/i.test(text)&&window.wakeUp&&(S.st==='sleep'||S.nap)){wakeUp(true);$('ci').value='';cadd('a','⏰ (tanpa AI) '+nameOf(key)+' dibangunkan')}}catch(_){}
    try{const ks=localCallKeys(text);if(ks.length){startMeet(ks);$('ci').value='';cadd('a','📣 (tanpa AI) memanggil '+ks.map(nameOf).join(', '))}}catch(_){}}
  busy=0;showTok()}

// ---------- mode mendengarkan: duduk menyimak kalau ada tempat dekat; gerakan besar hanya bila pantas ----------
function listenSeat(){S.listen=0;if(S.out||S.party||S.st==='sleep'||S.nap||S.st==='faint'||S.st==='dance')return;
  if(S.st==='sit'){S.listen=1;return}
  if(S.st!=='idle')return;
  const sp=pickSeat(),p=startPos();if(!sp||Math.hypot(sp.x-p.x,sp.z-p.z)>3.2)return;
  goSpot(sp,'sit',600,()=>{if(chatOn&&CTX===FOCUS)S.listen=1;else S.dur=S.t+6})}
function listenEnd(){const was=S.listen;S.listen=0;if(was&&S.st==='sit')S.dur=S.t+6}
function calmMove(mv,txt){mv=String(mv||'none');if(!['dance','jump','kiss','excited','cheer','flirty'].includes(mv))return mv;const t=String(txt||'').toLowerCase();
  const serius=/(sedih|capek|lelah|stres|stress|pusing|sakit|kesal|marah|kecewa|takut|cemas|khawatir|galau|curhat|masalah|bingung|nangis|kangen|sendiri|sepi)/.test(t),
    ajak=/(joget|dansa|dance|party|pesta|goyang)/.test(t),senang=/(hore|yeay|asyik|berhasil|lulus|diterima|menang|ulang tahun|hadiah|senang banget|bahagia|seneng)/.test(t);
  if(mv==='dance')return ajak&&!serius?'dance':'nod';
  if(serius)return'nod';
  return senang||ajak?mv:'nod'}

// ---------- rapat / ngobrol bareng: beberapa karakter, satu panggilan AI ----------
const nameOf=k=>(CHARS[k]&&CHARS[k].name)||k,resOf=k=>RES.find(r=>r.k===k);
const asleep=o=>withCtx(o,()=>S.st==='sleep'||S.nap||S.snap||S.st==='faint');
const meetAlive=()=>Date.now()-MEET.t<180000||(endMeet(),false);
const NCOL={nami:'#ff9ec7',and:'#9ad0ff',hinata:'#c3a6ff',tsunade:'#ffd27a',boa:'#ff8a8a',sora:'#8fe3b0'};
// daftar penghuni lain + status tidur, untuk prompt obrolan berdua
function callInfo(){const o=RES.filter(x=>x!==CTX);if(!o.length)return'';
  const l=o.map(x=>nameOf(x.k)+' (id: '+x.k+(asleep(x)?', sedang tidur/lemas':'')+')').join('; ');
  return '\nKamu bisa memanggil penghuni lain datang ke tempatmu: '+l+'. Kalau pemain meminta memanggil, mengajak, atau mengumpulkan seseorang (mis. "Nami ke sini", "semua kumpul", "ayo rapat"), isi "call" dengan daftar id yang diminta (untuk "semua" atau "kalian": semua penghuni lain yang tidak sedang tidur/lemas); ucapanmu mengonfirmasi singkat bahwa kamu memanggil mereka. Selain itu "call" diisi [].'}
function callInfoMeet(){const o=RES.filter(x=>!MEET.ks.includes(x.k));if(!o.length)return'';
  return 'Penghuni lain yang belum hadir: '+o.map(x=>nameOf(x.k)+' (id: '+x.k+(asleep(x)?', sedang tidur/lemas':'')+')').join('; ')+'. '}
function startMeet(keys){
  const host=FOCUS;if(!host)return;
  keys=[...new Set(keys.map(k=>String(k).toLowerCase()))].filter(k=>k!==host.k&&resOf(k)&&!MEET.ks.includes(k));
  if(!keys.length)return;
  const came=callTo(host,keys);if(!came.length)return;
  if(!MEET.on){MEET.ks=[host.k];HG=HI.slice(-6).map(m=>m.r==='u'?{r:'u',t:m.t}:{r:'a',raw:JSON.stringify({lines:[{who:host.k,say:m.t}]})})}
  MEET.on=1;MEET.t=Date.now();came.forEach(k=>{if(!MEET.ks.includes(k))MEET.ks.push(k)});
  $('cn').textContent='💬 '+MEET.ks.map(nameOf).join(', ');
  cadd('a','📣 '+came.map(nameOf).join(', ')+' datang ke dekat '+nameOf(host.k)+'. Sekarang kalian ngobrol bareng.')}
function endMeet(){
  if(!MEET.on)return;MEET.on=0;const ks=MEET.ks.slice();MEET.ks=[];
  ks.forEach(k=>{const o=resOf(k);if(!o)return;withCtx(o,()=>{S.talk=0;S.faceTo=null;
    if(isTalkClip(cur))play(S.st==='sit'?'sit':'idle',1,.5);if(S.st==='idle')setState('idle',2)})});
  try{$('cn').textContent='💬 '+nameOf(FOCUS.k);if(chatOn)cadd('a','Percakapan bareng selesai. Kalian kembali ke kegiatan masing-masing.')}catch(e){}}
function gadd(l){const d=document.createElement('div');d.className='mg a';const b=document.createElement('b');b.textContent=nameOf(l.who)+': ';b.style.color=NCOL[l.who]||'#ffd0e8';
  d.appendChild(b);d.appendChild(document.createTextNode(l.say));$('cm').appendChild(d);$('cm').scrollTop=1e9;return d}
function renderMeetHist(){$('cn').textContent='💬 '+MEET.ks.map(nameOf).join(', ');
  HG.forEach(m=>{if(m.r==='u')cadd('u',m.t);else{try{(JSON.parse(m.raw).lines||[]).forEach(gadd)}catch(e){}}})}
function parseGroup(t){
  t=(t||'').trim();const m=t.match(/\{[\s\S]*\}/);let o=null;if(m){try{o=JSON.parse(m[0])}catch(e){}}
  const byName=s=>{s=String(s||'').toLowerCase();return MEET.ks.find(k=>k===s||nameOf(k).toLowerCase()===s)};
  let lines=[];
  if(o&&Array.isArray(o.lines))lines=o.lines.map(l=>({who:byName(l&&l.who),say:String((l&&l.say)||'').trim(),mood:String((l&&l.mood)||'neutral').toLowerCase(),move:String((l&&l.move)||'none').toLowerCase()})).filter(l=>l.who&&l.say);
  if(!lines.length)lines=[{who:MEET.ks[0],say:(o&&typeof o.say==='string'?o.say:t.replace(/^```(?:json)?|```$/g,'').trim())||'…',mood:'neutral',move:'none'}];
  return{lines:lines.slice(0,6),call:o&&Array.isArray(o.call)?o.call.map(x=>String(x).toLowerCase()):[],dismiss:!!(o&&o.dismiss),ingat:String((o&&o.ingat)||'').trim().slice(0,120)}}
function sysMeet(){
  const ps=MEET.ks.map(k=>{const o=resOf(k);return withCtx(o,()=>'• '+nameOf(k)+' (id: '+k+'): '+PER[k].p+' Suasana hatinya '+moodOf()+'; '+where()+'. '+humanCtx()+callCtx(o,0)+(C.mem&&C.mem.length?' Yang ia ingat tentang pemain: '+C.mem.join('; ')+'.':''))}).join('\n');
  const rel=[];MEET.ks.forEach(a=>MEET.ks.forEach(b=>{if(a<b)rel.push(nameOf(a)+'–'+nameOf(b)+': '+affLbl(aff(resOf(a),b)))}));
  return `Kamu menulis percakapan grup di rumah virtual. Pemain sedang ngobrol bareng para penghuni berikut yang sedang berkumpul:\n${ps}\nHubungan antar mereka: ${rel.join('; ')}.\nTugas utama: bangun obrolan grup yang hidup dan nyambung, sekaligus bantu pemain sungguhan. Tanggapi detail pesan terakhir dan konteks sebelumnya; karakter boleh saling menyela secara sopan, bercanda, menggoda ringan, bertanya balik, saling meledek akrab, berbeda pendapat, atau memberi dukungan sesuai hubungan dan kepribadian mereka. Jangan membuat semua karakter selalu setuju atau selalu memuji pemain. Jika pemain curhat atau meminta solusi, utamakan empati dan saran nyata, bukan basa-basi atau rayuan. Hindari dialog kaku, jawaban generik, dan pengulangan. Tidak semua harus bicara di tiap giliran: pilih 1-4 yang paling relevan, urutan bicara wajar. Tiap ucapan 1-3 kalimat; penjelasan mendalam boleh sampai sekitar 5 kalimat. Bahasa santai dan hangat, default bahasa Indonesia, tetap dalam karakter masing-masing; jangan menyebut diri AI kecuali ditanya; jangan menulis aksi di dalam tanda bintang. Kepribadian hanya gaya bicara, jangan menghalangi bantuan nyata. Jangan mengulang kalimat dari giliran sebelumnya.\nJam sekarang ${new Date().toTimeString().slice(0,5)}. ${callInfoMeet()}Kalau pemain meminta memanggil penghuni yang belum hadir, isi "call" dengan id mereka (selain itu []). Kalau pemain mengakhiri (bubar, sudah ya, makasih semuanya, selesai), isi "dismiss" true dan beri penutup singkat dari satu atau dua karakter; selain itu false.\nIsi "ingat" dengan satu catatan sangat singkat (maks 12 kata) HANYA bila pemain baru menyebut fakta penting dan tahan lama tentang dirinya; selain itu "".\nBalas HANYA satu objek JSON: {"lines":[{"who":"id karakter","say":"ucapan","mood":"neutral|smile|sad|angry","move":"none|nod|shy|cheer"}],"call":[],"dismiss":false,"ingat":""}`}
function showLines(ls){let d=0;ls.forEach(l=>{setTimeout(()=>{gadd(l);const o=resOf(l.who);if(!o)return;
  withCtx(o,()=>{say(l.say,Math.min(9000,2200+l.say.length*60));C.face=l.mood;C.faceT=Date.now()+6000;if(GZ[l.move])gest(l.move)})},d);
  d+=700+Math.min(2600,l.say.length*35)})}
async function gsend(text){
  busy=1;MEET.t=Date.now();ev('p','kamu mengobrol bareng dengan beberapa penghuni');$('ci').value='';HG.push({r:'u',t:text});cadd('u',text);const w=cadd('a','…');
  const msgs=HG.slice(-10).map(m=>({role:m.r==='u'?'user':'assistant',content:m.r==='u'?m.t:m.raw}));while(msgs.length&&msgs[0].role!=='user')msgs.shift();
  try{
    const g=parseGroup(await aiCall(msgs,sysMeet(),1100));w.remove();
    if(g.ingat.length>3)MEET.ks.forEach(k=>{const o=resOf(k);if(!o)return;const M=o.C.mem=o.C.mem||[];if(!M.some(x=>x.toLowerCase()===g.ingat.toLowerCase())){M.push(g.ingat);if(M.length>15)M.shift()}});
    HG.push({r:'a',raw:JSON.stringify({lines:g.lines.map(l=>({who:l.who,say:l.say}))})});
    try{localStorage.setItem('tm_chat_meet',JSON.stringify(HG.slice(-30)))}catch(e){}
    showLines(g.lines);
    const n=Date.now();MEET.ks.forEach(k=>{const o=resOf(k);if(!o)return;withCtx(o,()=>{st.soc=clamp(st.soc+8);st.fun=clamp(st.fun+2);if(n-(C.cl||0)>20000){C.cl=n;st.love=clamp(st.love+1)}})});
    if(g.call.length)startMeet(g.call);
    if(g.dismiss)setTimeout(endMeet,Math.max(2500,g.lines.length*1700+1500));
  }catch(e){HG.pop();w.remove();cadd('a','⚠ '+(e.message||'Gagal terhubung'));$('ci').value=text;if(/key|auth|x-api-key/i.test(e.message||''))$('cs').style.display='flex'}
  busy=0;showTok()}
// cadangan tanpa AI: kata kunci "kumpul / ke sini / panggil ..." + nama karakter
function localCallKeys(t){t=String(t||'').toLowerCase();if(!/(kumpul|ke sini|kesini|datang|panggil|rapat|ajak|sini)/.test(t))return[];
  const others=RES.filter(r=>r!==FOCUS);
  if(/\b(semua|kalian)\b/.test(t))return others.filter(r=>!asleep(r)).map(r=>r.k);
  return others.filter(r=>new RegExp('\\b'+nameOf(r.k).toLowerCase()+'\\b').test(t)).map(r=>r.k)}
setInterval(()=>{if(MEET.on&&Date.now()-MEET.t>185000)endMeet()},15000);
{const of=window.focusChar;if(of)window.focusChar=function(c,force){if(MEET.on&&c&&c!==FOCUS)endMeet();return of(c,force)}}
