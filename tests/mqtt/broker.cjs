// Local fixture only. Usage: node broker.cjs /path/to/cert.pem /path/to/key.pem
const fs=require('node:fs');const tls=require('node:tls');const aedes=require('aedes')();
const [cert,key]=process.argv.slice(2);
if(!cert||!key){console.error('Pass a test certificate and key; see README.md.');process.exit(1);}
const server=tls.createServer({cert:fs.readFileSync(cert),key:fs.readFileSync(key)},aedes.handle);
server.listen(8888,'127.0.0.1',()=>console.log('Local TLS MQTT fixture ready at localhost:8888'));
process.on('SIGINT',()=>{server.close();aedes.close(()=>process.exit(0));});
process.on('SIGTERM',()=>{server.close();aedes.close(()=>process.exit(0));});
