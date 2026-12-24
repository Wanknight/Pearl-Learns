package com.example.myapp.runtime

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.myapp.R

data class CommandVisualMeta(
    val commandKey: String,
    val englishDisplay: String,
    val chineseLabel: String,
    val parentTip: String,
    val accentColor: Color,
    @DrawableRes val iconResId: Int,
    val illustrationType: ActionIllustrationType = ActionIllustrationType.NONE,
    val origamiKind: OrigamiArtKind = OrigamiArtKind.MOTION_MOVE
)

object TprIllustrationResolver {

    private val palette = listOf(
        Color(0xFFFFE0D6),
        Color(0xFFD8EFF8),
        Color(0xFFFFF0C2),
        Color(0xFFDDF0E2),
        Color(0xFFECE0F8)
    )

    private val registry: Map<String, CommandVisualMeta> = mapOf(
        "head" to CommandVisualMeta("head", "Head", "小脑袋", "轻轻摸一摸宝宝的小脑袋", palette[0], R.drawable.tpr_vocab_head, origamiKind = OrigamiArtKind.BODY_HEAD),
        "nose" to CommandVisualMeta("nose", "Nose", "小鼻子", "用食指轻点一下小鼻尖", palette[1], R.drawable.tpr_vocab_nose, origamiKind = OrigamiArtKind.BODY_NOSE),
        "mouth" to CommandVisualMeta("mouth", "Mouth", "小嘴巴", "指着嘴巴张开笑一笑", palette[2], R.drawable.tpr_vocab_mouth, origamiKind = OrigamiArtKind.BODY_MOUTH),
        "ears" to CommandVisualMeta("ears", "Ears", "小耳朵", "轻轻捏一捏两边小耳朵", palette[3], R.drawable.tpr_vocab_ears, origamiKind = OrigamiArtKind.BODY_EARS),
        "eyes" to CommandVisualMeta("eyes", "Eyes", "大眼睛", "指指眼睛眨呀眨", palette[4], R.drawable.tpr_vocab_eyes, origamiKind = OrigamiArtKind.BODY_EYES),
        "shoulders" to CommandVisualMeta("shoulders", "Shoulders", "小肩膀", "双手搭在肩膀上晃一晃", palette[0], R.drawable.tpr_vocab_shoulders, origamiKind = OrigamiArtKind.BODY_SHOULDERS),
        "knees" to CommandVisualMeta("knees", "Knees", "小膝盖", "弯弯腰拍拍两个小膝盖", palette[1], R.drawable.tpr_vocab_knees, origamiKind = OrigamiArtKind.BODY_KNEES),
        "toes" to CommandVisualMeta("toes", "Toes", "小脚趾", "摸摸可爱的小脚丫", palette[2], R.drawable.tpr_vocab_toes, origamiKind = OrigamiArtKind.BODY_FEET),
        "hands" to CommandVisualMeta("hands", "Hands", "小手手", "举起双手摇一摇", palette[3], R.drawable.tpr_vocab_hands, origamiKind = OrigamiArtKind.BODY_HANDS),
        "feet" to CommandVisualMeta("feet", "Feet", "小脚丫", "抬抬脚丫跺一跺", palette[4], R.drawable.tpr_vocab_feet, origamiKind = OrigamiArtKind.BODY_FEET),
        "foot" to CommandVisualMeta("foot", "Foot", "小脚", "轻拍一下小脚背", palette[4], R.drawable.tpr_vocab_feet, origamiKind = OrigamiArtKind.BODY_FEET),
        "chin" to CommandVisualMeta("chin", "Chin", "小下巴", "轻轻托一托小下巴", palette[0], R.drawable.tpr_vocab_mouth, origamiKind = OrigamiArtKind.BODY_MOUTH),
        "arm" to CommandVisualMeta("arm", "Arm", "小手臂", "挥挥手臂像小翅膀", palette[1], R.drawable.tpr_vocab_hands, origamiKind = OrigamiArtKind.BODY_SHOULDERS),
        "leg" to CommandVisualMeta("leg", "Leg", "小腿", "拍拍大腿踏踏步", palette[2], R.drawable.tpr_vocab_knees, origamiKind = OrigamiArtKind.BODY_KNEES),
        "finger" to CommandVisualMeta("finger", "Finger", "小手指", "伸出一根食指点一点", palette[3], R.drawable.tpr_action_point, origamiKind = OrigamiArtKind.BODY_FINGER),

        "clap" to CommandVisualMeta("clap", "Clap", "拍拍手", "双手在胸前开心拍拍手", palette[0], R.drawable.tpr_action_clap, ActionIllustrationType.CLAP, OrigamiArtKind.BODY_HANDS),
        "wave" to CommandVisualMeta("wave", "Wave", "挥挥手", "高举右手左右摇晃说 Hello", palette[1], R.drawable.tpr_action_wave, ActionIllustrationType.SAY_HELLO, OrigamiArtKind.BODY_HANDS),
        "hello" to CommandVisualMeta("hello", "Hello!", "你好呀", "招招手微笑说 Hello", palette[2], R.drawable.tpr_action_wave, ActionIllustrationType.SAY_HELLO, OrigamiArtKind.BODY_HANDS),
        "say-hello" to CommandVisualMeta("say-hello", "Say Hello!", "挥手问好", "举起小手左右摆动打招呼", palette[2], R.drawable.tpr_action_wave, ActionIllustrationType.SAY_HELLO, OrigamiArtKind.BODY_HANDS),
        "walk" to CommandVisualMeta("walk", "Walk", "走一走", "原地大步走一走", palette[3], R.drawable.tpr_action_walk, origamiKind = OrigamiArtKind.MOTION_MOVE),
        "walking" to CommandVisualMeta("walking", "Walking", "走呀走", "拉着宝宝的小手慢慢走", palette[3], R.drawable.tpr_action_walk, origamiKind = OrigamiArtKind.MOTION_MOVE),
        "run" to CommandVisualMeta("run", "Run", "跑一跑", "原地小碎步快快跑", palette[4], R.drawable.tpr_action_run, origamiKind = OrigamiArtKind.MOTION_MOVE),
        "running" to CommandVisualMeta("running", "Running", "跑呀跑", "原地轻快小跑", palette[4], R.drawable.tpr_action_run, origamiKind = OrigamiArtKind.MOTION_MOVE),
        "jump" to CommandVisualMeta("jump", "Jump", "跳一跳", "双脚轻轻向上跳", palette[0], R.drawable.tpr_action_jump, origamiKind = OrigamiArtKind.MOTION_MOVE),
        "hop" to CommandVisualMeta("hop", "Hop", "蹦一蹦", "像小兔子一样蹦一蹦", palette[0], R.drawable.tpr_action_jump, origamiKind = OrigamiArtKind.MOTION_MOVE),
        "stop" to CommandVisualMeta("stop", "Stop", "停下来", "立刻定格变成小木头人", palette[1], R.drawable.tpr_action_stand, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "sit" to CommandVisualMeta("sit", "Sit Down", "坐下来", "轻轻坐到小垫子上", palette[2], R.drawable.tpr_action_sit, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "stand" to CommandVisualMeta("stand", "Stand Up", "站起来", "拉起小手站起来", palette[3], R.drawable.tpr_action_stand, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "open" to CommandVisualMeta("open", "Open", "打开", "小手张开像一朵花", palette[4], R.drawable.tpr_action_open, origamiKind = OrigamiArtKind.MOTION_HANDS),
        "shut" to CommandVisualMeta("shut", "Shut", "合上", "小手握成小拳头", palette[0], R.drawable.tpr_action_close, origamiKind = OrigamiArtKind.MOTION_HANDS),
        "close" to CommandVisualMeta("close", "Close", "闭上/合上", "双手合拢盖起来", palette[0], R.drawable.tpr_action_close, origamiKind = OrigamiArtKind.MOTION_HANDS),
        "up" to CommandVisualMeta("up", "Up", "向上", "双手高高举向天空", palette[1], R.drawable.tpr_action_up, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "down" to CommandVisualMeta("down", "Down", "向下", "蹲下来摸摸地板", palette[2], R.drawable.tpr_action_down, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "left" to CommandVisualMeta("left", "Left", "向左", "身体向左摇一摇", palette[3], R.drawable.tpr_action_left, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "right" to CommandVisualMeta("right", "Right", "向右", "身体向右摇一摇", palette[4], R.drawable.tpr_action_right, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "point" to CommandVisualMeta("point", "Point", "指一指", "伸出食指指一指", palette[0], R.drawable.tpr_action_point, origamiKind = OrigamiArtKind.BODY_FINGER),
        "touch" to CommandVisualMeta("touch", "Touch", "摸一摸", "伸手轻轻摸一摸", palette[1], R.drawable.tpr_action_touch, origamiKind = OrigamiArtKind.MOTION_HANDS),
        "touch-toes" to CommandVisualMeta("touch-toes", "Touch Your Toes", "弯腰摸脚趾", "弯下腰双手去碰小脚趾", palette[1], R.drawable.tpr_action_touch, ActionIllustrationType.TOUCH_TOES, OrigamiArtKind.BODY_FEET),
        "stomp" to CommandVisualMeta("stomp", "Stomp", "跺跺脚", "抬起小脚重重踩向地面", palette[2], R.drawable.tpr_action_stomp, ActionIllustrationType.STAMP, OrigamiArtKind.BODY_FEET),
        "stamp" to CommandVisualMeta("stamp", "Stamp", "跺跺脚", "抬起小脚用力跺一跺地面", palette[2], R.drawable.tpr_action_stomp, ActionIllustrationType.STAMP, OrigamiArtKind.BODY_FEET),
        "stretch" to CommandVisualMeta("stretch", "Stretch", "向上伸展", "双脚站稳，双手高高举向天空", palette[1], R.drawable.tpr_action_up, ActionIllustrationType.STRETCH, OrigamiArtKind.MOTION_DIRECTION),
        "turn" to CommandVisualMeta("turn", "Turn Around", "转个圈", "张开小手原地转一个大圆圈", palette[3], R.drawable.tpr_action_wave, ActionIllustrationType.TURN_AROUND, OrigamiArtKind.MOTION_DIRECTION),
        "turn-around" to CommandVisualMeta("turn-around", "Turn Around", "原地转圈", "张开双臂原地转个圈", palette[3], R.drawable.tpr_action_wave, ActionIllustrationType.TURN_AROUND, OrigamiArtKind.MOTION_DIRECTION),
        "circle" to CommandVisualMeta("circle", "Make a Circle", "围成圆圈", "手拉手围成一个大圆圈", palette[4], R.drawable.tpr_song_make_a_circle, origamiKind = OrigamiArtKind.MOTION_DIRECTION),
        "wash" to CommandVisualMeta("wash", "Wash", "洗一洗", "双手互相搓一搓洗干净", palette[1], R.drawable.tpr_vocab_hands, origamiKind = OrigamiArtKind.MOTION_HANDS),
        "bath" to CommandVisualMeta("bath", "Bath", "洗香香", "假装洗泡泡澡搓搓身体", palette[1], R.drawable.tpr_vocab_hands, origamiKind = OrigamiArtKind.MOTION_HANDS),

        "shoes" to CommandVisualMeta("shoes", "Shoes", "小鞋子", "假装弯腰穿好小鞋子", palette[4], R.drawable.tpr_vocab_feet, origamiKind = OrigamiArtKind.CLOTH_SHOES),
        "jacket" to CommandVisualMeta("jacket", "Jacket", "小外套", "假装套上小外套拉拉链", palette[0], R.drawable.tpr_vocab_shoulders, origamiKind = OrigamiArtKind.CLOTH_JACKET),
        "scarf" to CommandVisualMeta("scarf", "Scarf", "小围巾", "像小珍珠一样围上小围巾", palette[1], R.drawable.tpr_vocab_shoulders, origamiKind = OrigamiArtKind.CLOTH_SCARF),
        "hat" to CommandVisualMeta("hat", "Hat", "小帽子", "双手把小帽子戴在头上", palette[2], R.drawable.tpr_vocab_head, origamiKind = OrigamiArtKind.CLOTH_HAT),
        "put" to CommandVisualMeta("put", "Put On", "穿上", "假装穿上衣物或鞋子", palette[4], R.drawable.tpr_vocab_hands, origamiKind = OrigamiArtKind.CLOTH_JACKET),

        "apple" to CommandVisualMeta("apple", "Apple", "红苹果", "假装咬一口脆脆的苹果", palette[0], R.drawable.tpr_vocab_apple, origamiKind = OrigamiArtKind.FOOD_APPLE),
        "banana" to CommandVisualMeta("banana", "Banana", "黄香蕉", "假装剥开一根香蕉", palette[2], R.drawable.tpr_vocab_banana, origamiKind = OrigamiArtKind.FOOD_BANANA),
        "ball" to CommandVisualMeta("ball", "Ball", "小皮球", "双手拍拍大皮球", palette[1], R.drawable.tpr_vocab_ball, origamiKind = OrigamiArtKind.TOY_BALL),
        "car" to CommandVisualMeta("car", "Car", "小汽车", "双手握方向盘嘀嘀嘀", palette[3], R.drawable.tpr_vocab_car, origamiKind = OrigamiArtKind.TOY_CAR),
        "cat" to CommandVisualMeta("cat", "Cat", "小猫咪", "双手在脸旁学小猫胡须", palette[4], R.drawable.tpr_vocab_cat, origamiKind = OrigamiArtKind.ANIMAL_CAT),
        "dog" to CommandVisualMeta("dog", "Dog", "小狗狗", "学小狗汪汪叫摇尾巴", palette[0], R.drawable.tpr_vocab_dog, origamiKind = OrigamiArtKind.ANIMAL_DOG),
        "monkey" to CommandVisualMeta("monkey", "Monkey", "小猴子", "挠挠头学小猴子蹦蹦跳", palette[2], R.drawable.tpr_action_jump, origamiKind = OrigamiArtKind.ANIMAL_MONKEY),
        "monkeys" to CommandVisualMeta("monkeys", "Monkeys", "小猴子", "学五只小猴子蹦跳", palette[2], R.drawable.tpr_song_five_little_monkeys, origamiKind = OrigamiArtKind.ANIMAL_MONKEY),
        "cow" to CommandVisualMeta("cow", "Cow", "小奶牛", "学小奶牛哞哞叫", palette[3], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_COW),
        "pig" to CommandVisualMeta("pig", "Pig", "小猪", "学小猪哼哼扭一扭", palette[0], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_PIG),
        "duck" to CommandVisualMeta("duck", "Duck", "小鸭子", "学小鸭子嘎嘎拍翅膀", palette[2], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_DUCK),
        "sheep" to CommandVisualMeta("sheep", "Sheep", "小绵羊", "学小绵羊咩咩叫", palette[4], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_SHEEP),
        "rooster" to CommandVisualMeta("rooster", "Rooster", "大公鸡", "学大公鸡喔喔啼", palette[2], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_DUCK),
        "turkey" to CommandVisualMeta("turkey", "Turkey", "大火鸡", "学大火鸡咕噜咕噜摇尾巴", palette[2], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_DUCK),
        "horse" to CommandVisualMeta("horse", "Horse", "小骏马", "学小马哒哒跑", palette[0], R.drawable.tpr_song_old_macdonald, origamiKind = OrigamiArtKind.ANIMAL_DOG)
    )

    fun allSampleDistractorKeys(): List<String> = listOf(
        "clap", "stamp", "stretch", "touch-toes", "turn-around", "say-hello",
        "head", "nose", "eyes", "ears", "shoes", "hat", "cow", "duck", "monkey", "jump"
    )

    fun resolveMeta(rawKey: String): CommandVisualMeta {
        val normalized = rawKey.trim().lowercase()
        registry[normalized]?.let { return it }

        val tokens = normalized.split(Regex("[-_\\s]+")).filter { it.isNotBlank() }
        for (token in tokens) {
            registry[token]?.let { matched ->
                val prettyEn = tokens.joinToString(" ") { t -> t.replaceFirstChar { c -> c.uppercase() } }
                return matched.copy(
                    commandKey = rawKey,
                    englishDisplay = prettyEn
                )
            }
        }

        val color = palette[(normalized.hashCode() and 0x7fffffff) % palette.size]
        val prettyEn = tokens.joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
            .ifBlank { rawKey.trim().replaceFirstChar { it.uppercase() } }
        return CommandVisualMeta(
            commandKey = rawKey,
            englishDisplay = prettyEn,
            chineseLabel = "跟着声音做动作",
            parentTip = "家长先示范一次，鼓励宝宝开心模仿",
            accentColor = color,
            iconResId = R.drawable.tpr_action_wave,
            origamiKind = OrigamiArtKind.MOTION_MOVE
        )
    }
}
