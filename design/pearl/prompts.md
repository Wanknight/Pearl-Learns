# 珍珠岛美术制作提示词

本批使用内置 imagegen。下列提示词保留实际生成参数中的英文描述。原图在 [sources](sources/) 中，重新生成时要重新检查坐标与动作，不能假定结果逐像素一致。

## 贝音兔

参考 [定稿左侧](sources/rabbit-otter-final.png) 和 [现行耳姿稿](sources/rabbit.png)。下面是耳姿修订指令。输出透明背景，前三行按顺序读取前七格。

A new character ANIMATION key pose sheet in a precise 3 by 3 grid, square transparent background. Use the provided original character sheet as the source for the SAME single little white wool bunny. REPOSE BOTH EARS completely differently in EVERY pose. The whole point of this revision is to animate the ears. Start fresh compositions from these instructions; do NOT reuse the original silhouette. Imagine its ears are soft hinged limbs, articulating from the two roots on top of the head. Please respect this choreography, with the ears in dramatically different positions for each of the nine. Every bunny has exactly TWO long continuous cream ears ending in the recognizable flared five-lobed mint scallop edge and pink fluted interior radiating from the ear root. Each rabbit has a tender cream face, short plump body, dark plum expressive eyes, two mint stripes on rump, tiny fluffy tail and exactly one pearl in chest fur. Same beautifully needle felted tangible toy, subtle wool surface under soft warm studio light, no outline. Small paw gestures. Leave bare space over forehead for a future headpiece.
ROW ONE:
1 Hello: waving at us, one ear tipped up diagonally and one lowered beside cheek, smiling.
2 DANCE: prancing toward the right with eyes shut in laughter. BOTH ears whipping BACKWARD to viewer LEFT in two graceful parallel arcs trailing behind like streamers, two shell tips fluttering at different heights.
3 LISTEN: facing forward wide open eyes, tiny O mouth. BOTH EARS LIFTED and symmetrically stretched very wide apart to LEFT and RIGHT like satellite dishes or wings, both fan-shaped pink shell interiors cupped facing us. NO EAR DROOPS.
ROW TWO:
4 CHEER: both front paws UP, joyfully laughing with eyes squeezed shut, BOTH ears straight UP in an excited tall V like an alert rabbit, entirely showing both pink shell interiors.
5 SLEEP: tucked on its side, closed eyes, NO ears up. Both long ears folded down across the sleeping body like a blanket, mint ends curled around paws.
6 THINK: paw on cheek and looks up to left. One ear droops on viewer LEFT and the other ear is bent into a curly questioning hook high on viewer RIGHT.
ROW THREE:
7 GUIDE: pointing to viewer RIGHT and looking right. One ear extends horizontally towards viewer RIGHT following the pointing paw, other ear hanging down on left side of face.
8 shy with BOTH ears down around cheeks and smiling.
9 excited both ears upright touching tips.
The whole image has THREE equal rows and THREE equal columns. Nine clearly separated whole-body bunnies. Each fits fully within ITS OWN square cell with transparent empty space in between. Keep all ears and feet entirely visible, NO clipping, no overlaps, no extra parts, no props, no symbols, no ground no shadows, NO text. Prioritize distinct ear movements as specified.

## 珊跳跳和浪卷卷

分别传入 [珊跳跳第三版](sources/joey-final.png) 和 [合影右侧的浪卷卷](sources/rabbit-otter-final.png)。将通用段与对应角色段合并，分别出透明底原画。

An Android game art asset sprite sheet. Precise equal 3 by 3 grid on TRANSPARENT square canvas. Nine separate miniature wool felt toys in nine invisible square cells, each complete character centered in its own cell, 10% transparent gutter on each side of each, equally sized, NEVER touch or clip. Absolutely no labels, no text, no separators, no ground, no shadows, NO props or effects, no costume. Each sprite is a different action of exactly the SAME ONE baby creature described below. Preserve character design, colors, proportions, pearl, warm soft wool texture, needle-felted densely matted fiber, exquisite macro product photography, soft light upper left. Full body. Keep poses expressive but retain the same head size, eyes, anatomy, ear and tail silhouette and pearl location across all.
Row 1: 1 friendly greeting WAVING one paw, smiling at us. 2 dancing, one foot kicked up, laughing, swaying. 3 listening intently with tilted head and large open eyes.
Row 2: 4 cheering, both paws up, eyes squeezed shut in joy, big open laugh. 5 sleeping, both eyes closed, curled up. 6 thinking with one paw touching its cheek, looking up curiously.
Row 3: 7 guiding with paw pointing to viewer right and looking right. 8 calm happy portrait full body similar pose to original. 9 winking happily.

### 珊跳跳

Use only this apricot orange baby kangaroo character. Each has long upright dark red tipped ears, amber eyes, sweet ivory muzzle, cream tummy pouch with a SINGLE pearl, big long feet and the unique compact thick CORAL TAIL swooping low then diagonally UP to the right with two staggered Y forks of plump pink-red branching coral with rounded pale tips like the reference. Keep the whole tail clearly visible for each of the nine poses.

### 浪卷卷

Use only the teal baby OTTER on the RIGHT of reference, exclude kangaroo and rabbit. Each has the iconic dense dark teal fur, cream cheek mask, ivory swirl forehead marking, black button nose, dot whiskers, cream tummy cradling ONE pearl, little webbed feet and enormous swooping dark teal wave-shaped tail wrapping around right side and ending in curled ivory foam crest. Full C shaped silhouette even when leaning or sitting. Keep the wave tail fully visible on all 9 otters.

## 穿衣原画

每次只传入一张无衣物的透明九宫格，保留动作顺序。文件以伙伴和衣服 ID 命名，如 [otter_scarf.png](sources/otter_scarf.png)。贝音兔背带裤单独使用以下提示。

Edit the attached TRANSPARENT bunny sprite sheet. Strictly preserve its EXACT 3x3 square sprite layout, spacing, position in each cell, and original character, faces, poses, ears including all different expressive ear positions, paws, feet, eyes, and colors. Every sprite fully separated with padding. Add beautifully fitting clothing to every single bunny, all nine of them: Have each one actually WEAR a bespoke miniature ocean-gardener's pair of soft deep sea green / jade teal short dungarees made of textured wool flannel with broad shoulder straps and small warm honey wood buttons, ochre seams and tiny white daisy embroidery on side. Let the garment WRAP all the way around the belly, waist, back AND both hips with rolled cuffs around the top of each little hind leg. Drape and tailor each to the pose. All front paws IN FRONT of the garment with convincing soft contact occlusion. Keep the fluffy pom pom tail outside. Preserve the ONE glowing ivory pearl on center upper chest at the bib top as a signature fastening. Keep face completely free, no hats no other accessories. Same animal, same chubby shape, same exact material, posed identically. Soft delicious Japanese hand felted studio miniatures. No text, ground or frame. Fully TRANSPARENT clean background. DO NOT change the pose order or redraw the composition.

### 其余 11 组

将 `{animal}` 和 `{garment}` 分别替换为下文的一段。参考文件按伙伴选择 [rabbit.png](sources/rabbit.png)、[joey.png](sources/joey.png) 或 [otter.png](sources/otter.png)。

Edit the attached transparent square 3 by 3 sprite sheet, retaining the EXACT original layout, same precise positions, same proportions, same colors and perspective, same facial expressions, paws and distinctive silhouettes. All nine are the same {animal} Make a very precise wardrobe edit only. Dress all nine little creatures individually in {garment} Each is actually wearing it! Realistic soft contact shadows and exquisite stitching. Paws and feet rest naturally on top of the fabric. Keep the glossy pearl. No headwear, other props, or effects. Identical Japanese handcrafted felt miniature photography in soft light. Square TRANSPARENT background, no floor, no shadows on ground, separate all nine figures leaving clear gaps of empty transparent space all around, no cropping, no overlap. Absolutely no words, labels or frames. All nine must stay in exactly the original order. Preserve the position and angle of every head and its eyes precisely.

**rabbit**

cream white rabbit. Keep EXACTLY the expressive shell ears of each pose, pink pleats, 5 mint scallops. A single ivory pearl nestled at center of its CHEST as a signature fastening.

**joey**

apricot orange kangaroo. Preserve its two long ears, large feet, coral angled branching tail with peach round tips on its right. Keep the CREAM KANGAROO POUCH and ONE white pearl peeking out clearly visible through a tailored opening in the fabric, except hidden in the sleeping pose.

**otter**

dark teal sea otter. Absolutely keep the huge distinctive thick C curl wave tail on the right with its creamy white foaming tip clearly visible. Maintain the swirl marking on the forehead, dark turquoise fur, white cheeks, tiny mint webbed feet and one pearl on the tummy, nestled by the paws, OVER the fabric.

**overalls**

a bespoke miniature ocean-gardener's pair of soft jade green short dungarees of textured wool flannel, broad shoulder straps and tiny warm wooden buttons, ochre seams and tiny white daisy embroidered at one side. Tailor the garment all around the belly, waist, back AND both hips, with rolled cuffs around the upper hind legs.

**scarf**

a beautifully draped, sky blue and ocean blue rib-knit wool sailor scarf, softly snug all the way around the neck just below the chin, framing the lower face, with one end gracefully swept out to the side, with an ivory single embroidered wave stripe and subtle short fringe on that end. Body bare. NEVER cover the face.

**apron**

a charming tiny buttery strawberry pink gingham pinafore apron with a heart-shaped embroidered front pocket, two straps around shoulders, creamy scalloped trimmed hem, flared pleated skirt around sides of the waist and a small bow tied behind its back. Soft folds physically follow the bending body. Bare legs.

**cape**

a heroic rich red felt cape with golden stitched trim billowing gently out behind the character, sweeping back on one side and wrapping just around its shoulders, a little gold star clasp off to the side, no hood. Bare chest and tummy. All tails and ears must be in front of the cape.

## 别针

独立透明四格，见 [pins.png](sources/pins.png)。

A square 2 by 2 asset sheet: four charming little felt and embroidery L A P E L  P I N S. TRANSPARENT background. Four objects the same scale, each occupying three-quarters of its own square quadrant, identical frontal view with air all around. No animal, no letters, no frames, no flat backplates. The accessories for a Japanese miniature wool plush animal collection. Punchy high contrast simplified designs designed to be legible at a tiny scale. Chunky plump matte needle felt and just a few handmade blanket stitches, warm diffused lighting top left, realistic dimensional wool fibers, warm shadowing within. All have a thin cream felt backing following the outline of the object like a carefully hand-cut applique. No dangling strings. NO pearls. Top left one adorable sunny yellow eight petal sunflower brooch, chocolate brown center and two mint green leaves peeking to the side. Top right a single tiny turquoise blue open storybook pin with a bold warm cream scallop seashell motif on the cover and a coral red bookmark. Bottom left golden jingle bell with one small attached coral red ribbon knot above. Bottom right one cute golden yellow plump five point shooting star with curved short tiny streaking teal and sky blue ribbon tails trailing diagonally towards lower left. No shadows on ground. No writing.

## 头饰

[gear.png](sources/gear.png) 只取首行。下面保留整张素材的原始生成提示，第二、第三行已停用。


透明底，单独生成。

A precision inventory sprite atlas on a fully TRANSPARENT background for a children's dress-up app. Exactly FOUR columns by THREE rows, 12 isolated individual items on an invisible evenly spaced grid, landscape 4:3 ratio. Center every object in its equal size cell, leave a generous 15 percent transparent margin all around each, no overlap, no labels, no text, no people, no animals, no heads, no bodies, no stands, no shadows. Straight frontal view of all items, level upright (not at an angle). All exquisite Japanese needle-felt plush miniature objects, dense matte wool, soft shadows WITHIN the objects, warm light upper left, tiny hand stitches, lightly scalloped edges, simple iconic chunky shapes, premium handcrafted toy. A coastal collection in seafoam mint, honey, coral and ocean blue, NO pearls.
TOP row FOUR items from left: 1 low flat woven straw sunhat with short brim with coral band and mint shell accent. 2 red plump coral bow with playful scallop edges. 3 miniature pink bunny ear shaped knotted ribbon bow, two little rabbit ear loops with mint center. 4 tiny honey gold three point crown, sea blue gem.
MIDDLE row FOUR separate mini garments, strictly front view symmetrical, very short baby proportions WIDE and cropped, no sleeves. 1 a very short sky blue knitted scarf horizontally looped, one small end hanging at LEFT with white wave embroidery. 2 short seafoam garden dungarees with two straps, honey buttons. 3 peach short pinafore apron with a heart pocket and scallop hem. 4 short flared red cape, gold star clasp, no hood.
BOTTOM row FOUR: 1 round sunflower brooch golden felt petals brown center. 2 open turquoise picture book with cute shell illustration. 3 plump gold jingle bell tied with a coral ribbon. 4 golden star-tipped magic wand with short blue handle.

## 场景

不透明，四格无间隔。

A production background atlas, FOUR equally sized full bleed landscape scenic illustrations precisely arranged in a 2x2 grid, no gaps, no borders or divider lines. Overall wide landscape 2:1. Each background is an EMPTY little stage for a plush mascot to be added later. NO animals, no characters, no people, no words or writing. Dreamy handmade needle felt and layered paper dioramas with beautifully lit wool fibers and delicate blanket stitching, warm light, colorful yet soft premium picture book. Front elevation, each has a very uncluttered bright center and an open floor. All recognizable scenic details and objects at far left and far right; middle 50 percent mostly empty at all heights.
TOP LEFT a bright creamy vanilla seaside craft workshop with spools of pastel yarn and needle felt seashells on left and little round porthole with ocean view and bunting on right, broad warm cream wall in center and light wood desk floor. TOP RIGHT a sunny soft mint meadow overlooking the blue sea, daisies in corners, distant little white coastal lighthouse on right, mint hills and fluffy clouds, duck egg blue sky. BOTTOM LEFT blue sky above miniature sunny coastal farm, red barn on left, white picket fence, golden hay bales, soft wheat field, apple tree right, sea on distant horizon. BOTTOM RIGHT magical dusky periwinkle twilight cove, softly glowing crescent moon and stitched yellow stars, layered pastel lavender sea waves and fluffy wool clouds, blush shell and gentle pink coral at edges. Edge to edge no outlines.

## 贝壳珍珠标志

正式图见 [shell.png](sources/shell.png)。复用时优先原图。

Extract and refine the signature scallop and pearl emblem from the bunny's green hair clip in the reference into a single centered symmetrical front-facing brand badge, transparent square canvas, 12 percent clear margin. One mint sea-green needle-felt fan shell, five large plump rounded scallops, tallest in middle, four simple ivory hand-stitched radial lines converging toward base. One luminous round cream pearl about 32 percent of shell width nestled in front of lower center of shell. Clean bold iconic silhouette, dimensional tactile miniature wool applique, soft warm light upper left. No animal, no text, no ornaments, no outline, no drop shadow, no background.
