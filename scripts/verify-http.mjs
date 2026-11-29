import assert from 'node:assert/strict';
import {randomUUID} from 'node:crypto';
import {writeFile, mkdir} from 'node:fs/promises';

// This write scenario is deliberately restricted to a disposable LOCAL database.
const base = 'http://127.0.0.1:18080';
const output = process.argv[2] ?? 'target/http-verification.json';
const entries = [];
const password = randomUUID() + '!';
const redact = (value) => JSON.parse(JSON.stringify(value, (key, item) =>
  /password|token|authorization|passwordHash/i.test(key) ? '[REDACTED]' : item));
async function request(method, path, expected, body, token) {
  const start = performance.now();
  const response = await fetch(base + path, {
    method, headers: {'Content-Type':'application/json', ...(token ? {Authorization:'Bearer '+token} : {})},
    ...(body ? {body:JSON.stringify(body)} : {}), signal:AbortSignal.timeout(15000),
  });
  const raw = await response.text();
  let data; try {data=JSON.parse(raw);} catch {data=raw;}
  entries.push({method,path,expectedStatus:expected,status:response.status,elapsedMs:Math.round(performance.now()-start),
    ...(body ? {request:redact(body)} : {}), response:redact(data)});
  assert.equal(response.status, expected, method+' '+path);
  return data;
}
async function account(role) {
  const body={email:`release-${role.toLowerCase()}-${randomUUID()}@example.test`,password,role,firstName:'Evaluación',lastName:role};
  const user=await request('POST','/api/v1/users',201,body);
  const signed=await request('POST','/api/v1/tokens',200,{email:body.email,password});
  return {...user,token:signed.token};
}
try {
  await request('GET','/health',200);
  const spec=await request('GET','/v3/api-docs',200);
  assert.equal(spec.info.title,'Kinemo API');
  assert.deepEqual(spec.paths['/api/v1/tokens'].post.security,[]);
  assert.deepEqual(spec.paths['/health'].get.security,[]);
  // Keep only a useful excerpt of the public contract in the transcript.
  entries.at(-1).response={info:spec.info,servers:spec.servers,security:spec.security,
    securitySchemes:spec.components.securitySchemes,paths:Object.keys(spec.paths)};
  await request('GET','/api/v1/children',401);
  const family=await account('PARENT'), caregiver=await account('CAREGIVER'), professional=await account('PSYCHOLOGIST');
  const updated=await request('PUT','/api/v1/users/me',200,{firstName:'Evaluación actualizada',lastName:'Familia',phone:'999888777'},family.token);
  assert.equal(updated.firstName,'Evaluación actualizada');
  assert.equal((await request('GET','/api/v1/users/me',200,undefined,family.token)).phone,'999888777');
  await request('POST','/api/v1/users',409,{email:family.email,password,role:'PARENT',firstName:'Duplicado',lastName:'Prueba'});
  await request('POST','/api/v1/tokens',401,{email:family.email,password:'incorrecta-solo-prueba'});
  await request('GET','/api/v1/children/accessible',200,undefined,family.token);
  const child=await request('POST','/api/v1/children',201,{firstName:'Paciente',lastName:'Verificación HTTP',birthDate:'2018-04-14'},family.token);
  const root='/api/v1/children/'+child.id;
  await request('GET',root,403,undefined,caregiver.token);
  await request('GET','/api/v1/practical-guides?childId='+child.id,403,undefined,caregiver.token);
  const invitation=await request('POST',root+'/care-network/invitations',201,{email:caregiver.email,permissions:['canReadChildProfile']},family.token);
  await request('POST',root+'/care-network/invitations/'+invitation.invitations[0].id+'/accept',204,undefined,caregiver.token);
  await request('POST',root+'/professionals',204,{email:professional.email},family.token);
  const guides=await request('GET','/api/v1/practical-guides?childId='+child.id,200,undefined,caregiver.token);
  assert.ok(guides.length>=3);
  assert.equal((await request('GET','/api/v1/practical-guides?childId='+child.id+'&category=SEGUIMIENTO',200,undefined,caregiver.token)).length,1);
  assert.equal((await request('GET','/api/v1/practical-guides?childId='+child.id+'&term=no-match-'+randomUUID(),200,undefined,caregiver.token)).length,0);
  const guideline=await request('POST','/api/v1/clinical-guidelines',201,{childId:String(child.id),title:'Pauta de prueba del flujo',instructions:'Contenido ficticio para verificar borrador y publicación.'},professional.token);
  assert.equal(guideline.status,'DRAFT');
  assert.ok(!(await request('GET','/api/v1/clinical-guidelines?childId='+child.id,200,undefined,caregiver.token)).some(row=>row.id===guideline.id));
  await request('PATCH','/api/v1/clinical-guidelines/'+guideline.id+'/publish',200,undefined,professional.token);
  assert.ok((await request('GET','/api/v1/clinical-guidelines?childId='+child.id,200,undefined,caregiver.token)).some(row=>row.id===guideline.id));
  await request('GET','/api/v1/patients',200,undefined,professional.token);
  const routine=await request('POST','/api/v1/routines',201,{childId:String(child.id),title:'Rutina de verificación',scheduledDate:'2026-11-28',activities:[{title:'Preparar mochila',position:1,durationMinutes:10}]},family.token);
  const timer='/api/v1/routines/'+routine.id+'/activities/'+routine.activities[0].id+'/timer';
  assert.equal((await request('PUT',timer,200,{transitionMinutes:1,alertType:'SOFT_SOUND'},family.token)).activities[0].alertType,'SOFT_SOUND');
  await request('POST',timer+'/start',200,undefined,caregiver.token);
  await request('PATCH','/api/v1/routines/'+routine.id+'/activities/'+routine.activities[0].id+'/complete',200,undefined,caregiver.token);
  const receipt=await request('POST','/api/v1/crisis-alerts/simulated-bracelet-events',201,{childId:String(child.id)},caregiver.token);
  await request('POST','/api/v1/crisis-alerts',409,{childId:String(child.id),description:'No duplicar una alerta abierta'},caregiver.token);
  const alert='/api/v1/crisis-alerts/'+receipt.alert.id;
  await request('PATCH',alert+'/attend',200,undefined,caregiver.token);
  await request('PATCH',alert+'/close',200,undefined,caregiver.token);
  const episode=await request('POST',root+'/episodes',201,{alertId:receipt.alert.id,description:'Cambio de actividad',occurredAt:new Date(Date.now()-60000).toISOString(),crisisSeverity:'mild',durationMinutes:2,trigger:'Cambio de actividad',helped:'Espacio tranquilo'},caregiver.token);
  await request('POST',root+'/episodes/'+episode.id+'/comments',200,{text:'Seguimiento de prueba, sin datos reales.'},professional.token);
  await request('PUT',root+'/episodes/'+episode.id+'/review',200,undefined,professional.token);
  const reloaded=await request('GET',root+'/episodes',200,undefined,family.token);
  assert.ok(reloaded.find(item=>item.id===episode.id)?.reviewedAt);
  assert.equal((await request('GET',root+'/episodes?type=crisis&severity=mild&reviewed=true',200,undefined,professional.token)).length,1);
  assert.equal((await request('GET',root+'/episodes?type=observation',200,undefined,family.token)).length,0);
  await request('GET',root+'/episodes?from=2026-12-01T00:00:00Z&to=2026-01-01T00:00:00Z',400,undefined,family.token);
  await request('GET',root+'/episodes/export',403,undefined,family.token);
  const pdf=await fetch(base+root+'/episodes/export?type=crisis&reviewed=true',{headers:{Authorization:'Bearer '+professional.token}});
  assert.equal(pdf.status,200);assert.ok(pdf.headers.get('content-type').includes('application/pdf'));
  const pdfBytes=Buffer.from(await pdf.arrayBuffer());assert.equal(pdfBytes.subarray(0,5).toString(),'%PDF-');
  await mkdir('target',{recursive:true});await writeFile('target/history-example.pdf',pdfBytes);
  entries.push({method:'GET',path:root+'/episodes/export?type=crisis&reviewed=true',expectedStatus:200,status:pdf.status,response:{contentType:'application/pdf',bytes:pdfBytes.length}});
  const evidencePath=root+'/episodes/'+episode.id+'/evidence';
  const form=new FormData();form.append('file',new Blob([Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aH7cAAAAASUVORK5CYII=','base64')],{type:'image/png'}),'test.png');
  const upload=await fetch(base+evidencePath,{method:'POST',headers:{Authorization:'Bearer '+caregiver.token},body:form});
  assert.equal(upload.status,201);const image=await upload.json();
  entries.push({method:'POST',path:evidencePath,expectedStatus:201,status:upload.status,response:image});
  assert.equal((await request('GET',evidencePath,200,undefined,professional.token)).length,1);
  const privateImage=await fetch(base+evidencePath+'/'+image.id+'/file',{headers:{Authorization:'Bearer '+professional.token}});
  assert.equal(privateImage.status,200);assert.equal(privateImage.headers.get('content-type'),'image/png');
  entries.push({method:'GET',path:evidencePath+'/'+image.id+'/file',expectedStatus:200,status:200,response:{contentType:'image/png',bytes:(await privateImage.arrayBuffer()).byteLength}});
  await request('DELETE',evidencePath+'/'+image.id,403,undefined,professional.token);
  await request('DELETE',evidencePath+'/'+image.id,204,undefined,family.token);
  await request('GET',evidencePath+'/'+image.id+'/file',404,undefined,family.token);
  await writeFile('target/local-browser-accounts.json',JSON.stringify({base,password,family,professional,child,episode}));
  await request('DELETE',root+'/professionals/'+professional.id,204,undefined,family.token);
  await request('GET',root+'/episodes',403,undefined,professional.token);
  await request('GET','/api/v1/practical-guides?childId='+child.id,403,undefined,professional.token);
  await request('POST','/api/v1/users',400,{email:'invalid',password:'short',role:'ADMIN'},undefined);
  await request('DELETE','/api/v1/tokens/current',204,undefined,caregiver.token);
  await request('GET','/api/v1/users/me',401,undefined,caregiver.token);
  await mkdir('target',{recursive:true});
  await writeFile(output,JSON.stringify({verifiedAt:new Date().toISOString(),environment:'local H2 isolated in memory; not Render PostgreSQL',base,passed:true,requests:entries},null,2)+'\n');
  console.log(`PASS: ${entries.length} HTTP requests; sanitized transcript: ${output}`);
} catch(error) { console.error('HTTP verification failed:',error.message); process.exitCode=1; }
