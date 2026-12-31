package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object StarterCurriculum {
    val sampleLibraryItems: List<LibraryItem> = listOf(
        LibraryItem(
            id = "starter_bio_cell_f2",
            title = "Cell Structure & Function (Plant vs Animal)",
            description = "Core Form 2 Biology notes covering organelles, microscopy, and differences between plant and animal cells.",
            subject = "Biology",
            topic = "Cell Structure",
            formLevel = "Form 2",
            language = "BOTH",
            contentType = "NOTES",
            accessTier = "FREE",
            authorName = "EduServe Editorial",
            sourceAttribution = "Original EduServe AI Starter Curriculum (TIE-aligned)",
            bodyContent = """
                ## 1. What is a Cell? / Seli ni Nini?
                A cell is the basic structural and functional unit of all living organisms. (Seli ni msingi wa umbo na utendaji kazi wa viumbe hai wote.)

                ## 2. Main Organelles
                - **Nucleus (Kiini):** Controls cell activities and stores DNA.
                - **Cytoplasm (Saitoplazimu):** Jelly-like fluid where chemical reactions occur.
                - **Cell Membrane (Utando wa seli):** Controls what enters and leaves the cell.
                - **Mitochondria:** Powerhouse of the cell — releases energy through respiration.
                - **Chloroplast (Plant cells only):** Contains chlorophyll for photosynthesis.
                - **Cell Wall (Plant cells only):** Rigid cellulose wall providing support and shape.
                - **Large Central Vacuole (Plant cells only):** Stores water and helps keep the plant turgid.

                ## 3. Quick Exam Tip
                In NECTA Form 2 questions, remember: animal cells lack a cell wall, chloroplasts, and a large central vacuole.
            """.trimIndent()
        ),
        LibraryItem(
            id = "starter_math_quad_f4",
            title = "Quadratic Equations & Formula Mastery",
            description = "Muhtasari wa hatua kwa hatua wa kutatua milinganyo ya quadratic kwa kutumia factorization na formula.",
            subject = "Mathematics",
            topic = "Quadratic Equations",
            formLevel = "Form 4",
            language = "BOTH",
            contentType = "SUMMARY",
            accessTier = "FREE",
            authorName = "EduServe Editorial",
            sourceAttribution = "Original EduServe AI Starter Curriculum",
            bodyContent = """
                Standard form: ax² + bx + c = 0 (where a ≠ 0)

                ### Method 1: Factorization
                Example: Solve x² - 5x + 6 = 0
                Find two numbers that multiply to +6 and add to -5: (-2 and -3).
                (x - 2)(x - 3) = 0 -> x = 2 or x = 3.

                ### Method 2: Quadratic Formula
                x = (-b ± √(b² - 4ac)) / 2a

                ### Discriminant (Δ = b² - 4ac)
                - Δ > 0: Two distinct real roots
                - Δ = 0: One repeated real root
                - Δ < 0: No real roots
            """.trimIndent()
        ),
        LibraryItem(
            id = "starter_kisw_ushairi_f3",
            title = "Misingi ya Ushairi na Tamathali za Semi",
            description = "Maelezo ya Kiswahili kuhusu muundo wa shairi, vina, mizani, na tamathali za semi kwa wanafunzi wa Kidato cha 3 na 4.",
            subject = "Kiswahili",
            topic = "Ushairi",
            formLevel = "Form 3",
            language = "SW",
            contentType = "NOTES",
            accessTier = "FREE",
            authorName = "EduServe Editorial",
            sourceAttribution = "Maudhui Asili ya EduServe AI",
            bodyContent = """
                ## Muundo wa Shairi la Kimapokeo
                - **Ubeti:** Kifungu kimoja cha shairi.
                - **Mshororo:** Mstari mmoja katika ubeti.
                - **Vina:** Silabi zinazofanana mwishoni au katikati ya mishororo.
                - **Mizani:** Idadi ya silabi katika mshororo mmoja (mfano 8 + 8 = 16).
                - **Kibwagizo:** Mshororo wa mwisho unaojirudia kila ubeti.

                ## Tamathali za Semi Muhimu
                1. **Tashibiha:** Kulinganisha vitu viwili kwa maneno *kama, mithili ya*.
                2. **Sitiari:** Kulinganisha moja kwa moja bila maneno ya ulinganishi.
                3. **Tashihisi:** Kukipa kitu kisicho na uhai sifa za binadamu.
            """.trimIndent()
        ),
        LibraryItem(
            id = "starter_phys_ohms_f3",
            title = "Current Electricity & Ohm's Law Deep Dive",
            description = "Premium revision pack covering V = IR, series/parallel circuits, resistance factors, and worked CSEE-style calculations.",
            subject = "Physics",
            topic = "Current Electricity",
            formLevel = "Form 3",
            language = "EN",
            contentType = "TEXTBOOK",
            accessTier = "PREMIUM",
            authorName = "EduServe Editorial",
            sourceAttribution = "Original EduServe AI Editorial Pack",
            bodyContent = """
                ## Ohm's Law
                At constant temperature, current (I) through a metallic conductor is directly proportional to potential difference (V): V = I × R.

                ## Resistors in Series vs Parallel
                - **Series:** R_total = R₁ + R₂ + R₃ (same current flows through each resistor).
                - **Parallel:** 1/R_total = 1/R₁ + 1/R₂ (same voltage across each branch).

                ## Worked Example
                A 12V battery connects to a 4Ω and 8Ω resistor in series.
                R_total = 4 + 8 = 12Ω. Current I = V/R = 12/12 = 1A.
            """.trimIndent()
        )
    )

    val sampleExams: List<ExamItem> = listOf(
        ExamItem(
            id = "starter_exam_bio_f2",
            title = "Biology Form 2 — Cell & Classification Practice",
            subject = "Biology",
            formLevel = "Form 2",
            language = "EN",
            durationMinutes = 10L,
            accessTier = "FREE",
            status = "PUBLISHED",
            questionsJson = JSONArray().apply {
                put(JSONObject().apply {
                    put("prompt", "Which organelle is known as the powerhouse of the cell?")
                    put("options", JSONArray(listOf("Ribosome", "Mitochondria", "Nucleus", "Vacuole")))
                    put("correctIndex", 1)
                    put("topic", "Cell Structure")
                    put("explanation", "Mitochondria release ATP energy during aerobic respiration.")
                })
                put(JSONObject().apply {
                    put("prompt", "Which structure is found in plant cells but NOT in animal cells?")
                    put("options", JSONArray(listOf("Cell membrane", "Cytoplasm", "Cell wall", "Nucleus")))
                    put("correctIndex", 2)
                    put("topic", "Plant vs Animal Cells")
                    put("explanation", "Plant cells have a rigid cellulose cell wall for structural support.")
                })
                put(JSONObject().apply {
                    put("prompt", "What is the main function of chloroplasts?")
                    put("options", JSONArray(listOf("Photosynthesis", "Digestion", "Excretion", "Cell division")))
                    put("correctIndex", 0)
                    put("topic", "Photosynthesis")
                    put("explanation", "Chloroplasts contain chlorophyll that traps sunlight for photosynthesis.")
                })
            }.toString()
        ),
        ExamItem(
            id = "starter_exam_math_f4",
            title = "Mathematics Form 4 — Quadratic Equations Quiz",
            subject = "Mathematics",
            formLevel = "Form 4",
            language = "EN",
            durationMinutes = 12L,
            accessTier = "FREE",
            status = "PUBLISHED",
            questionsJson = JSONArray().apply {
                put(JSONObject().apply {
                    put("prompt", "Solve x² - 5x + 6 = 0")
                    put("options", JSONArray(listOf("x = 2 or 3", "x = -2 or -3", "x = 1 or 6", "x = 0 or 5")))
                    put("correctIndex", 0)
                    put("topic", "Factorization")
                    put("explanation", "(x - 2)(x - 3) = 0 gives x = 2 or x = 3.")
                })
                put(JSONObject().apply {
                    put("prompt", "If the discriminant b² - 4ac = 0, how many distinct real roots exist?")
                    put("options", JSONArray(listOf("Zero", "One repeated root", "Two distinct roots", "Infinite")))
                    put("correctIndex", 1)
                    put("topic", "Quadratic Formula")
                    put("explanation", "A zero discriminant yields one repeated real root x = -b/2a.")
                })
            }.toString()
        )
    )

    val sampleAnnouncements: List<AnnouncementItem> = listOf(
        AnnouncementItem(
            id = "starter_ann_necta_info",
            title = "Official NECTA Exam Info Portal Reminder",
            summary = "EduServe AI does NOT invent or simulate official exam results. For verified national results (CSEE, FTNA, ACSEE), always confirm directly on the official NECTA portal.",
            category = "OFFICIAL_RESULT_LINK",
            sourceLabel = "Official External Link — NECTA",
            externalUrl = "https://www.necta.go.tz",
            targetAudience = "ALL",
            status = "PUBLISHED"
        ),
        AnnouncementItem(
            id = "starter_ann_hybrid",
            title = "Hybrid Online & Offline Learning Guide",
            summary = "Download notes inside Digital Library to read without internet in Offline Centre. AI Tutor, AI Special, and cloud sync require an active internet connection.",
            category = "EDUCATION_NEWS",
            sourceLabel = "EduServe AI Editorial",
            targetAudience = "ALL",
            status = "PUBLISHED"
        )
    )

    fun parseQuestions(json: String): List<ExamQuestion> = try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            ExamQuestion(
                prompt = obj.optString("prompt"),
                options = (0 until optsArr.length()).map { optsArr.getString(it) },
                correctIndex = obj.optInt("correctIndex", 0),
                explanation = obj.optString("explanation"),
                topic = obj.optString("topic", "General"),
                shortAnswerHint = obj.optString("shortAnswerHint")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
