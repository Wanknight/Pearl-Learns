package com.example.myapp.tpr.config

/**
 * TPR 动作词与绘本动效目录（提供默认展示文案、家长带练提示与动效类型兜底）
 * 标准单元 v2 JSON 会优先使用自身字段；若历史/外部课程未填写，则回退到此目录。
 */
data class TprCommandMeta(
    val commandKey: String,
    val displayEn: String,
    val displayZh: String,
    val lyricLine: String,
    val gestureHint: String,
    val motionType: String
)

object TprCommandCatalog {
    private val entries: Map<String, TprCommandMeta> = listOf(
        // Stage 1 - U1 Hello Hello
        TprCommandMeta("clap", "Clap your hands", "拍拍手", "Hello hello, can you clap your hands?", "面对面双手轻轻对拍，带动宝宝小手拍一拍", "CLAP"),
        TprCommandMeta("stretch", "Stretch up high", "向上伸展", "Can you stretch up high?", "举起双手向上伸高，像摸云朵一样", "STRETCH"),
        TprCommandMeta("touch-toes", "Touch your toes", "摸摸脚趾", "Can you touch your toes?", "弯腰用小手轻轻碰一碰脚趾", "TOES"),
        TprCommandMeta("turn-around", "Turn around", "转个圈", "Can you turn around?", "扶着宝宝小手原地慢慢转一圈", "TURN_AROUND"),
        TprCommandMeta("say-hello", "Say hello", "打招呼", "Can you say hello?", "挥挥小手微笑打招呼：Hello!", "WAVE"),
        TprCommandMeta("stamp", "Stamp your feet", "跺跺脚", "Hello hello, can you stamp your feet?", "两只小脚交替轻轻踩地跺一跺", "STAMP"),

        // Stage 1 - U2 & U3 Body Parts
        TprCommandMeta("head", "Head", "头", "Put it on your head. Head!", "用食指轻轻点一点宝宝的小脑袋", "HEAD"),
        TprCommandMeta("nose", "Nose", "鼻子", "Put it on your nose. Nose!", "用小手指轻轻点一点鼻尖", "NOSE"),
        TprCommandMeta("chin", "Chin", "下巴", "Put it on your chin. Chin!", "用小手指轻轻碰一下小下巴", "CHIN"),
        TprCommandMeta("arm", "Arm", "手臂", "Put it on your arm. Arm!", "拍一拍或指一指小手臂", "ARM"),
        TprCommandMeta("leg", "Leg", "腿", "Put it on your leg. Leg!", "轻轻拍一拍小腿", "LEG"),
        TprCommandMeta("foot", "Foot", "脚", "Put it on your foot. Foot!", "点一点或摇一摇小脚丫", "FOOT"),
        TprCommandMeta("shoulders", "Shoulders", "肩膀", "Shoulders!", "双手轻轻拍一拍两边小肩膀", "SHOULDERS"),
        TprCommandMeta("knees", "Knees", "膝盖", "Knees!", "双手轻轻拍一拍膝盖", "KNEES"),
        TprCommandMeta("toes", "Toes", "脚趾", "Toes!", "弯腰指一指或碰一碰小脚趾", "TOES"),
        TprCommandMeta("eyes", "Eyes", "眼睛", "Eyes!", "指一指眼睛，还可以眨一眨眼", "EYES"),
        TprCommandMeta("ears", "Ears", "耳朵", "Ears!", "指一指或者轻轻摸一摸小耳朵", "EARS"),
        TprCommandMeta("mouth", "Mouth", "嘴巴", "Mouth!", "指一指小嘴巴，做个亲亲表情", "MOUTH"),

        // Stage 1 - U5 Open Shut Them
        TprCommandMeta("open-shut", "Open, shut them", "张开合上", "Open, shut them, give a little clap!", "双手五指张开再握拳合上，最后拍三下手", "OPEN_SHUT"),
        TprCommandMeta("lap", "In your lap", "放腿上", "Put them in your lap, lap, lap!", "把两只小手乖乖放到大腿上拍一拍", "LAP"),
        TprCommandMeta("big-small", "Big and small", "大的小的", "Big and small!", "张开双臂比大，再缩起小手比小", "BIG_SMALL"),
        TprCommandMeta("please-thank-you", "Please & Thank you", "请和谢谢", "Please! No, thank you!", "伸手掌心向上做“请”和摇手“不用啦”动作", "OPPOSITES"),
        TprCommandMeta("fast-slow", "Fast and slow", "快的慢的", "Fast and slow!", "小手快速转动，再突然放慢动作", "OPPOSITES"),
        TprCommandMeta("loud-quiet", "Loud and quiet", "大声小声", "Loud and quiet, shh!", "双手喇叭放嘴边呼喊，再竖起食指嘘一声", "OPPOSITES"),
        TprCommandMeta("peekaboo", "Peek-a-boo", "躲猫猫", "Peek-a-boo, I see you!", "双手捂住眼睛，再突然打开笑一笑", "PEEKABOO"),

        // Stage 1 - U6 Walking Walking
        TprCommandMeta("walk", "Walking", "走一走", "Walking, walking!", "带着宝宝在房间里慢慢迈步走", "WALK"),
        TprCommandMeta("hop", "Hop", "单脚跳", "Hop, hop, hop!", "扶着宝宝腋下或双手轻轻往上蹦跳", "HOP"),
        TprCommandMeta("run", "Running", "跑一跑", "Running, running, running!", "原地小碎步快速跑起来", "RUN"),
        TprCommandMeta("stop", "Now let's stop", "停下来", "Now let's stop!", "听到 Stop 立刻定住不动，做个木头人", "STOP"),
        TprCommandMeta("tiptoe", "Tiptoe", "踮脚尖", "Tiptoe, tiptoe!", "踮起脚尖轻手轻脚像小猫一样走", "TIPTOE"),
        TprCommandMeta("jump", "Jump", "跳一跳", "Jump, jump, jump!", "双脚并拢一起向上跳", "JUMP"),
        TprCommandMeta("swim", "Swimming", "游一游", "Swimming, swimming!", "双臂在身前像小鱼一样划水", "SWIM"),
        TprCommandMeta("sleep", "Now let's sleep", "睡觉觉", "Now let's sleep!", "双手合十贴在脸颊旁闭眼装睡", "SLEEP"),

        // Stage 1 - U7 The Bath Song
        TprCommandMeta("wash-hair", "Wash my hair", "洗头发", "Wash my hair!", "双手五指张开在头顶轻轻揉搓洗头", "WASH"),
        TprCommandMeta("wash-feet", "Wash my feet", "洗脚丫", "Wash my feet!", "弯腰用手假装搓洗两只小脚丫", "WASH"),
        TprCommandMeta("wash-face", "Wash my face", "洗洗脸", "Wash my face!", "双手掌心在脸颊画圈洗脸", "WASH"),
        TprCommandMeta("wash-knees", "Wash my knees", "洗膝盖", "Wash my knees!", "双手分别揉搓左右膝盖", "WASH"),
        TprCommandMeta("wash-shoulders", "Wash my shoulders", "洗肩膀", "Wash my shoulders!", "交叉手轻轻擦洗小肩膀", "WASH"),
        TprCommandMeta("wash-toes", "Wash my toes", "洗脚趾", "Wash my toes!", "手指点一点搓一搓小脚趾", "WASH"),
        TprCommandMeta("wash-hands", "Wash my hands", "洗洗手", "Wash my hands!", "两只小手掌心相对搓一搓泡泡", "WASH"),
        TprCommandMeta("wash-nose", "Wash my nose", "洗鼻子", "Wash my nose!", "用指腹轻轻擦一擦小鼻子", "WASH"),

        // Stage 1 - U8 Put On Your Shoes
        TprCommandMeta("shoes", "Put on your shoes", "穿鞋子", "Put on your shoes!", "弯腰假装把小脚伸进鞋子里穿好", "PUT_ON"),
        TprCommandMeta("jacket", "Put on your jacket", "穿外套", "Put on your jacket!", "两只小手臂先后伸进袖子穿上外套", "PUT_ON"),
        TprCommandMeta("scarf", "Put on your scarf", "戴围巾", "Put on your scarf!", "双手绕过脖子比出围上围巾的动作", "PUT_ON"),
        TprCommandMeta("hat", "Put on your hat", "戴帽子", "Put on your hat!", "双手从上往下把帽子扣在头上", "PUT_ON"),

        // Stage 2 - S2-W01..W04
        TprCommandMeta("circle-big-small", "Big & small circle", "大圆与小圆", "Make a circle, big and small!", "手拉手先撑开大圆圈，再一起向中间靠拢变小圆", "CIRCLE"),
        TprCommandMeta("circle-round", "Round and round", "转圈圈", "Round and round!", "手拉手围成圆圈一起慢慢转起来", "TURN_AROUND"),
        TprCommandMeta("circle-up-down", "Up, down & sit down", "举高蹲下坐下", "Up, up, up! Down, down, down! Now sit down!", "手举高再蹲下，最后一起轻轻坐到地上", "CIRCLE"),
        TprCommandMeta("spin-around", "Spin around", "原地转圈", "Follow me, spin around!", "举起小手原地转一圈", "TURN_AROUND"),
        TprCommandMeta("bend-knees", "Bend your knees", "弯弯膝盖", "Bend your knees!", "双手扶膝盖轻轻蹲一蹲", "KNEES"),
        TprCommandMeta("touch-ground", "Touch the ground", "摸摸地面", "Touch the ground!", "弯腰用小手拍一拍地板", "TOES"),
        TprCommandMeta("wiggle-fingers", "Wiggle your fingers", "动动手指", "Wiggle your fingers!", "举起双手把十根小手指像弹钢琴一样抖动", "OPEN_SHUT"),
        TprCommandMeta("wave-hello", "Wave hello", "挥手问好", "Wave hello!", "高举小手左右挥动说 Hello", "WAVE"),
        TprCommandMeta("flap-arms", "Flap your arms", "挥动翅膀", "Flap your arms!", "张开双臂像小鸟一样上下扇动", "ARM"),
        TprCommandMeta("pat-back", "Pat your back", "拍拍后背", "Pat your back!", "小手伸到背后轻轻拍一拍自己", "SHOULDERS"),
        TprCommandMeta("take-seat", "Take a seat", "坐下来", "Take a seat!", "一起乖乖坐到椅子或垫子上", "SLEEP"),
        TprCommandMeta("near-far", "Near and far", "近的和远的", "Near and far!", "凑近宝宝做个笑脸（Near），再后退一步（Far）", "OPPOSITES"),
        TprCommandMeta("clean-dirty", "Clean and dirty", "干净和脏", "Clean and dirty!", "拍拍干净的小手，再装作沾了泥巴甩一甩", "OPPOSITES"),
        TprCommandMeta("high-low", "High and low", "高的和低的", "High and low!", "踮脚高高举手（High），再蹲低贴地（Low）", "STRETCH"),
        TprCommandMeta("empty-full", "Empty and full", "空的和满的", "Empty and full!", "摊开空手心，再捧起大碗装满的样子", "OPPOSITES"),
        TprCommandMeta("on-off", "On and off", "开和关", "On and off!", "用小手指按一下假想开关：开灯/关灯", "OPPOSITES"),
        TprCommandMeta("i-love-you", "I love you", "我爱你", "Skidamarink a dink a dink, I love you!", "先指自己，再比心抱抱，最后指向宝宝", "LOVE_HUG"),
        TprCommandMeta("morning-afternoon", "Morning & afternoon", "早上和下午", "I love you in the morning and in the afternoon!", "双手伸懒腰做太阳升起，再指指头顶太阳", "LOVE_HUG"),
        TprCommandMeta("evening-moon", "Evening & moon", "晚上和月亮", "I love you in the evening and underneath the moon!", "双手在头顶画一个弯弯的月亮", "SLEEP"),

        // Stage 3 - S3-W01..W02
        TprCommandMeta("cow", "Cow · Moo moo", "奶牛 哞哞", "With a moo moo here!", "双手在头顶比出牛角，模仿奶牛哞哞叫", "ANIMAL"),
        TprCommandMeta("horse", "Horse · Neigh", "小马 嘶嘶", "With a neigh neigh here!", "两手拉缰绳状，模仿小马奔跑和嘶鸣", "ANIMAL"),
        TprCommandMeta("pig", "Pig · Oink oink", "小猪 哼哼", "With an oink oink here!", "用手指轻轻顶起鼻尖做猪鼻子，学哼哼叫", "ANIMAL"),
        TprCommandMeta("sheep", "Sheep · Baa baa", "绵羊 咩咩", "With a baa baa here!", "双手在头侧比出卷卷羊角，学绵羊咩咩叫", "ANIMAL"),
        TprCommandMeta("duck", "Duck · Quack", "鸭子 嘎嘎", "With a quack quack here!", "手掌并拢放嘴前一张一合学鸭嘴嘎嘎叫", "ANIMAL"),
        TprCommandMeta("rooster", "Rooster · Cock-a-doodle-doo", "公鸡 喔喔啼", "With a cock-a-doodle-doo!", "双手叉腰扇动翅膀，抬头学公鸡打鸣", "ANIMAL"),
        TprCommandMeta("five-monkeys", "Five little monkeys", "5只小猴子", "Five little monkeys jumping on the bed!", "伸出5根手指，一起跟着节奏轻轻跳", "COUNTING"),
        TprCommandMeta("four-monkeys", "Four little monkeys", "4只小猴子", "Four little monkeys jumping on the bed!", "伸出4根手指，一边跳一边摇摇头摆摆手", "COUNTING"),
        TprCommandMeta("three-monkeys", "Three little monkeys", "3只小猴子", "Three little monkeys jumping on the bed!", "伸出3根手指，摸摸额头假装医生来啦", "COUNTING"),
        TprCommandMeta("two-monkeys", "Two little monkeys", "2只小猴子", "Two little monkeys jumping on the bed!", "伸出2根手指做剪刀手，跟着小猴子蹦一蹦", "COUNTING"),
        TprCommandMeta("one-monkey", "One little monkey", "1只小猴子", "One little monkey jumping on the bed!", "伸出1根手指，最后一起挥手说晚安", "COUNTING")
    ).associateBy { it.commandKey }

    fun find(commandKey: String): TprCommandMeta {
        val normalized = commandKey.trim().lowercase()
        return entries[normalized] ?: TprCommandMeta(
            commandKey = commandKey,
            displayEn = commandKey.replace('-', ' ').replaceFirstChar { it.uppercase() },
            displayZh = commandKey,
            lyricLine = commandKey,
            gestureHint = "跟着旋律和宝宝一起做出对应的动作",
            motionType = "GENERIC"
        )
    }
}
