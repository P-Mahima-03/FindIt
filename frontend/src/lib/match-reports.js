const eligible=new Set(['OPEN','VERIFIED','CLAIM_PENDING']);
const words=value=>new Set(String(value??'').toLowerCase().split(/[^\p{L}\p{N}]+/u).filter(w=>w.length>2));
const overlap=(a,b)=>[...a].filter(w=>b.has(w)).length;
export function scoreMatch(source,candidate){
 if(!source||!candidate||String(source.id)===String(candidate.id)||!['LOST','FOUND'].includes(source.type)||!['LOST','FOUND'].includes(candidate.type)||source.type===candidate.type||!eligible.has(candidate.status))return null;
 let score=0;const reasons=[];
 if(source.category&&source.category===candidate.category){score+=3;reasons.push('Same category');}
 const title=overlap(words(source.title),words(candidate.title));
 if(title){score+=Math.min(4,title*2);reasons.push('Similar item title');}
 if(overlap(words(source.location),words(candidate.location))){score+=2;reasons.push('Related location');}
 const days=(Date.parse(candidate.eventDate)-Date.parse(source.eventDate))/86400000;
 if(Number.isFinite(days)&&Math.abs(days)<=7){score+=2;reasons.push('Dates within a week');}
 return score>=4?{item:candidate,score,reasons}:null;
}
export function rankMatches(source,candidates,limit=10){
 return candidates.map(c=>scoreMatch(source,c)).filter(Boolean).sort((a,b)=>b.score-a.score||Number(a.item.id)-Number(b.item.id)).slice(0,limit);
}
