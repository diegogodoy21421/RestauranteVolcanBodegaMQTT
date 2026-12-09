// Validates the OPTIONAL secure rule proposal against demo-volcan only; never deploys it.
const {test,before,after,beforeEach}=require('node:test');
const fs=require('node:fs');const path=require('node:path');
const {initializeTestEnvironment,assertSucceeds,assertFails}=require('@firebase/rules-unit-testing');
const {ref,set,get,query,limitToLast,orderByKey,push,serverTimestamp,remove}=require('firebase/database');
let env;
const record=(id)=>({id,nombre:'Producto de prueba',cantidad:3,timestamp:serverTimestamp()});
const url='https://demo-volcan-default-rtdb.firebaseio.com';
const db=(uid)=>uid?env.authenticatedContext(uid).database(url):env.unauthenticatedContext().database(url);
before(async()=>{env=await initializeTestEnvironment({projectId:'demo-volcan',database:{host:'127.0.0.1',port:9000,rules:fs.readFileSync(path.join(__dirname,'../../firebase/database.rules.json'),'utf8')}});},{timeout:20000});
after(async()=>{if(env)await env.cleanup();});
beforeEach(async()=>{await env.clearDatabase();await env.withSecurityRulesDisabled(async c=>set(ref(c.database(url),'volcan/members'),{diego:true,sergio:true}));});
test('authorized student writes and a second member reads the same inventory record',async()=>{
 const r=push(ref(db('diego'),'inventario_unidad3'));await assertSucceeds(set(r,record(r.key)));
 const s=await assertSucceeds(get(query(ref(db('sergio'),'inventario_unidad3'),orderByKey(),limitToLast(50))));
 if(!s.child(r.key).exists()||s.child(r.key+'/cantidad').val()!==3)throw Error('Shared record missing');
});
test('secure proposal rejects unauthenticated clients',async()=>{
 await assertFails(set(ref(db(),'inventario_unidad3/a'),record('a')));
 await assertFails(get(query(ref(db(),'inventario_unidad3'),limitToLast(50))));
});
test('authenticated nonmember cannot read, write, or grant membership',async()=>{
 const d=db('stranger');await assertFails(set(ref(d,'inventario_unidad3/a'),record('a')));
 await assertFails(get(query(ref(d,'inventario_unidad3'),limitToLast(50))));await assertFails(set(ref(d,'volcan/members/stranger'),true));
});
test('record ID must match the generated child key',async()=>{
 await assertFails(set(ref(db('diego'),'inventario_unidad3/a'),record('different-id')));
});
test('database rejects zero, negative, fractional and oversized quantities',async()=>{
 for(const cantidad of [0,-1,1.5,1000000])await assertFails(set(ref(db('diego'),'inventario_unidad3/a'),{...record('a'),cantidad}));
});
test('required fields, limits and unexpected fields are checked',async()=>{
 const d=db('diego');const incomplete=record('a');delete incomplete.nombre;
 for(const value of [incomplete,{...record('a'),nombre:''},{...record('a'),nombre:'x'.repeat(101)},{...record('a'),admin:true}])await assertFails(set(ref(d,'inventario_unidad3/a'),value));
});
test('records cannot be overwritten or deleted by app clients under secure proposal',async()=>{
 const r=ref(db('diego'),'inventario_unidad3/a');await assertSucceeds(set(r,record('a')));await assertFails(set(r,{...record('a'),cantidad:9}));await assertFails(remove(r));
});
test('list reads require at most 50 records and unrelated paths are denied',async()=>{
 const d=db('diego');await assertFails(get(ref(d,'inventario_unidad3')));await assertFails(get(query(ref(d,'inventario_unidad3'),limitToLast(51))));await assertFails(set(ref(d,'productos/a'),{stock:999}));
});
