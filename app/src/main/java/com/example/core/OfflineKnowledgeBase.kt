package com.example.core

object OfflineKnowledgeBase {

    fun matchCodingHelp(lower: String, lang: String): String? {
        val header = when (lang) {
            "ur" -> "یہ رہا آف لائن کوڈنگ گائیڈ:\n\n"
            "roman_ur" -> "Ye raha helpful offline coding example:\n\n"
            else -> "Here's a clean example you can use right away:\n\n"
        }

        return when {
            lower.contains("kotlin") && (lower.contains("list") || lower.contains("lazy") || lower.contains("compose")) ->
                header + """```kotlin
@Composable
fun GreetingList(names: List<String>) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(names) { name ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text("Hello, ${'$'}name!", modifier = Modifier.padding(16.dp))
            }
        }
    }
}
```
Tip: Always use `remember` for state and `key = { it.id }` when items can reorder."""

            lower.contains("kotlin") || lower.contains("android code") ->
                header + """```kotlin
// Kotlin Coroutine + StateFlow pattern
class CounterViewModel : ViewModel() {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    fun increment() { _count.value++ }
}
```
Kotlin keeps Android apps safe with null-safety (`?`), `data class`, and lightweight coroutines."""

            lower.contains("python") ->
                header + """```python
# Simple, clean Python function with list comprehension
def analyze_scores(scores):
    if not scores:
        return {"avg": 0, "high": 0}
    return {
        "avg": round(sum(scores) / len(scores), 2),
        "high": max(scores),
        "passed": [s for s in scores if s >= 50]
    }

print(analyze_scores([72, 88, 45, 95]))
```"""

            lower.contains("html") || lower.contains("css") || lower.contains("website") ->
                header + """```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>Baby AI Card</title>
  <style>
    body { background:#06070d; color:#f4f3ff; font-family:sans-serif; display:grid; place-items:center; min-height:100vh; }
    .card { padding:24px; border-radius:18px; background:linear-gradient(135deg,#1a1636,#110e22); border:1px solid #3a326a; }
  </style>
</head>
<body>
  <div class="card"><h2>Hello from Baby AI</h2><p>Fast, clean, offline-ready page.</p></div>
</body>
</html>
```"""

            lower.contains("javascript") || lower.contains(" js ") || lower.endsWith(" js") ->
                header + """```javascript
// Clean async/await fetch helper with error handling
async function loadJson(url) {
  try {
    const res = await fetch(url);
    if (!res.ok) throw new Error(`HTTP ${'$'}{res.status}`);
    return await res.json();
  } catch (err) {
    console.error("Request failed:", err.message);
    return null;
  }
}
```"""

            lower.contains("sql") || lower.contains("database query") ->
                header + """```sql
SELECT name, COUNT(*) AS total_messages
FROM conversations
JOIN chat_messages ON conversations.id = chat_messages.conversationId
GROUP BY conversations.id
ORDER BY total_messages DESC
LIMIT 10;
```"""

            lower.contains("git") ->
                header + """Essential Git workflow:
```bash
git status
git add .
git commit -m "Describe your change"
git pull --rebase origin main
git push origin main
```"""

            lower.contains("code") || lower.contains("coding") || lower.contains("program") ->
                when (lang) {
                    "ur" -> "میں آف لائن کوٹلن، پائتھن، جاوا اسکرپٹ، HTML/CSS، SQL اور Git میں مدد کر سکتی ہوں۔ بس زبان کا نام لکھیں، جیسے: 'Python example' یا 'Kotlin compose list'۔"
                    "roman_ur" -> "Main offline Kotlin, Python, JavaScript, HTML/CSS, SQL aur Git mein aapki madad kar sakti hoon! Batayein kis language ka code chahiye — jaise 'Kotlin example' ya 'Python function'."
                    else -> "I can share clean offline templates and explanations for Kotlin, Python, JavaScript, HTML/CSS, SQL, and Git! Just name the language or topic (e.g., \"Python function\", \"Kotlin Compose list\", \"SQL query\")."
                }

            else -> null
        }
    }

    fun matchWritingHelp(lower: String, lang: String): String? {
        return when {
            lower.contains("email") || lower.contains("mail") -> when (lang) {
                "ur" -> "یہ رہا پیشہ ورانہ ای میل کا مسودہ:\n\nSubject: ملاقات / اپ ڈیٹ کی درخواست\n\nالسلام علیکم،\nامید ہے آپ خیریت سے ہوں گے۔ میں [موضوع] کے حوالے سے مختصر اپ ڈیٹ دینا چاہتا/چاہتی ہوں۔ براہ کرم اپنی سہولت کے مطابق وقت بتا دیں۔\n\nشکریہ،\n[آپ کا نام]"
                "roman_ur" -> "Ye raha polite email draft:\n\nSubject: Quick Update Regarding [Topic]\n\nAssalam-o-Alaikum [Name],\n\nUmeed hai aap khairiyat se honge. Main [topic] ke silsile mein update share karna chahta/chahti hoon. Agar aapko koi sawal ho ya call schedule karni ho to please batayein.\n\nShukriya & Best regards,\n[Aapka Naam]"
                else -> "Here is a polite, ready-to-edit email draft:\n\nSubject: Follow-up on [Topic]\n\nHi [Name],\n\nI hope you're doing well. I wanted to share a quick update regarding [topic] and check if you have any questions or preferred next steps.\n\nPlease let me know what works best for you.\n\nBest regards,\n[Your Name]"
            }

            lower.contains("leave") || lower.contains("chutti") || lower.contains("application") || lower.contains("darkhwast") -> when (lang) {
                "ur" -> "چھٹی کی درخواست:\n\nبخدمت جناب منیجر/پرنسپل صاحب،\n\nنہایت ادب سے گزارش ہے کہ مجھے [وجہ] کی بنا پر [تاریخ] کو ایک دن کی چھٹی درکار ہے۔ برائے مہربانی رخصت عنایت فرما کر مشکور ہوں۔\n\nآپ کا/کی تابعدار،\n[آپ کا نام]"
                "roman_ur" -> "Chutti ki darkhwast (Leave Application):\n\nSubject: One Day Leave Request\n\nRespectful Sir/Madam,\n\nGuzarish hai ke mujhe [wajah] ki wajah se [date] ko ek din ki chutti darkar hai. Meharbani farma kar leave approve kar dein. Main apna pending kaam wapas aa kar complete kar loon ga/gi.\n\nShukriya,\n[Aapka Naam]"
                else -> "Subject: Request for One-Day Leave\n\nDear [Manager/Principal],\n\nI kindly request one day of leave on [Date] due to [reason]. I will ensure all urgent tasks are handled beforehand and catch up promptly upon my return.\n\nThank you for your understanding.\n\nSincerely,\n[Your Name]"
            }

            lower.contains("poem") || lower.contains("poetry") || lower.contains("shayari") || lower.contains("nazm") -> when (lang) {
                "ur" -> "آپ کے لیے چند سطریں:\n\nستاروں کے آگے جہاں اور بھی ہیں،\nروشنی کے ہر رنگ میں آسماں اور بھی ہیں۔\nحوصلہ رکھو دل میں، ہر قدم نئی راہ ہے،\nاندھیروں کے بعد صبح کی صدا اور بھی ہے۔"
                "roman_ur" -> "Aap ke liye chand pyari lines:\n\nKhamosh raat mein bhi ek ujala hota hai,\nHar mushkil ke peeche ek naya rasta hota hai.\nBas apne khwabon pe bharosa rakho,\nHausla agar saccha ho to manzil zaroor milti hai."
                else -> "Here's a short uplifting verse for you:\n\nThrough quiet nights and violet skies,\nSmall sparks of hope begin to rise.\nOne patient step, one thoughtful start,\nCan turn a dream into your art."
            }

            lower.contains("study plan") || lower.contains("parhai") || lower.contains("timetable") -> when (lang) {
                "roman_ur" -> "Smart 3-Hour Offline Study Plan:\n• 0:00–0:50 — Sabse mushkil topic (deep focus, phone silent)\n• 0:50–1:00 — Pani piyen & stretch karein\n• 1:00–1:45 — Practice questions / notes banayein\n• 1:45–2:00 — Short break\n• 2:00–2:40 — Active recall (book band kar ke khud ko samjhayein)\n• 2:40–3:00 — Kal ki quick revision"
                "ur" -> "آسان 3 گھنٹے کا اسٹڈی پلان:\n• پہلے 50 منٹ: مشکل ترین موضوع (فون سائلنٹ)\n• 10 منٹ: پانی اور ہلکی چہل قدمی\n• 45 منٹ: مشق اور نوٹس\n• 15 منٹ: وقفہ\n• 40 منٹ: کتاب بند کر کے دہرائی\n• 20 منٹ: کل کا خلاصہ"
                else -> "Balanced 3-Hour Study Plan:\n• 0:00–0:50 — Hardest concept (deep focus, notifications off)\n• 0:50–1:00 — Hydrate & stretch\n• 1:00–1:45 — Practice problems or active coding\n• 1:45–2:00 — Short break\n• 2:00–2:40 — Active recall (teach it back in your own words)\n• 2:40–3:00 — Quick summary & tomorrow's goal"
            }

            else -> null
        }
    }

    fun matchTopicExplanation(lower: String, lang: String): String? {
        return when {
            lower.contains("gguf") || lower.contains("llama.cpp") || lower.contains("llama") -> when (lang) {
                "roman_ur" -> "GGUF ek compact binary model format hai jo llama.cpp ke zariye bina internet aapke phone ya computer par AI models chalata hai. Quantized models (jaise Q4_K_M) kam RAM mein tez chalte hain. Settings → Offline AI Model mein aap apni .gguf file import karke header aur RAM safety check kar sakte hain!"
                "ur" -> "GGUF ایک جدید فائل فارمیٹ ہے جسے llama.cpp کے ذریعے بغیر انٹرنیٹ لوکل ڈیوائس پر AI ماڈل چلانے کے لیے استعمال کیا جاتا ہے۔ Settings → Offline AI Model میں جا کر آپ اپنی .gguf فائل کا ہیڈر اور RAM مطابقت چیک کر سکتے ہیں۔"
                else -> "GGUF is a compact binary format used by llama.cpp to run language models locally without internet. Quantized variants (like Q4_K_M) shrink model size so they fit on phones. You can import and inspect any .gguf file's header, architecture, and RAM safety in Settings → Offline AI Model."
            }

            lower.contains("what is ai") || lower.contains("artificial intelligence") || lower.contains("ai kya hai") -> when (lang) {
                "roman_ur" -> "Artificial Intelligence (AI) aisi software technology hai jo insano ki tarah patterns seekhti hai, sawalon ka jawab deti hai, awaaz samajhti hai aur kaam asaan banati hai. Baby AI aapki privacy ka khayal rakhte hue offline-first kaam karti hai."
                "ur" -> "مصنوعی ذہانت (AI) کمپیوٹر سائنس کی وہ شاخ ہے جو سافٹ ویئر کو زبان سمجھنے، سیکھنے، سوالات کے جواب دینے اور مسائل حل کرنے کے قابل بناتی ہے۔"
                else -> "Artificial Intelligence (AI) enables software to recognize patterns, understand language, answer questions, and automate helpful tasks. Offline AI runs directly on your device so your conversations stay private and work without internet."
            }

            lower.contains("ram") && lower.contains("cpu") || lower.contains("cpu kya") || lower.contains("ram kya") -> when (lang) {
                "roman_ur" -> "CPU aapke phone ka dimaagh hai jo calculations aur instructions chalata hai. RAM wo tez temporary table hai jahan active apps aur AI models load hote hain. Storage permanent almaari hai jahan photos, apps aur .gguf files save rehti hain."
                "ur" -> "CPU فون کا دماغ ہے جو حساب اور کام انجام دیتا ہے، جبکہ RAM عارضی تیز میموری ہے جس میں کھلی ہوئی ایپس اور ماڈل لوڈ ہوتے ہیں۔"
                else -> "Think of CPU as the brain that executes instructions, RAM as the fast workspace holding active apps and models, and Storage as the permanent cabinet where your files and chats live."
            }

            lower.contains("photosynthesis") -> when (lang) {
                "roman_ur" -> "Photosynthesis wo process hai jis se pauday suraj ki roshni, pani (H₂O), aur carbon dioxide (CO₂) istemal karke apna khana (glucose) banate hain aur oxygen (O₂) chorte hain."
                else -> "Photosynthesis is how green plants convert sunlight, water (H₂O), and carbon dioxide (CO₂) into glucose (energy) and release oxygen (O₂) as a byproduct."
            }

            lower.contains("gravity") ->
                "Gravity is the natural force that pulls objects with mass toward each other. Earth's gravity (~9.8 m/s²) keeps us grounded and keeps the Moon in orbit."

            lower.contains("black hole") ->
                "A black hole is a region in space where gravity is so intense that nothing—not even light—can escape once it crosses the event horizon."

            lower.contains("api") && (lower.contains("what is") || lower.contains("kya")) ->
                "An API (Application Programming Interface) is a structured bridge that lets two software programs talk to each other—like a waiter taking your order to the kitchen and bringing back the meal."

            lower.contains("network") && (lower.contains("fix") || lower.contains("repair") || lower.contains("theek")) -> when (lang) {
                "roman_ur" -> "Main software se mobile network hardware ya carrier tower ki kharabi repair nahi kar sakti, lekin aap Airplane Mode 10 seconds ke liye on/off karein, SIM signal check karein, ya Tools → Network Settings khol sakte hain."
                "ur" -> "میں سافٹ ویئر کے ذریعے موبائل نیٹ ورک کے ہارڈویئر یا سگنل کے مسائل خودکار طور پر ٹھیک نہیں کر سکتی۔ آپ ایئر پلین موڈ آن/آف کر کے دیکھ سکتے ہیں یا فون کی سیٹنگز کھول سکتے ہیں۔"
                else -> "I can't repair carrier signal or mobile network hardware issues through software. As basic checks, you can toggle Airplane Mode for 10 seconds, verify mobile data/SIM status, or open Settings → Network from the Tools tab."
            }

            else -> null
        }
    }
}
