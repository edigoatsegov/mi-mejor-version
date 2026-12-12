// Puente: la app usa las mismas funciones que en Claude (db, user, downloads),
// pero acá las cumple Firebase (base de datos + login con Google) en tu propio proyecto.
(function(){
  const gate=document.getElementById('login');
  // Sin internet y sin Firebase guardado: la app abre igual con lo del teléfono
  if(!window.firebase){gate.hidden=true;return}
  firebase.initializeApp(window.FB_CONFIG);
  const auth=firebase.auth(),db=firebase.firestore();
  // Guarda una copia en el teléfono: la app abre y funciona aunque no haya internet
  db.enablePersistence({synchronizeTabs:true}).catch(()=>{});
  const ready=new Promise(res=>{auth.onAuthStateChanged(u=>{if(u){gate.hidden=true;res(u)}else{gate.classList.remove('wait');gate.hidden=false}})});
  // Dentro de la app de Android: Google no deja entrar desde la vista web, así que se usa el login nativo
  const NP=window.Capacitor&&Capacitor.isNativePlatform&&Capacitor.isNativePlatform()?Capacitor.Plugins:null;
  document.getElementById('loginBtn').onclick=async()=>{
    const p=new firebase.auth.GoogleAuthProvider();
    const msg=document.getElementById('loginMsg');msg.textContent='';
    if(NP&&NP.FirebaseAuthentication){
      try{const r=await NP.FirebaseAuthentication.signInWithGoogle();
        await auth.signInWithCredential(firebase.auth.GoogleAuthProvider.credential(r.credential.idToken))}
      catch(e){msg.textContent='No se pudo entrar. '+((e&&e.message)||'')}
      return}
    try{await auth.signInWithPopup(p)}
    catch(e){if(e&&(e.code==='auth/popup-blocked'||e.code==='auth/operation-not-supported-in-this-environment'))return auth.signInWithRedirect(p);
      if(e&&e.code!=='auth/popup-closed-by-user'&&e.code!=='auth/cancelled-popup-request')msg.textContent='No se pudo entrar. Revisa tu conexión y prueba otra vez.'}};
  window.mmvSignOut=()=>(NP&&NP.FirebaseAuthentication?NP.FirebaseAuthentication.signOut().catch(()=>{}):Promise.resolve()).then(()=>auth.signOut()).then(()=>{try{localStorage.clear()}catch(e){}location.reload()});
  // Widget del anillo en la pantalla de inicio (solo en la app de Android)
  let lastRing='';
  window.mmvRing=(A,phase)=>{
    if(!NP||!NP.RingWidget)return;
    const o={fuerza:+A.fuerza||0,nut:+A.nut||0,fit:+A.fit||0,phase:phase||'',label:new Date().toLocaleDateString('es',{month:'long'})};
    const k=JSON.stringify(o);if(k===lastRing)return;lastRing=k;
    NP.RingWidget.update(o).catch(()=>{})};
  // Recordatorios programados en el teléfono (solo en la app de Android)
  let lastN='';
  if(NP&&NP.RingWidget)window.mmvNotify=items=>{const k=JSON.stringify(items);if(k===lastN)return;lastN=k;NP.RingWidget.reminders({items}).catch(()=>{})};
  // Compartir archivos (extractos, copia) con el menú de Android: WhatsApp, Drive, etc.
  if(NP&&NP.Filesystem&&NP.Share)window.mmvShareFile=async(blob,name)=>{
    const b64=await new Promise((res,rej)=>{const r=new FileReader();r.onload=()=>res(String(r.result).split(',')[1]);r.onerror=rej;r.readAsDataURL(blob)});
    const w=await NP.Filesystem.writeFile({path:name,data:b64,directory:'CACHE'});
    await NP.Share.share({title:name,files:[w.uri]}).catch(e=>{if(!/cancel/i.test(String(e&&e.message)))throw e})};
  // Huella para desbloquear Dinero y Fotos (solo si el teléfono la tiene configurada)
  if(NP&&NP.BiometricAuthNative)NP.BiometricAuthNative.checkBiometry().then(c=>{if(c&&c.isAvailable)window.mmvBio=async reason=>{
    try{await NP.BiometricAuthNative.internalAuthenticate({reason,androidTitle:'Mi mejor versión',androidSubtitle:reason,cancelTitle:'Usar PIN',allowDeviceCredential:false,androidConfirmationRequired:false});return true}catch(e){return false}}}).catch(()=>{});
  const downloads={async save({filename,data}){
    if(window.mmvShareFile){await window.mmvShareFile(new Blob([data],{type:'application/json'}),filename);return {status:'saved'}}
    const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([data],{type:'application/json'}));a.download=filename;
    document.body.appendChild(a);a.click();setTimeout(()=>{URL.revokeObjectURL(a.href);a.remove()},1000);return {status:'saved'}}};
  window.claude={async use(n){
    if(n==='db')return db;
    if(n==='user')return {id:async()=>(await ready).uid};
    if(n==='downloads')return downloads;
    return null}};
  if('serviceWorker' in navigator)addEventListener('load',()=>navigator.serviceWorker.register('sw.js').catch(()=>{}));
})();
