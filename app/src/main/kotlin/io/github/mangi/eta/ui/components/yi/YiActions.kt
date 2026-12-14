package io.github.mangi.eta.ui.components.yi

import kotlin.math.pow

internal val poses = """
待机 微笑 思考 挥手 哈欠 睡觉 揉眼 伸懒腰 打字 读书 观察 写字 比心 害羞 哭泣 生气 奶茶 听歌 加油 礼物
草莓 吐司 煎饼 揉面 裱花 吹蜡烛 拉面 可可 冰淇淋 西瓜 便当 摇饮 爆米花 泡茶 饼干 开饭
撑伞 踩水 接雪 堆雪人 闻花 浇水 追蝶 拾叶 钓鱼 远眺 地图 提灯 墨镜 扇风 纸飞机 抱地球
吉他 小提琴 击鼓 长笛 唱歌 荧光棒 芭蕾 沙锤 游戏 扑克 骰子 下棋 绘画 拍照 吹泡泡 魔术
收到 点赞 剪刀手 敬礼 抱猫 梳毛 玫瑰 情书 惊讶 大笑 担心 躲藏 背包 摇铃 沙漏 星光
""".trim().split(Regex("\\s+"))

internal data class Act(val id:Int, val name:String, val frames:List<Int>) {
    val group get()= when(frames.first()) {
        in 0..19 -> "日常"
        in 20..35 -> "厨房"
        in 36..51 -> "旅行"
        in 52..67 -> "游艺"
        else -> "心意"
    }
}

// Each row is a starting illustration, with a hand-picked set of continuations.
private val routes="""
3 4 10 17
12 70 77 69
10 11 9 46
12 71 70 80
5 6 7 27 79
6 4 79 72 38
7 27 76 21 5
18 3 21 80 58
11 2 68 60 75
11 4 10 33 63
76 42 43 45 64
75 50 8 64 9
13 74 72 83 19
79 12 75 1 74
72 79 27 7 12
14 79 16 60 77
34 17 8 28 21
56 52 55 58 5
57 69 71 54 56
25 74 67 20 83
24 28 31 34 12
27 20 33 16 80
21 20 35 76 24
22 24 34 26 4
25 20 65 19 13
19 77 12 83 65
16 35 27 15 69
34 9 5 21 72
29 76 49 13 20
48 49 31 77 30
35 33 40 72 45
16 20 29 28 76
60 76 77 14 17
34 40 9 11 27
27 16 21 72 19
26 30 22 69 29
37 40 47 75 38
77 36 42 65 7
39 27 65 79 83
65 70 47 33 19
42 74 64 65 13
40 42 36 43 7
40 65 37 10 77
9 64 11 47 40
76 30 72 4 45
46 65 44 51 38
80 45 47 51 10
45 79 83 9 75
29 49 65 70 44
28 16 48 29 5
45 75 37 77 83
80 46 12 65 83
56 54 17 58 13
55 58 17 56 74
59 18 56 57 77
53 42 40 17 58
57 52 54 12 13
18 56 58 70 83
59 74 65 7 77
54 56 58 57 18
15 69 77 32 4
62 67 76 15 77
61 63 60 76 69
2 10 69 15 33
40 83 72 19 11
70 77 40 39 48
42 72 76 77 37
19 74 72 83 61
8 71 3 18 69
70 12 18 19 77
65 77 48 13 3
80 68 46 18 47
5 12 66 34 73
72 77 65 41 80
75 13 12 40 19
13 50 74 12 79
79 77 67 10 14
70 12 6 72 32
10 79 14 47 27
6 72 76 5 3
46 30 45 36 48
18 7 25 19 56
2 4 8 71 7
12 51 47 50 5
""".trim().lines()
internal val acts:List<Act> = buildList {
    poses.forEachIndexed { i,n -> add(Act(i,n,listOf(i))) }
    routes.forEachIndexed { start,row ->
        row.split(" ").map(String::toInt).forEach { next ->
            val end=when(next){
                4,79 -> 5
                5 -> 6
                6 -> 7
                11 -> 75
                24 -> 25
                35 -> 26
                38 -> 39
                46 -> 45
                54,56,57,59 -> 18
                74,75,19,72,83 -> 12
                14,15,78 -> 27
                60,63,8 -> 69
                12,70 -> 13
                1,77 -> 3
                else -> 1
            }
            val last=if(end==start || end==next) 68 else end
            add(Act(size,poses[start]+" · "+poses[next],listOf(start,next,if(last==start)3 else last)))
        }
    }
}

internal fun moodNow(value:Int, at:Long, now:Long):Int =
    (60+(value-60)*0.5.pow((now-at).coerceAtLeast(0)/21600000.0)).toInt().coerceIn(0,100)
internal fun moodLabel(v:Int)=when {v>=80 -> "雀跃";v>=65 -> "愉快";v>=48 -> "安然";else -> "想歇歇"}
internal fun moodDelta(text:String):Int {
    val warm=listOf("开心","喜欢","谢谢","爱你","哈哈","好棒","加油","抱抱")
    val sad=listOf("伤心","生气","难过","讨厌","失落","焦虑","孤单","不开心")
    return if(sad.any(text::contains)) -7 else if(warm.any(text::contains)) 6 else 1
}
internal fun extractNote(q:String):String? {
    val v=q.trim()
    if(v.length !in 4..160 || v.any(Char::isDigit) || listOf("密","证件","地址","电话","账号","邮箱","@","令牌","token","key","？","?").any{v.contains(it,true)}) return null
    return v.takeIf { listOf("我喜欢","我最喜欢","我不喜欢","我的爱好是","我习惯","我希望你叫我","请记住","我偏爱").any(v::startsWith) }
}

