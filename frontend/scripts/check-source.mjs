import { readdirSync } from 'node:fs';
import { join } from 'node:path';
import { spawnSync } from 'node:child_process';
const walk = dir => readdirSync(dir,{withFileTypes:true}).flatMap(e=>e.isDirectory()?walk(join(dir,e.name)):[join(dir,e.name)]);
const scripts=walk('src').filter(p=>p.endsWith('.js')).concat(walk('tests').filter(p=>p.endsWith('.js')));
for(const file of scripts){const result=spawnSync(process.execPath,['--check',file],{stdio:'inherit'});if(result.status!==0)process.exit(result.status||1);}
console.log('Checked',scripts.length,'JavaScript files');
