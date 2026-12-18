// The browser calls Java only. The AI API key stays on the server.
const page=document.body.dataset.page, $=id=>document.getElementById(id);
const e=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const date=v=>v?new Date(v).toLocaleString():'—', pct=v=>v==null?'—':`${v}%`;
const charts={};let me,recognition,timer;
async function api(path,method='GET',body) {
  const headers={};
  if(method!=='GET') {
    const res=await fetch('/api/auth/csrf',{credentials:'same-origin'});
    if(!res.ok)throw new Error('Refresh the page to verify your session.');
    const csrf=await res.json();headers[csrf.headerName]=csrf.token;
  }
  const file=body instanceof FormData;
  if(body!==undefined&&!file)headers['Content-Type']='application/json';
  const res=await fetch(path,{method,headers,credentials:'same-origin',body:body===undefined?undefined:file?body:JSON.stringify(body)});
  const raw=await res.text();let data;
  try{data=raw?JSON.parse(raw):null;}catch{throw new Error('Unexpected response from the server.');}
  if(!res.ok) {
    if(res.status===401&&document.body.dataset.public!=='true')location.replace('/login.html?expired=1');
    throw new Error(Object.entries(data?.errors||{}).map(([k,v])=>`${k}: ${v}`).join(' • ')||data?.message||'Request failed. Please retry.');
  }return data;
}
function message(text,success=false){$('message').textContent=text;$('message').className=`alert alert-${success?'success':'danger'}`;$('message').scrollIntoView({block:'nearest'});}
async function busy(button,action) {
  const label=button.textContent;button.disabled=true;button.textContent='Working…';$('message').className='alert d-none';
  try{await action();}catch(error){message(error.message||'Cannot connect to the server.');}finally{button.disabled=false;button.textContent=label;}
}
function form(id,action){$(id)?.addEventListener('submit',event=>{event.preventDefault();busy(event.target.querySelector('button:not([type=button])'),()=>action(event.target));});}
function select(id,values,value){$(id).innerHTML=values.map(v=>`<option value="${e(v)}">${e(v)}</option>`).join('');if(values.includes(value))$(id).value=value;}
function list(values,empty='None identified.'){return values?.length?`<ul>${values.map(v=>`<li>${e(v)}</li>`).join('')}</ul>`:`<p class="text-secondary">${e(empty)}</p>`;}
function cards(id,items){$(id).innerHTML=items.map(([label,value])=>`<div class="col-6 col-lg-3"><section class="card p-3 h-100"><p class="stat-label">${e(label)}</p><div class="stat-value">${e(value??'—')}</div></section></div>`).join('');}
function chart(id,labels,values,type='bar',label='Score (%)') {
  if(!$(id)||!window.Chart)return;charts[id]?.destroy();
  charts[id]=new Chart($(id),{type,data:{labels,datasets:[{label,data:values,backgroundColor:type==='line'?'#26705422':['#267054','#75a07f','#b0c8ad','#3c6576','#b59b60','#9180a8'],borderColor:'#267054',borderWidth:2,fill:type==='line',tension:0.2}]},
    options:{responsive:true,maintainAspectRatio:false,plugins:{legend:{display:type==='doughnut'}},scales:type==='doughnut'?{}:{y:{beginAtZero:true,...(label==='Score (%)'?{max:100}:{})},x:{ticks:{maxRotation:30}}}}});
}
function table(rows,admin=false) {
  if(!rows.length)return '<div class="empty">No interviews yet. <a href="/start.html">Start your first interview.</a></div>';
  return `<div class="table-responsive"><table class="table"><thead><tr>${admin?'<th>Student</th>':''}<th>Role / type</th><th>Difficulty</th><th>Mode</th><th>Score</th><th>Date</th><th>Action</th></tr></thead><tbody>${rows.map(i=>`<tr>${admin?`<td>${e(i.candidateName)}</td>`:''}<td><strong>${e(i.jobRole)}</strong><div class="small text-secondary">${e(i.interviewType)} · ${i.numberOfQuestions} questions</div></td><td>${e(i.difficulty)}</td><td><span class="badge-soft">${e(i.mode)}</span></td><td>${e(pct(i.overallScore))}</td><td class="small">${e(date(i.startTime))}</td><td>${i.status==='COMPLETED'?`<a class="btn btn-sm btn-outline-secondary" href="/report.html?id=${i.id}${admin?'&admin=1':''}">Report</a>`:admin?'In progress':`<a class="btn btn-sm btn-outline-secondary" href="/interview.html?id=${i.id}">Resume</a>`}</td></tr>`).join('')}</tbody></table></div>`;
}
function interviewId(){const id=new URLSearchParams(location.search).get('id');if(!id||!/^\d+$/.test(id))throw new Error('Select an interview from History first.');return id;}
form('register-form',async f=>{
  const password=f.elements.password.value;
  if(password.length<8)throw new Error('Use at least 8 characters for your password.');
  if(password!==$('confirm-password').value)throw new Error('Passwords do not match.');
  if(new TextEncoder().encode(password).length>72)throw new Error('Password must be at most 72 UTF-8 bytes.');
  await api('/api/auth/register','POST',{name:f.elements.name.value.trim(),email:f.elements.email.value.trim(),password});location.assign('/login.html?registered=1');
});
form('login-form',async f=>{const u=await api('/api/auth/login','POST',{email:f.elements.email.value.trim(),password:f.elements.password.value});location.assign(u.role==='ADMIN'?'/admin.html':'/dashboard.html');});

async function loadStats() {
  const d=await api(`/api/performance/dashboard?mode=${$('stats-mode').value}`);
  $('mode-note').textContent=d.mode==='PRACTICE'?'Practice scores show keyword coverage only, not correctness or communication quality.':'AI scores are learning feedback and can vary between interviews.';
  cards('stats',[['Completed interviews',d.totalInterviews],['Average score',pct(d.averageScore)],['Best score',pct(d.bestScore)],['Latest score',pct(d.latestScore)],['Questions attempted',d.questionsAttempted],['Strongest topic',d.strongestTopic],['Weakest topic',d.weakestTopic],['Improvement',d.improvementPoints==null?'—':`${d.improvementPoints>0?'+':''}${d.improvementPoints} points`]]);
  chart('history-chart',d.history.map((_,n)=>`Interview ${n+1}`),d.history.map(i=>i.overallScore),'line');
  $('history-empty').textContent=d.history.length?'Scores are out of 100. Improvement compares your first and latest completed interview in this mode.':'Complete an interview in this mode to see your progress.';
  if(page==='dashboard') {
    $('continue').innerHTML=d.inProgress.length?`<div class="card p-4"><h2 class="h5">Continue where you left off</h2>${table(d.inProgress)}</div>`:'';
    $('next-step').textContent=d.weakestTopic?`Review ${d.weakestTopic}, then practice explaining it with an example.`:'Complete your profile and take your first mock interview.';
  }else {
    chart('topic-chart',Object.keys(d.topicScores),Object.values(d.topicScores));chart('category-chart',Object.keys(d.categoryScores),Object.values(d.categoryScores));
    const scores=Object.values(d.topicScores);chart('strength-chart',['At least 70%','Below 70%'],[scores.filter(s=>s>=70).length,scores.filter(s=>s<70).length],'doughnut','Topics');
    $('performance-table').innerHTML=`<section class="card p-4"><h2 class="h5">Scores in detail</h2>${table(d.history)}<p class="small">Relative improvement: ${d.improvementPercentage==null?'requires two interviews and a nonzero starting score':`${e(d.improvementPercentage)}%`}. Strong topics score at least 70%.</p></section>`;
  }
}
async function profile() {
  const options=await api('/api/interviews/options');$('name').value=me.name;$('email').value=me.email;$('phone').value=me.phone||'';
  select('targetRole',options.roles,me.targetRole);$('experienceLevel').value=me.experienceLevel||'Fresher';$('skills').value=me.skills.join(', ');
  form('profile-form',async f=>{const skills=[...new Set(f.elements.skills.value.split(',').map(s=>s.trim()).filter(Boolean))];if(skills.length>20)throw new Error('Use at most 20 skills.');
    me=await api('/api/users/profile','PUT',{name:f.elements.name.value.trim(),phone:f.elements.phone.value.trim(),targetRole:f.elements.targetRole.value,experienceLevel:f.elements.experienceLevel.value,skills});$('nav-name').textContent=me.name;message('Profile saved.',true);});
}
async function setupStart() {
  const options=await api('/api/interviews/options');select('jobRole',options.roles,me.targetRole||'Java Developer');select('interviewType',options.categories,'Technical Interview');
  $('mode').querySelector('[value=AI]').disabled=!options.aiAvailable;
  $('ai-status').textContent=options.aiAvailable?'AI mode is available. Practice mode works without sending content to an external AI service.':'Practice mode is ready. AI is not configured on this server; your administrator can enable it.';
  const update=()=>{const ai=$('mode').value==='AI';$('ai-consent-box').classList.toggle('d-none',!ai);$('followUps').disabled=!ai;if(!ai)$('followUps').checked=false;};$('mode').addEventListener('change',update);update();
  form('start-form',async f=>{const useAi=f.elements.mode.value==='AI';if(useAi&&!$('ai-consent').checked)throw new Error('Confirm sending this interview content to OpenAI.');
    const result=await api('/api/interviews/start','POST',{jobRole:f.elements.jobRole.value,interviewType:f.elements.interviewType.value,difficulty:f.elements.difficulty.value,numberOfQuestions:Number(f.elements.numberOfQuestions.value),useAi,followUps:f.elements.followUps.checked});location.assign(`/interview.html?id=${result.id}`);});
}
function feedback(v) {
  return `<div class="feedback"><div class="d-flex justify-content-between flex-wrap"><h3 class="h4">Answer feedback</h3><strong class="h4">${e(v.score)} / 10</strong></div><p class="small text-secondary">${v.evaluator==='PRACTICE'?'Practice keyword check — not an AI assessment.':'AI evaluation of this answer.'}</p><div class="row"><div class="col-md-6"><h4 class="h6">${v.evaluator==='PRACTICE'?'Reference terms detected':'Correct points'}</h4>${list(v.correctPoints,'No matching points identified.')}</div><div class="col-md-6"><h4 class="h6">${v.evaluator==='PRACTICE'?'Reference terms not detected':'Missing points'}</h4>${list(v.missingPoints,'No missing points identified.')}</div></div><p class="answer-text">${e(v.feedback)}</p><h4 class="h6">${v.evaluator==='PRACTICE'?'Reference answer':'Improved answer'}</h4><div class="phase-note answer-text">${e(v.improvedAnswer)}</div></div>`;
}
function renderInterview(i) {
  if(i.status==='COMPLETED'){location.replace(`/report.html?id=${i.id}`);return;}
  const q=i.answers[i.answers.length-1];$('interview-meta').innerHTML=[i.jobRole,i.interviewType,i.difficulty,i.mode].map(s=>`<span class="badge-soft">${e(s)}</span>`).join('');
  $('question-progress').textContent=`Question ${q.position} of ${i.numberOfQuestions} · ${i.answeredCount} answered`;$('progress').value=i.answeredCount/i.numberOfQuestions*100;
  $('interview-content').innerHTML=`<p class="eyebrow">${e(q.topic)} · ${e(q.source.replaceAll('_',' '))}</p><h2 class="question-title">${e(q.questionText)}</h2>${q.evaluation?
    `<h3 class="h6 mt-4">Your answer</h3><p class="answer-text">${e(q.userAnswer)}</p>${feedback(q.evaluation)}<button id="next-question" class="btn btn-primary mt-4">${i.answeredCount===i.numberOfQuestions?'Finish and view report →':'Next question →'}</button>`:
    `<form id="answer-form" class="mt-4"><label for="answer" class="form-label">Your answer</label><textarea id="answer" class="form-control" rows="8" maxlength="10000" required placeholder="Explain your approach and include an example…"></textarea><div class="d-flex gap-2 flex-wrap mt-3"><button class="btn btn-primary" type="submit">Submit answer</button><button id="voice-start" class="btn btn-outline-secondary" type="button">Start voice input</button><button id="voice-stop" class="btn btn-outline-secondary" type="button" disabled>Stop voice input</button></div><p id="voice-status" class="small text-secondary mt-2" aria-live="polite"></p><p class="small text-secondary">Voice is optional and browser support varies. Recognition may use your browser provider's speech service. Review the transcript before submitting.</p></form>`}`;
  if(q.evaluation)$('next-question').addEventListener('click',event=>busy(event.target,async()=>{const done=i.answeredCount===i.numberOfQuestions;const result=await api(`/api/interviews/${i.id}/${done?'finish':'next-question'}`,'POST');if(done)location.assign(`/report.html?id=${i.id}`);else renderInterview(result);}));
  else{form('answer-form',async()=>{recognition?.stop();renderInterview(await api(`/api/interviews/${i.id}/answer`,'POST',{answerId:q.id,answer:$('answer').value}));});voice();}
  clearInterval(timer);const tick=()=>{const s=Math.max(0,Math.floor((Date.now()-new Date(i.startTime).getTime())/1000));$('timer').textContent=`${String(Math.floor(s/60)).padStart(2,'0')}:${String(s%60).padStart(2,'0')}`;};tick();timer=setInterval(tick,1000);
}
function voice() {
  const Speech=window.SpeechRecognition||window.webkitSpeechRecognition,start=$('voice-start'),stop=$('voice-stop'),status=$('voice-status'),answer=$('answer');
  if(!Speech){start.disabled=true;status.textContent='Voice input is unsupported in this browser. Please type your answer.';return;}
  recognition=new Speech();recognition.lang='en-US';recognition.continuous=true;recognition.interimResults=false;
  recognition.onresult=event=>{for(let n=event.resultIndex;n<event.results.length;n++)if(event.results[n].isFinal)answer.value=(answer.value+' '+event.results[n][0].transcript).trim().slice(0,10000);};
  recognition.onerror=event=>{status.textContent=`Voice stopped (${event.error}). You can still type.`;};recognition.onend=()=>{start.disabled=false;stop.disabled=true;if(status.textContent==='Listening…')status.textContent='Recording stopped. Review your answer.';};
  start.addEventListener('click',()=>{try{recognition.start();start.disabled=true;stop.disabled=false;status.textContent='Listening…';}catch{status.textContent='Could not start voice input. Try again.';}});stop.addEventListener('click',()=>recognition.stop());
}
async function report() {
  const id=interviewId(),admin=new URLSearchParams(location.search).get('admin')==='1';const r=await api(admin?`/api/admin/interviews/${id}/report`:`/api/interviews/${id}/report`);
  $('report-content').innerHTML=`<section class="card p-4 mb-4"><div class="row align-items-center"><div class="col-md-8"><span class="badge-soft">${e(r.mode)} · ${e(r.performanceLevel)}</span><h2 class="h3 mt-3">${e(r.candidateName)}</h2><p>${e(r.jobRole)} · ${e(r.interviewType)} · ${e(r.difficulty)}</p><p class="small">Completed ${e(date(r.endTime))}</p></div><div class="col-md-4 text-md-end"><div class="score-big">${e(r.overallScore)}%</div><p>Overall score</p></div></div><p class="small text-secondary">${r.mode==='PRACTICE'?'This report measures reference keyword coverage only. Correctness, technical knowledge, and communication are not assessed in Practice mode.':'AI feedback is a learning aid. Communication scores reflect written clarity, not voice or confidence.'}</p></section><div id="report-stats" class="row g-3 mb-4"></div>
    <div class="row g-4"><div class="col-lg-6"><section class="card p-4 h-100"><h2 class="h5">Strengths (70% or above)</h2>${list(r.strengths)}<h2 class="h5 mt-3">Topics to improve</h2>${list(r.weaknesses)}</section></div><div class="col-lg-6"><section class="card p-4"><h2 class="h5">Topic scores</h2><div class="chart-box"><canvas id="report-chart" role="img" aria-label="Topic scores"></canvas></div>${list(Object.entries(r.topicScores).map(([k,v])=>`${k}: ${v}%`))}</section></div></div><section class="card p-4 my-4"><h2 class="h4">Recommended study plan</h2><p class="plan-text">${e(r.recommendation)}</p></section><h2 class="h4">Question-by-question review</h2>${r.answers.map(a=>`<details class="card p-4 mb-3"><summary><strong>${a.position}. ${e(a.questionText)}</strong><span class="badge-soft ms-2">${e(a.evaluation.score)}/10</span></summary><h3 class="h6">Your answer</h3><p class="answer-text">${e(a.userAnswer)}</p>${feedback(a.evaluation)}</details>`).join('')}`;
  cards('report-stats',[['Questions',r.numberOfQuestions],['Answers ≥7/10',r.correctAnswers],['Average answer',`${r.averageAnswerScore}/10`],['Knowledge',pct(r.technicalKnowledge)],['Written clarity',pct(r.communication)],['Accuracy',pct(r.accuracy)]]);
  chart('report-chart',Object.keys(r.topicScores),Object.values(r.topicScores));$('print-report').addEventListener('click',()=>{document.querySelectorAll('details').forEach(d=>d.open=true);window.print();});
}
function renderResume(r){$('resume-content').innerHTML=!r.uploaded?'<div class="empty">No resume uploaded yet.</div>':`<section class="card p-4"><h2 class="h5">${e(r.fileName)}</h2><p class="small">Uploaded ${e(date(r.uploadedAt))}</p><div class="row">${Object.entries(r.sections).map(([k,v])=>`<div class="col-md-6"><h3 class="h6">${e(k)}</h3>${list(v,'No section detected. Check full text below.')}</div>`).join('')}</div><details><summary>View all extracted text</summary><pre class="mt-3">${e(r.text)}</pre></details><a href="/start.html" class="mt-3">Start a resume-based interview →</a></section>`;}
async function resume(){renderResume(await api('/api/resume'));form('resume-form',async f=>{const file=$('resume-file').files[0];if(!file||file.size>5*1024*1024||!file.name.toLowerCase().endsWith('.pdf'))throw new Error('Choose a PDF smaller than 5 MB.');renderResume(await api('/api/resume/upload','POST',new FormData(f)));message('Resume text extracted. Review it below.',true);});}
async function plans(){const rows=await api('/api/recommendations');$('plans').innerHTML=rows.length?rows.map(p=>`<div class="col-lg-6"><section class="card p-4 h-100"><span class="eyebrow">${e(p.mode)} STUDY PLAN</span><h2 class="h4 mt-2">${e(p.jobRole)}</h2><p class="small">${e(date(p.createdAt))}</p><p class="plan-text">${e(p.text)}</p><a href="/report.html?id=${p.interviewId}">Review interview →</a></section></div>`).join(''):'<div class="empty">Complete an interview for your first study plan. <a href="/start.html">Start now.</a></div>';}

let bank=[],bankPage=0;
function renderQuestions() {
  const query=$('question-search').value.toLowerCase(),filtered=bank.filter(q=>[q.questionText,q.topic,q.jobRole,q.category,q.difficulty].join(' ').toLowerCase().includes(query));
  const pages=Math.max(1,Math.ceil(filtered.length/20));bankPage=Math.min(bankPage,pages-1);
  $('admin-questions').innerHTML=`<div class="table-responsive"><table class="table"><thead><tr><th>Question / topic</th><th>Role / category</th><th>Difficulty</th><th>Actions</th></tr></thead><tbody>${filtered.slice(bankPage*20,bankPage*20+20).map(q=>`<tr><td>${e(q.questionText)}<div class="small text-secondary">${e(q.topic)}${q.aiGenerated?' · AI generated':''}</div></td><td>${e(q.jobRole)}<div class="small">${e(q.category)}</div></td><td>${e(q.difficulty)}</td><td><button class="btn btn-sm btn-outline-secondary mb-2" data-edit="${q.id}">Edit</button> <button class="btn btn-sm btn-outline-danger" data-delete="${q.id}">Delete</button></td></tr>`).join('')}</tbody></table></div>${filtered.length?'':'<p>No matching questions.</p>'}`;
  $('questions-page').textContent=`Page ${bankPage+1} of ${pages} · ${filtered.length} questions`;$('questions-prev').disabled=bankPage===0;$('questions-next').disabled=bankPage>=pages-1;
  $('admin-questions').querySelectorAll('[data-edit]').forEach(b=>b.addEventListener('click',()=>{const q=bank.find(v=>v.id===Number(b.dataset.edit));for(const [id,value] of Object.entries({'question-id':q.id,'q-role':q.jobRole,'q-category':q.category,'q-difficulty':q.difficulty,'q-topic':q.topic,'q-text':q.questionText,'q-answer':q.expectedAnswer,'q-points':q.keyPoints}))$(id).value=value;$('question-editor').open=true;$('question-editor').scrollIntoView();}));
  $('admin-questions').querySelectorAll('[data-delete]').forEach(b=>b.addEventListener('click',()=>{if(confirm('Delete this question? Saved interview answers will remain unchanged.'))busy(b,async()=>{await api(`/api/admin/questions/${b.dataset.delete}`,'DELETE');await reloadQuestions();message('Question deleted.',true);});}));
}
async function reloadQuestions(){bank=await api('/api/admin/questions');renderQuestions();}
async function adminUsers() {
  const users=await api('/api/admin/users');$('admin-users').innerHTML=`<div class="table-responsive"><table class="table"><thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead><tbody>${users.map(u=>`<tr><td>${e(u.name)}</td><td>${e(u.email)}</td><td>${e(u.role)}</td><td>${u.active?'Active':'Inactive'}</td><td>${u.role==='ADMIN'?'Protected admin account':`<button class="btn btn-sm btn-outline-secondary" data-user="${u.id}" data-active="${!u.active}">${u.active?'Deactivate':'Activate'}</button> <button class="btn btn-sm btn-outline-danger" data-remove="${u.id}">Delete</button>`}</td></tr>`).join('')}</tbody></table></div>`;
  $('admin-users').querySelectorAll('[data-user]').forEach(b=>b.addEventListener('click',()=>busy(b,async()=>{await api(`/api/admin/users/${b.dataset.user}`,'PATCH',{active:b.dataset.active==='true'});await adminUsers();message('User status updated.',true);})));
  $('admin-users').querySelectorAll('[data-remove]').forEach(b=>b.addEventListener('click',()=>{if(confirm('Permanently delete this student and all their interviews, feedback, and resume data?'))busy(b,async()=>{await api(`/api/admin/users/${b.dataset.remove}`,'DELETE');await adminUsers();await adminOverview();message('Student and related data deleted.',true);});}));
}
async function adminOverview(){const d=await api('/api/admin/dashboard');cards('admin-stats',[['Total users',d.totalUsers],['Total interviews',d.totalInterviews],['Completed today',d.completedToday],['Completed overall',d.completedInterviews],['AI average',pct(d.averageByMode.AI)],['Practice average',pct(d.averageByMode.PRACTICE)],['Most popular role',d.mostSelectedRole],['Date timezone',d.zone]]);$('recent-users').innerHTML=list(d.recentUsers.map(u=>`${u.name} · ${u.email}`));$('recent-interviews').innerHTML=table(d.recentInterviews,true);chart('roles-chart',Object.keys(d.roleCounts),Object.values(d.roleCounts),'bar','Interviews');}
async function catalog(){const o=await api('/api/interviews/options');select('q-role',o.roles);select('q-category',o.categories);$('catalog-list').innerHTML=`<h2 class="h6 mt-4">Roles</h2>${list(o.roles)}<h2 class="h6">Categories</h2>${list(o.categories)}`;}
async function admin() {
  if(me.role!=='ADMIN')throw new Error('This page is for administrators only.');await adminOverview();await catalog();
  document.querySelectorAll('[data-panel]').forEach(button=>button.addEventListener('click',async()=>{const target=button.dataset.panel;document.querySelectorAll('[id^=panel-]').forEach(p=>p.hidden=p.id!==`panel-${target}`);document.querySelectorAll('[data-panel]').forEach(b=>b.classList.toggle('active',b===button));
    try{if(target==='users')await adminUsers();if(target==='questions')await reloadQuestions();if(target==='interviews')$('admin-interviews').innerHTML=table(await api('/api/admin/interviews'),true);}catch(error){message(error.message);}}));
  $('question-search').addEventListener('input',()=>{bankPage=0;renderQuestions();});$('questions-prev').addEventListener('click',()=>{bankPage--;renderQuestions();});$('questions-next').addEventListener('click',()=>{bankPage++;renderQuestions();});
  $('question-reset').addEventListener('click',()=>{$('question-form').reset();$('question-id').value='';});
  form('question-form',async()=>{const id=$('question-id').value;await api(`/api/admin/questions${id?'/'+id:''}`,id?'PUT':'POST',{questionText:$('q-text').value,expectedAnswer:$('q-answer').value,keyPoints:$('q-points').value,jobRole:$('q-role').value,category:$('q-category').value,difficulty:$('q-difficulty').value,topic:$('q-topic').value});$('question-form').reset();$('question-id').value='';await reloadQuestions();message('Question saved.',true);});
  form('catalog-form',async()=>{await api('/api/admin/catalog','POST',{kind:$('catalog-kind').value,name:$('catalog-name').value});$('catalog-name').value='';await catalog();message('Catalog updated. Add matching bank questions for Practice mode.',true);});
}
async function initialize() {
  if(page==='login'){const query=new URLSearchParams(location.search);if(query.has('registered'))message('Account created. Log in to begin.',true);if(query.has('expired'))message('Your session ended or your account is unavailable. Please log in again.');}
  if(document.body.dataset.public==='true')return;
  me=await api('/api/users/profile');$('nav-name').textContent=me.name;$('admin-link').classList.toggle('d-none',me.role!=='ADMIN');document.querySelector(`.subnav a[href="/${page}.html"]`)?.setAttribute('aria-current','page');
  $('logout').addEventListener('click',event=>busy(event.target,async()=>{recognition?.stop();await api('/api/auth/logout','POST');location.replace('/login.html');}));
  if(page==='dashboard'||page==='performance'){await loadStats();$('stats-mode').addEventListener('change',()=>loadStats().catch(error=>message(error.message)));}
  if(page==='profile')await profile();if(page==='start')await setupStart();if(page==='interview')renderInterview(await api(`/api/interviews/${interviewId()}`));
  if(page==='history')$('history-table').innerHTML=table(await api('/api/interviews/history'));if(page==='report')await report();if(page==='resume')await resume();if(page==='recommendations')await plans();if(page==='admin')await admin();
}
initialize().catch(error=>message(error.message||'Unable to load this page.'));
