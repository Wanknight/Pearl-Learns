// Produce proofs from the same WebPs used on Android.
const sharp = require('../../build/pearl-tools/node_modules/sharp')
const p = 'app/src/main/res/drawable-nodpi/pearl_'
const moods = ['wave','dance','listen','cheer','sleep','think','guide']
const actors = ['rabbit','joey','otter']

async function proof(outfits, size, file) {
  const layers = []
  for (const [i,actor] of actors.entries()) {
    for (const [k,outfit] of outfits.entries()) {
      for (const [j,mood] of moods.entries()) {
        const name=p+actor+'_'+mood+outfit
        for (const suffix of ['_edge','']) {
          const input=await sharp(name+suffix+'.webp').resize(size).png().toBuffer()
          layers.push({input, left:j*size, top:(i*outfits.length+k)*size})
        }
      }
    }
  }
  const width=moods.length*size, height=actors.length*outfits.length*size
  await sharp({create:{width,height,channels:3,background:'#d7e6df'}})
    .composite(layers).webp({quality:93}).toFile(__dirname+'/'+file)
}
Promise.all([
  proof([''],196,'poses.webp'),
  proof(['_overalls','_scarf','_apron','_cape'],160,'outfits.webp')
]).catch(e=>{ console.error(e); process.exitCode=1 })
