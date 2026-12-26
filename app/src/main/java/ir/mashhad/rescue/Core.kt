package ir.mashhad.rescue

fun latin(s: String) = s.map { c ->
    when (c) { in '۰'..'۹' -> '0' + (c - '۰'); in '٠'..'٩' -> '0' + (c - '٠'); else -> c }
}.joinToString("")
fun fa(v: Any) = v.toString().map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

fun validNationalCode(input: String): Boolean {
    val c = latin(input).trim()
    if (c.length != 10 || c.any { it !in '0'..'9' } || c.all { it == c[0] }) return false
    val r = (0..8).sumOf { (c[it] - '0') * (10 - it) } % 11
    return c[9] - '0' == if (r < 2) r else 11 - r
}

val places = listOf(700 to "مرکز پاسخگویی اضطراری", 705 to "پایگاه ملک‌آباد (شهید جعفری)",
    706 to "پایگاه امام رضا (ع) آبروان", 707 to "پایگاه شهید رئیسی", 710 to "مرکز پیام منطقه 1",
    720 to "مرکز پیام منطقه 2", 730 to "مرکز پیام منطقه 3", 740 to "مرکز پیام منطقه 4", 750 to "مرکز پیام منطقه ثامن")

fun placeLabel(code: String) = places.firstOrNull { it.first.toString() == code }?.let { "${it.second} - ${it.first}" }
    ?: code.ifBlank { "مشخص نشده" }

private fun plain(s: String) = s.replace('ي', 'ی').replace('ك', 'ک').replace("\u200C", "").filterNot { it.isWhitespace() }

/** نفر اول تحویل‌گیرنده همیشه خود کاربر است؛ نام دیگر از دست نمی‌رود. */
fun ownShift(s: Shift, name: String): Shift {
    val old = s.r1.trim()
    return when {
        name.isBlank() -> s
        old.isEmpty() || plain(old) == plain(name) -> s.copy(r1 = name)
        s.r2.isBlank() || plain(s.r2) == plain(name) -> s.copy(r1 = name, r2 = old, rc = 2)
        else -> s.copy(r1 = name, changes = listOf(s.changes, "تحویل‌گیرنده قبلی: $old").filter { it.isNotBlank() }.joinToString("\n"))
    }
}

object Jalali {
    val months = listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")
    private val week = listOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه")
    val years = 1380..1450
    private fun epochDay(y: Int, m: Int, d: Int): Long {
        val j = y + 1595
        val days = -355668 + 365 * j + j / 33 * 8 + (j % 33 + 3) / 4 + d +
            if (m < 7) (m - 1) * 31 else (m - 7) * 30 + 186
        return days - 719528L
    }
    fun length(y: Int, m: Int) = when {
        m <= 6 -> 31
        m <= 11 -> 30
        else -> (epochDay(y + 1, 1, 1) - epochDay(y, 12, 1)).toInt()
    }
    fun valid(y: Int, m: Int, d: Int) = y in years && m in 1..12 && d in 1..length(y, m)
    fun dayIndex(y: Int, m: Int, d: Int) = Math.floorMod(epochDay(y, m, d) + 5, 7L).toInt()
    fun weekday(y: Int, m: Int, d: Int) = week[dayIndex(y, m, d)]
    val weekNames get() = week
    fun today(): Triple<Int, Int, Int> {
        val now = System.currentTimeMillis()
        val e = Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
        var y = years.first
        while (y < years.last && epochDay(y + 1, 1, 1) <= e) y++
        var m = 1
        while (m < 12 && epochDay(y, m + 1, 1) <= e) m++
        return Triple(y, m, (e - epochDay(y, m, 1)).toInt() + 1)
    }
    fun parse(s: String): Triple<Int, Int, Int>? {
        val p = latin(s).trim().split("/").map { it.toIntOrNull() ?: return null }
        return if (p.size == 3 && valid(p[0], p[1], p[2])) Triple(p[0], p[1], p[2]) else null
    }
}

data class Code(val number: Int, val eoc: String?, val vhf: String?)

object Codes {
    private const val RAW = """
0: VHF: با احتیاط عمل کنید
1: VHF: پیام واضح نیست
2: VHF: پیام واضح است
4: VHF: شنیدم، بله (مفهوم شد)
5: VHF: تست ارتباط رادیویی
6: VHF: وضعیت آماده باش
7: VHF: خودرو خراب است
10: VHF: آماده انجام مأموریت
13: VHF: وضعیت جاده از لحاظ ترافیک
14: اعلام کد نمائید
15: عوامل اورژانس ‖ تحویل مصدوم به اورژانس
16: هماهنگی با مرکز درمانی جهت پذیرش مصدوم، بیمار
17: حادثه کذب
18: حادثه خسارتی، فاقد مصدوم
19: لغو مأموریت
20: اعلام موقعیت تیم عملیاتی، اعلام آدرس
21: تماس تلفنی با .....
22: اعلام آمار
23: مراجعه حضوری
24: پایان عملیات
25: درخواست عوامل آتش‌نشانی ‖ اطفای حریق
26: تحویل مصدوم، بیمار به ..... ‖ مصدوم بستری شد
27: VHF: مصدومین و مجروحین یا تعداد آن
28: اخذ رضایت شخصی ‖ اعزام به مرکز درمانی
29: درمان سرپایی مصدوم، بیمار
30: تعداد مصدوم، بیمار انتقالی به مرکز درمانی ‖ تصادف جزئی
31: تعداد حادثه‌دیدگان رهاسازی‌شده از ..... ‖ تصادف کلی
32: پوشش حادثه توسط ..... ‖ قبل از رسیدن آمبولانس مصدوم منتقل شد
33: اقدام فوری، سریع
34: درخواست عوامل اداره برق ‖ هماهنگی با مرکز درمانی
35: فوت فرد حادثه‌دیده ‖ فوت مصدوم یا تعداد فوتی
36: کیسه جسد
37: وضعیت جوی
38: شهادت عوامل امدادی
39: استقرار در ..... ‖ استقرار در محل حادثه
40: عوامل حراست
41: VHF: شروع مأموریت
46: VHF: اطلاع به اورژانس
48: VHF: خفگی در آب
51: VHF: آمبولانس اضافی اعزام نمایید
52: VHF: مکالمه کوتاه شود
54: سرقت تجهیزات جمعیت
55: محل اصابت مراکز جمعیت
56: محل اصابت مراکز درمانی
57: بمب عمل‌نکرده
58: درخواست تیم آنست
59: تیم چک و خنثی
60: عوامل فراجا ‖ اطلاع به ناجا
61: انتقال به مکان امن ‖ اطلاع به آتش‌نشانی
62: اسکان اضطراری
63: VHF: آدرس اعلام شود
64: غذا، تغذیه
65: کیلومتر خودرو
66: حمله مسلحانه
68: اطلاعات تکمیلی پیرامون موضوع بدهید
70: حمله هوایی
71: VHF: وضعیت عادی
72: مسئول شیفت، فرمانده عملیات صحبت نماید
75: سوختگیری خودرو
80: نیاز به اعزام آمبولانس ‖ نیاز به تجهیزات امدادی
81: نیاز به اعزام ست نجات / تیم آوار ‖ نیاز به خودرو نجات یا ست نجات
82: نیاز به تجهیزات امدادی .....
83: حادثه تروریستی
90: امداد هوایی ‖ نیاز به امداد هوایی
94: درخواست عوامل اداره گاز
96: اعزام به ... (محل مورد نظر)
97: رسیدن به ... (محل مورد نظر)
98: دسترسی به فرد حادثه‌دیده
99: وضعیت مصدوم، بیمار بسیار بدحال
"""
    val all = RAW.trim().lines().map { line ->
        val n = line.substringBefore(": ").toInt()
        val t = line.substringAfter(": ")
        when {
            t.startsWith("VHF: ") -> Code(n, null, t.removePrefix("VHF: "))
            "‖" in t -> Code(n, t.substringBefore("‖").trim(), t.substringAfter("‖").trim())
            else -> Code(n, t, null)
        }
    }.sortedBy { it.number }
    fun search(q: String) = latin(q).let { s -> if (s.isEmpty()) all else all.filter { it.number.toString() == s } }
}
