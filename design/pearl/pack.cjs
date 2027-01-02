// Run from repo root. See README.md for the source grid and anchor convention.
const sharp = require('../../build/pearl-tools/node_modules/sharp')
const fs = require('node:fs')
const folder = 'app/src/main/res'
const out = folder + '/drawable-nodpi/'
const src = name => sharp(__dirname + '/sources/' + name + '.png')
const moods = ['wave','dance','listen','cheer','sleep','think','guide']
const gear = ['hat_straw','hat_bow','hat_bunny','hat_crown',
    'charm_sunflower','charm_book','charm_bell','charm_star']
const scenes = ['workshop','meadow','barn','starry']
// Each row records the crown/hat contact (x,y,angle), ribbon contact (x,y)
// and pin centre (x,y,angle), in the 448 px registered square for this gesture.
// Pin contacts sit on the ear, shoulder or hip, away from the eyes and pearl.
const layout = {
 rabbit:[
 [205,180,-19,169,180, 315,308,16],
 [292,145,-14,257,146, 146,197,-15],
 [222,161,-4,165,170, 320,151,14],
 [210,163,-7,165,152, 297,116,13],
 [147,173,-24,113,177, 302,252,14],
 [198,152,-22,245,127, 107,240,-18],
 [164,130,-8,113,142, 87,253,-22]],
 joey:[
 [211,139,-6,233,127, 126,143,-14],
 [209,124,-16,221,111, 125,140,-23],
 [194,145,-19,202,124, 109,170,-15],
 [207,126,-7,222,111, 118,132,-18],
 [135,192,-21,164,181, 69,141,-15],
 [198,124,-14,217,105, 110,145,-16],
 [211,128,-12,220,114, 126,137,-15]],
 otter:[
 [132,114,-26,181,107, 83,182,-14],
 [133,106,-26,174,96, 76,174,-25],
 [123,111,-27,168,103, 67,189,-18],
 [146,99,-26,196,96, 88,164,-17],
 [107,148,-28,167,141, 75,226,-18],
 [130,108,-25,175,103, 71,179,-19],
 [139,106,-29,185,99, 81,177,-15]]
}
const looks=['none','overalls','scarf','apron','cape']
// Pearl centres for the rabbit's ivory chest. The collar/bib changes its
// location, and colour alone cannot separate this pearl from the pale fleece.
const rabbitPearls={
    none:[[244,313],[326,276],[242,306],[248,293],[205,326],[242,293],[226,269]],
    overalls:[[238,333],[325,293],[251,321],[245,307],[209,324],[261,309],[226,287]],
    scarf:[[243,326],[328,286],[244,312],[248,307],[211,333],[248,305],[228,280]],
    apron:[[244,315],[327,276],[244,306],[248,293],[205,327],[244,294],[226,270]],
    cape:[[244,314],[327,277],[244,306],[248,293],[209,326],[244,294],[227,270]]
}
// Heel to toe endpoints. Preserve the light felt on the soles even in shadow.
const joeyFeet=[
    [[115,343,156,390,39],[202,407,236,405,23]],
    [[108,289,146,332,38],[201,402,236,406,23]],
    [[117,349,154,394,39],[198,409,227,408,22]],
    [[122,327,163,383,41],[276,338,244,389,41]],
    [[180,338,235,352,33]],
    [[115,337,159,384,39],[200,399,231,399,24]],
    [[124,338,166,388,41],[226,404,253,404,23]]
]
function soleCoverage(x,y,feet){
    let coverage=0
    for(const [x1,y1,x2,y2,r] of feet){
        const dx=x2-x1,dy=y2-y1
        const k=clamp(((x-x1)*dx+(y-y1)*dy)/(dx*dx+dy*dy))
        coverage=Math.max(coverage,clamp((r+4-Math.hypot(x-x1-k*dx,y-y1-k*dy))/10))
    }
    return coverage
}
const crops={
 rabbit:[[31,0,381,406],[381,0,805,406],[809,0,1254,408],
     [3,406,398,807],[402,436,821,817],[826,411,1240,795],[0,837,442,1247]]
}
const clamp = x => Math.max(0, Math.min(x, 1))
const side = 448
const raw = {width:side,height:side,channels:4}
const webp = (s,name) => s.webp({quality:94,alphaQuality:100}).toFile(out+'pearl_'+name+'.webp')
function clean(data) {
    // Remove the almost invisible alpha haze between exported sprites.
    for(let i=3;i<data.length;i+=4) data[i] = Math.round(255*clamp((data[i]-25)/220))
    return data
}
// Use the main connected silhouette in each cell, so an ear or cape can cross
// the regular grid without leaking into its neighbour. Preserve edge antialiasing.
async function readSheet(key) {
    const {data,info} = await src(key).raw().toBuffer({resolveWithObject:true})
    const n=1254
    if (info.width!==n || info.height!==n || info.channels!==4) throw Error('Unexpected format '+key)
    clean(data)
    const ids = new Int32Array(n*n), queue = new Int32Array(n*n)
    const sprites = Array(9)
    let id=0
    for(let p=0;p<ids.length;p++){
        if(ids[p] || data[4*p+3]<85) continue
        let head=0, length=1, left=n,top=n,right=0,bottom=0
        ids[p]=++id
        queue[0]=p
        while(head<length){
            const q=queue[head++], x=q%n, y=Math.floor(q/n)
            left=Math.min(left,x); right=Math.max(right,x)
            top=Math.min(top,y); bottom=Math.max(bottom,y)
            for(const z of [q+1,q-1,q+n,q-n]){
                if (ids[z]===0 && data[4*z+3]>=85 && Math.abs(z%n-x)<=1){
                    ids[z]=id
                    queue[length++]=z
                }
            }
        }
        if(length<12000) continue
        const cell = Math.floor((top+bottom)/836)*3 + Math.floor((left+right)/836)
        if(sprites[cell]) throw Error(key+' has two subjects at '+cell)
        sprites[cell]={id,left,top,right,bottom}
    }
    return (index,species)=>{
        const box=sprites[index]
        if (!box) throw Error(key+' missing sprite '+index)
        const [l,t,r,b] = crops[species]?.[index] ??
            [index%3*418, Math.floor(index/3)*418, (index%3+1)*418, (Math.floor(index/3)+1)*418]
        const x=Math.floor((l+r-side)/2),y=Math.floor((t+b-side)/2)
        const result=Buffer.alloc(side*side*4)
        for(let v=Math.max(y,0);v<Math.min(y+side,n);v++){
            for(let u=Math.max(x,0);u<Math.min(x+side,n);u++){
                const i=v*n+u
                if(ids[i]!==box.id && (ids[i] || !data[4*i+3] ||
                    ![i+1,i-1,i+n,i-n].some(j=>ids[j]===box.id))) continue
                result.writeUInt32LE(data.readUInt32LE(i*4), ((v-y)*side+u-x)*4)
            }
        }
        if(box.left<x+4||box.right>=x+side-4||box.top<y+4||box.bottom>=y+side-4)
            console.warn('Check margin',key,index,box.left-x,box.top-y,x+side-box.right,y+side-box.bottom)
        return result
    }
}

// The mask retains the original contrast instead of replacing fur by an opaque
// flat colour. Keep warm ivory highlights, cheeks, eyes and the focal accents.
async function dye(data,species,hat,outfit,index){
    const [px,py]=rabbitPearls[outfit][index]
    const tailStart=[303,288,289,300,320,292,310][index]
    const pawEnd=[306,325,298,328,320,294,351][index]
    const [hx,hy,angle]=hat
    const rad=angle*Math.PI/180
    const tint=Buffer.alloc(data.length)
    for(let i=0;i<data.length;i+=4){
        const a=data[i+3]
        if(!a) continue
        const red=data[i],g=data[i+1],b=data[i+2]
        const light=red*0.3+g*0.59+b*0.11
        const x=i/4%side,y=Math.floor(i/4/side)
        const dx=x-hx,dy=y-hy
        const s=dx*Math.cos(rad)+dy*Math.sin(rad)
        const t=dy*Math.cos(rad)-dx*Math.sin(rad)
        let mask, value
        if(species==='rabbit'){
            // Leave a soft cream muzzle. Color the crown, back, paws and outer ear.
            const face=Math.hypot(s/87,(t-88)/61)
            mask=clamp((red-b-1)/16)*clamp((61-red+g)/30)*clamp((light-108)/59)
            mask*=0.16+0.84*clamp((face-0.66)*2.5)
            mask*=clamp((Math.hypot(x-px,y-py)-13)/3)
            if(outfit==='apron' && t>115) mask*=clamp((40-red+g)/22)
            value=light*1.05
        }else if(species==='joey'){
            // Warm orange pile has high green-blue separation. Keep coral,
            // cream muzzle and tips as photographed.
            mask=clamp((red-g-0.22*red+4)/18)*clamp((g-b-14)/15)*clamp((g-25)/33)
            mask*=clamp((g-0.23*red+4)/22)
            // Preserve peach branch tips and dots on the coral tail.
            if (y>110) {
                const limit=pawEnd+(tailStart-pawEnd)*clamp((y-228)/46)
                mask*=clamp((limit+4-x)/9)
            }
            if(y>240) mask*=1-soleCoverage(x,y,joeyFeet[index])
            if(t>50 && t<125 && Math.abs(s)<69) mask*=clamp((red-g-0.32*red+9)/14)*clamp((g-b-21)/11)
            if(outfit==='apron' && t>115) mask*=clamp((g-b-18)/12)
            value=light*1.2
        }else{
            // Select only the deep blue-green pile. Lighter mint feet, crest,
            // and the contrasting blue knitted scarf keep their original color.
            mask=clamp((g-red-19)/30)*clamp((b-g+16)/11)*clamp((108-red)/49)
            if(outfit==='scarf') mask*=clamp((35-b+g)/20)
            value=light*1.6+45
        }
        tint[i]=tint[i+1]=tint[i+2]=Math.min(255,Math.round(value))
        tint[i+3]=Math.round(a*mask)
    }
    if(species==='joey') {
        // Average only coverage, retaining high-frequency texture in luminance.
        const smooth=await sharp(tint,{raw}).extractChannel('alpha').blur(1.8).raw().toBuffer()
        for(let i=0;i<smooth.length;i++){
            tint[4*i+3]=Math.round(data[4*i+3]*clamp((smooth[i]-82)/78))
        }
    }
    return tint
}

// The overalls sheet has a second bright stud at the neckline. Set a single
// shell fastening over both highlights so the signature stays legible at 64dp.
async function fastenBib(data,index,clasp) {
    if(index===4) return data // one exposed pearl at the folded sleeping collar
    const [x,y]=rabbitPearls.overalls[index]
    const {data:input,info}=await sharp(clasp).rotate(layout.rabbit[index][2],
        {background:'#00000000'}).png().toBuffer({resolveWithObject:true})
    return sharp(data,{raw}).composite([{input,left:x-Math.round(info.width/2),
        top:y-12-Math.round(info.height/2)}]).raw().toBuffer()
}

async function packPose(species,index,anchor,outfit,data,clasp) {
    if(species==='rabbit' && outfit==='overalls') data=await fastenBib(data,index,clasp)
    const name=species+'_'+moods[index]+(outfit==='none'?'':'_'+outfit)
    const silhouette=Buffer.alloc(side*side)
    for (let i=0;i<silhouette.length;i++) silhouette[i]=data[i*4+3]>100?255:0
    await webp(sharp(data,{raw}),name)
    await webp(sharp(await dye(data,species,anchor,outfit,index),{raw}),name+'_fleece')
    // libvips' erode expands the white foreground of an alpha mask.
    const alpha=await sharp(silhouette,{raw:{...raw,channels:1}}).greyscale().erode(5).blur(1.1).raw().toBuffer()
    if (alpha.reduce((sum,a)=>sum+a,0) <= silhouette.reduce((sum,a)=>sum+a,0)) throw Error(name+' lost its outline')
    await webp(sharp({create:{...raw,channels:3,background:'#fffdf7'}}).joinChannel(alpha,{raw:{...raw,channels:1}}),name+'_edge')
    const id='R.drawable.pearl_'+name
    return 'PearlArt('+id+', '+id+'_fleece, '+id+'_edge)'
}

async function build(){
    const shell = clean(await src('shell').raw().toBuffer())
    const emblem = sharp(shell,{raw:{width:1254,height:1254,channels:4}}).trim({threshold:30})
    const clasp = await emblem.clone().resize(67).png().toBuffer()
    const branches=[]
    for (const [key,rows] of Object.entries(layout)){
        const sheets={}
        for(const outfit of looks) sheets[outfit]=await readSheet(key+(outfit==='none'?'':'_'+outfit))
        const entries=[]
        for(const [index,coords] of rows.entries()){
            const art = []
            for (const outfit of looks) {
                const image=await packPose(key,index,coords,outfit,sheets[outfit](index,key),clasp)
                art.push('                '+outfit+' = '+image)
            }
            entries.push('            PearlMood.'+moods[index].toUpperCase()+' -> PearlPose(\n'+
                '                HatSeat('+coords.slice(0,5).join(', ')+'), PinSeat('+coords.slice(5).join(', ')+'),\n'+
                art.join(',\n')+'\n            )')
        }
        branches.push('        PearlFriend.'+key.toUpperCase()+' -> when (mood) {\n'+entries.join('\n')+'\n        }')
    }
    fs.writeFileSync('app/src/main/java/com/example/myapp/pearl/PearlPoses.kt',
        '// Generated by design/pearl/pack.cjs from the calibrated artwork.\npackage com.example.myapp.pearl\n\n'+
        'import com.example.myapp.R\nimport com.example.myapp.ui.components.PearlMood\n\n'+
        'internal fun pearlPose(friend: PearlFriend, mood: PearlMood): PearlPose =\n    when (friend) {\n'+branches.join('\n')+'\n    }\n')
    for(const [i,id] of gear.entries()){
        const col=i%4
        const cuts = [0,377,730,1070,1448]
        const pin=i>=4
        const left=pin ? (i%2===0 ? 0 : i===5?627:588) : cuts[col]
        const top=pin ? i<6?0:614 : 0
        const width=pin ? (i%2 ? 1254-left : i===4?627:588) : cuts[col+1]-left
        const height=pin ? (i<6?614:640) : 354
        const data=clean(await src(pin?'pins':'gear').extract({left,top,width,height}).raw().toBuffer())
        // Pre-bake soft contact shading using the actual item silhouette.
        const item=await sharp(data,{raw:{width,height,channels:4}}).trim({threshold:40})
            .resize(192,192,{fit:'inside'}).png().toBuffer()
        const {width:w,height:h}=await sharp(item).metadata()
        const shadow=await sharp(item).extend({top:14,left:12,bottom:10,right:12,background:'#00000000'})
            .linear([0,0,0,0.48],[77,38,15,0]).blur(5).png().toBuffer()
        await webp(sharp({create:{width:w+24,height:h+24,channels:4,background:'#00000000'}})
            .composite([{input:shadow},{input:item,left:12,top:8}]),id)
    }
    for(const [i,id] of scenes.entries()){
        await webp(src('scenes').extract({left:i%2*887+3,top:Math.floor(i/2)*444+3,width:881,height:437}),'bg_'+id)
    }
    const foreground = await emblem.clone().resize(247).png().toBuffer()
    await sharp({create:{width:432,height:432,channels:4,background:'#00000000'}})
        .composite([{input:foreground}]).png().toFile(out+'ic_launcher_pearl_foreground.png')
    for(const [density,width] of Object.entries({mdpi:48,hdpi:72,xhdpi:96,xxhdpi:144,xxxhdpi:192})){
        const input=await emblem.clone().resize(Math.round(width*0.75)).png().toBuffer()
        const tile=await sharp({create:{width,height:width,channels:4,background:'#ffe6ce'}})
            .composite([{input}]).png().toBuffer()
        const prefix=folder+'/mipmap-'+density+'/ic_launcher'
        fs.writeFileSync(prefix+'.png',tile)
        const mask=Buffer.from('<svg width="'+width+'" height="'+width+'"><circle cx="50%" cy="50%" r="50%"/></svg>')
        await sharp(tile).composite([{input:mask,blend:'dest-in'}]).png().toFile(prefix+'_round.png')
    }
}
build().catch(e=>{ console.error(e);process.exitCode=1 })
