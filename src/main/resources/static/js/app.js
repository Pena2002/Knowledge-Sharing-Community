const root = document.documentElement;
root.dataset.theme = localStorage.getItem('theme') || 'light';
document.addEventListener('DOMContentLoaded', () => {
    const theme = document.querySelector('#theme');
    function showTheme() {theme.textContent = root.dataset.theme==='dark' ? '☀' : '☾';}
    showTheme();
    theme.onclick = () => {
        root.dataset.theme = root.dataset.theme==='dark' ? 'light' : 'dark';
        localStorage.setItem('theme', root.dataset.theme);
        showTheme();
    };
    document.querySelector('#language').onchange = event => {
        const url = new URL(location.href);
        url.searchParams.set('lang',event.target.value);
        location.assign(url);
    };
    document.querySelectorAll('[data-confirm]').forEach(form => {
        form.onsubmit = () => confirm(form.dataset.confirm);
    });
    document.addEventListener('click',event=>{
        if(!event.target.closest('details')) document.querySelector('details[open]')?.removeAttribute('open');
    });
});

document.addEventListener('DOMContentLoaded', () => {
    document.querySelector('#print')?.addEventListener('click', () => window.print());
    const editor = document.querySelector('#writing');
    if (editor) {
        const count = document.querySelector('#count');
        const form = document.querySelector('#articleForm');
        const update = () => {
            count.textContent = editor.innerText.trim().length + ' / 20 000';
            document.querySelectorAll('[data-cmd]').forEach(button => {
                if (['bold','italic','underline','insertOrderedList','insertUnorderedList'].includes(button.dataset.cmd))
                    button.setAttribute('aria-pressed',document.queryCommandState(button.dataset.cmd));
            });
        };
        document.querySelectorAll('[data-cmd]').forEach(button => {
            button.addEventListener('mousedown', event => event.preventDefault());
            button.addEventListener('click', () => {
                editor.focus();
                document.execCommand(button.dataset.cmd,false,button.dataset.value||null);
                update();
            });
        });
        editor.addEventListener('paste', event => {
            event.preventDefault();
            document.execCommand('insertText',false,event.clipboardData.getData('text/plain'));
        });
        editor.addEventListener('drop', event => event.preventDefault());
        editor.addEventListener('input', update);
        editor.addEventListener('keyup',update);
        editor.addEventListener('mouseup',update);
        form.addEventListener('submit', event => {
            const size=editor.innerText.trim().length;
            if (!size || size>20000) {
                event.preventDefault();
                editor.focus();
                count.textContent=count.dataset.error;
            } else form.elements.rich.value=editor.innerHTML;
        });
        update();
    }
    document.querySelector('#findPeer')?.addEventListener('input', event => {
        const query = event.target.value.toLowerCase().trim();
        document.querySelectorAll('.contact').forEach(item => {
            item.hidden=!item.textContent.toLowerCase().includes(query);
        });
    });
    const thread=document.querySelector('#thread');
    if(!thread) return;
    thread.scrollTop=thread.scrollHeight;
    const poll=async()=>{
        try {
            if(document.hidden) return;
            const after=thread.lastElementChild?.dataset.id || 0;
            const response=await fetch('/messages/'+thread.dataset.peer+'/updates?after='+after,{cache:'no-store'});
            if (response.redirected || response.status===403) {
                location.replace('/login');
                return;
            }
            if (!response.ok) return;
            const atBottom=thread.scrollHeight-thread.scrollTop-thread.clientHeight<70;
            for (const row of await response.json()) {
                const item=document.createElement('div');
                item.dataset.id=row.id;
                item.className=String(row.sender)===thread.dataset.self?'bubble outgoing':'bubble';
                const stamp=document.createElement('time');
                stamp.textContent=row.stamp;
                item.textContent=row.body;
                item.append(stamp);
                thread.append(item);
            }
            if(atBottom) thread.scrollTop=thread.scrollHeight;
        } catch {
            // The next poll retries after the local server reconnects.
        } finally {
            setTimeout(poll,4000);
        }
    };
    setTimeout(poll,4000);
});

document.addEventListener('DOMContentLoaded',()=>{
 const status=document.querySelector('#status');
 if(!status)return;
 const strings=status.dataset;
 let timer;
 function toast(s){
   status.textContent=s;status.hidden=false;
   clearTimeout(timer);timer=setTimeout(()=>status.hidden=true,3000);
 }
 function link(url,text){
   const a=document.createElement('a');a.href=url;a.textContent=text;return a;
 }
 async function active(){
   if(document.hidden)return;
   try{
     const res=await fetch('/api/online');
     const list=await res.json();
     document.querySelector('#presence')?.replaceChildren(...list.map(u=>link('/people/'+u.id,u.name)));
   }catch{}
 }
 if(Number(strings.user)){active();setInterval(active,40000)}
 const chart=document.querySelector('#chartMode');
 if(chart)chart.onchange=()=>{
   document.querySelectorAll('.chart progress').forEach(p=>{
     p.max=Math.max(1,Number(chart.selectedOptions[0].dataset.total));
     p.value=p.dataset[chart.value];p.nextElementSibling.textContent=p.value;
   });
 };
 document.querySelectorAll('form.search[action="/knowledge"] input[name=q]').forEach(input=>{
   const box=document.createElement('div');
   box.className='suggestions';box.hidden=true;input.form.append(box);input.autocomplete='off';
   let delay,request;
   input.oninput=()=>{
     clearTimeout(delay);request?.abort();box.hidden=true;
     const q=input.value.trim();if(!q)return;
     delay=setTimeout(async()=>{
       request=new AbortController();
       try{
         const list=await (await fetch('/api/search?q='+encodeURIComponent(q),{signal:request.signal})).json();
         box.replaceChildren(...list.map(a=>link('/read/'+a.id,a.title+' · '+a.author)));
         if(!list.length)box.textContent=strings.none;
         box.hidden=document.activeElement!==input;
       }catch{}
     },220);
   };
   input.form.addEventListener('focusout',e=>{if(!input.form.contains(e.relatedTarget))box.hidden=true});
   input.onkeydown=e=>{if(e.key==='Escape'){request?.abort();clearTimeout(delay);box.hidden=true}};
 });
 document.querySelectorAll('input[type=file]').forEach(input=>{
   const hint=document.createElement('small');hint.textContent=strings.drop;input.before(hint);
   input.ondragover=e=>{e.preventDefault();input.classList.add('dropping')};
   input.ondragleave=()=>input.classList.remove('dropping');
   input.ondrop=e=>{
     e.preventDefault();input.classList.remove('dropping');
     const files=e.dataTransfer.files;
     if(!files.length||(!input.multiple&&files.length>1)){toast(strings.error);return}
     input.files=files;input.dispatchEvent(new Event('change',{bubbles:true}));
   };
 });
 const editor=document.querySelector('#builder');
 if(editor){
   const plus=editor.querySelector('#plus'),minus=editor.querySelector('#minus');
   function resize(add){
     const fields=editor.querySelectorAll('fieldset');
     if(add){
       const copy=fields[0].cloneNode(true);
       copy.querySelectorAll('input').forEach(el=>el.value='');
       copy.querySelector('b').textContent=fields.length+1;
       fields[fields.length-1].after(copy);copy.querySelector('input').focus();
     }else fields[fields.length-1].remove();
     const n=editor.querySelectorAll('fieldset').length;
     plus.disabled=n>=20;minus.disabled=n<=1;
   }
   plus.onclick=()=>resize(true);minus.onclick=()=>resize(false);
   editor.onsubmit=e=>{
     for(const row of editor.querySelectorAll('fieldset')){
       const choices=Array.from(row.querySelectorAll('input')).slice(1).map(i=>i.value.trim());
       if(new Set(choices).size!==3){e.preventDefault();toast(strings.error);row.querySelector('[name=a]').focus();return}
     }
   };
 }
 document.addEventListener('submit',async e=>{
   const form=e.target;
   if(e.defaultPrevented)return;
   const blank=Array.from(form.querySelectorAll('input[required]:not([type]),textarea[required]')).find(el=>!el.value.trim());
   if(blank){e.preventDefault();blank.focus();toast(strings.error);return}
   if(!form.closest('article')||!['like','dislike','bookmark','follow','comment'].includes(e.submitter?.value))return;
   e.preventDefault();
   if(form.ariaBusy==='true')return;
   form.setAttribute('aria-busy','true');
   const comment=e.submitter.value==='comment';
   try{
     const data=new URLSearchParams(new FormData(form,e.submitter));
     const response=await fetch(form.getAttribute("action"),{method:'POST',body:data});
     const page=new DOMParser().parseFromString(await response.text(),'text/html');
     const selector=comment?'.discussion':'article > form.actions';
     const next=page.querySelector(selector);
     if(!response.ok||!next)throw Error();
     if(comment){
       const report=document.querySelector('.discussion input[name=body]');
       if(report)next.querySelector('input[name=body]').value=report.value;
       next.querySelectorAll('[data-confirm]').forEach(f=>f.onsubmit=()=>confirm(f.dataset.confirm));
     }
     document.querySelector(selector).replaceWith(next);toast(strings.ok);
   }catch{toast(strings.error)}finally{form.removeAttribute('aria-busy')}
 });
});
