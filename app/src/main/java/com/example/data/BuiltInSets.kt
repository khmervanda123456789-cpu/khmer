package com.example.data

import com.example.R

object BuiltInSets {
    private val set1Graphs: List<ExamQuestion> = listOf(
        graphQuestion(
            id = "b1_1",
            title = "2025년 수출 품목",
            items = listOf(
                GraphItem("영화", 150),
                GraphItem("자동차", 131),
                GraphItem("반도체", 117),
                GraphItem("석유제품", 180)
            ),
            unit = "억 달러",
            maxValue = 200,
            vocab = "영화 ភាពយន្ត, 자동차 រថយន្ត, 반도체 បន្ទះឈីប, 석유제품 ផលិតផលប្រេង",
            options = listOf(
                "수출을 가장 많이 한 것은 석유제품입니다.",
                "영화가 가장 적게 팔린 수출품입니다.",
                "반도체를 영화보다 많이 수출했습니다.",
                "자동차가 두 번째로 많이 팔린 수출품입니다."
            ),
            explanation = "ផលិតផលប្រេងនាំចេញច្រើនជាងគេ។"
        ),
        graphQuestion(
            id = "b1_2",
            title = "좋아하는 과일",
            items = listOf(
                GraphItem("사과", 40),
                GraphItem("바나나", 25),
                GraphItem("포도", 10),
                GraphItem("수박", 60)
            ),
            unit = "명",
            maxValue = 80,
            vocab = "사과 ប៉ោម, 바나나 ចេក, 포도 ទំពាំងបាយជូរ, 수박 ឪឡឹក",
            options = listOf(
                "수박을 좋아하는 사람이 가장 많습니다.",
                "사과를 좋아하는 사람이 가장 적습니다.",
                "바나나가 사과보다 인기가 많습니다.",
                "포도가 두 번째로 인기가 많습니다."
            ),
            explanation = "អ្នកចូលចិត្តឪឡឹកមានច្រើនជាងគេ។"
        ),
        graphQuestion(
            id = "b1_3",
            title = "출근 방법",
            items = listOf(
                GraphItem("버스", 90),
                GraphItem("지하철", 70),
                GraphItem("자전거", 20),
                GraphItem("걷기", 40)
            ),
            unit = "명",
            maxValue = 100,
            vocab = "버스 ឡានក្រុង, 지하철 រថភ្លើងក្រោមដី, 자전거 កង់, 걷기 ដើរ",
            options = listOf(
                "자전거를 이용하는 사람이 가장 적습니다.",
                "지하철을 가장 많이 이용합니다.",
                "걷는 사람이 지하철을 타는 사람보다 많습니다.",
                "버스를 이용하는 사람은 70명입니다."
            ),
            explanation = "អ្នកជិះកង់មានតិចជាងគេ។"
        ),
        graphQuestion(
            id = "b1_4",
            title = "공장별 직원 수",
            items = listOf(
                GraphItem("가 공장", 100),
                GraphItem("나 공장", 50),
                GraphItem("다 공장", 30),
                GraphItem("라 공장", 80)
            ),
            unit = "명",
            maxValue = 120,
            vocab = "공장 រោងចក្រ",
            options = listOf(
                "나 공장의 직원은 가 공장의 절반입니다.",
                "다 공장의 직원이 가장 많습니다.",
                "라 공장은 가 공장보다 직원이 많습니다.",
                "나 공장의 직원이 가장 적습니다."
            ),
            explanation = "បុគ្គលិករោងចក្រ 나 ស្មើពាក់កណ្ដាលរោងចក្រ 가។"
        ),
        graphQuestion(
            id = "b1_5",
            title = "한국에 온 이유",
            items = listOf(
                GraphItem("취업", 60),
                GraphItem("유학", 20),
                GraphItem("여행", 15),
                GraphItem("결혼", 5)
            ),
            unit = "%",
            maxValue = 80,
            vocab = "취업 ការងារ, 유학 សិក្សា, 여행 ទេសចរណ៍, 결혼 រៀបការ",
            options = listOf(
                "취업 때문에 온 사람이 절반이 넘습니다.",
                "유학 때문에 온 사람이 가장 적습니다.",
                "여행이 유학보다 많습니다.",
                "결혼이 두 번째로 많습니다."
            ),
            explanation = "អ្នកមកដើម្បីការងារ លើសពាក់កណ្ដាល។"
        ),
        graphQuestion(
            id = "b1_6",
            title = "월별 자동차 생산량",
            items = listOf(
                GraphItem("1월", 100),
                GraphItem("2월", 150),
                GraphItem("3월", 200),
                GraphItem("4월", 250)
            ),
            unit = "대",
            maxValue = 300,
            vocab = "월 ខែ",
            options = listOf(
                "생산량이 계속 늘었습니다.",
                "생산량이 계속 줄었습니다.",
                "3월에 가장 많이 생산했습니다.",
                "1월과 2월의 생산량이 같습니다."
            ),
            explanation = "ផលិតកម្មបានកើនឡើងជាបន្តបន្ទាប់។"
        ),
        graphQuestion(
            id = "b1_7",
            title = "작업장 사고 원인",
            items = listOf(
                GraphItem("넘어짐", 45),
                GraphItem("끼임", 30),
                GraphItem("화재", 10),
                GraphItem("감전", 15)
            ),
            unit = "%",
            maxValue = 50,
            vocab = "넘어짐 ដួល, 끼임 គៀប, 화재 អគ្គិភ័យ, 감전 ឆក់ខ្សែភ្លើង",
            options = listOf(
                "넘어지는 사고가 가장 많습니다.",
                "감전 사고가 가장 적습니다.",
                "화재가 끼임보다 많습니다.",
                "끼임 사고가 절반이 넘습니다."
            ),
            explanation = "គ្រោះថ្នាក់ដួលមានច្រើនជាងគេ។"
        ),
        graphQuestion(
            id = "b1_8",
            title = "좋아하는 계절",
            items = listOf(
                GraphItem("봄", 30),
                GraphItem("여름", 15),
                GraphItem("가을", 45),
                GraphItem("겨울", 10)
            ),
            unit = "명",
            maxValue = 50,
            vocab = "봄 រដូវផ្ការីក, 여름 ក្តៅ, 가을 ស្លឹកឈើជ្រុះ, 겨울 រងា",
            options = listOf(
                "겨울을 좋아하는 사람이 가장 적습니다.",
                "여름을 좋아하는 사람이 가장 많습니다.",
                "봄이 가을보다 인기가 많습니다.",
                "가을이 두 번째로 인기가 많습니다."
            ),
            explanation = "អ្នកចូលចិត្តរដូវរងាមានតិចជាងគេ។"
        ),
        graphQuestion(
            id = "b1_9",
            title = "주말 활동",
            items = listOf(
                GraphItem("운동", 20),
                GraphItem("영화", 30),
                GraphItem("청소", 10),
                GraphItem("잠", 40)
            ),
            unit = "명",
            maxValue = 50,
            vocab = "운동 ហាត់ប្រាណ, 영화 មើលកុន, 청소 សម្អាត, 잠 គេង",
            options = listOf(
                "영화를 보는 사람이 두 번째로 많습니다.",
                "운동하는 사람이 가장 많습니다.",
                "청소하는 사람이 운동하는 사람보다 많습니다.",
                "잠을 자는 사람이 가장 적습니다."
            ),
            explanation = "អ្នកមើលកុនមានច្រើនលំដាប់ទី២។"
        ),
        graphQuestion(
            id = "b1_10",
            title = "휴대전화 판매량",
            items = listOf(
                GraphItem("가 회사", 200),
                GraphItem("나 회사", 100),
                GraphItem("다 회사", 50),
                GraphItem("라 회사", 150)
            ),
            unit = "만 대",
            maxValue = 250,
            vocab = "회사 ក្រុមហ៊ុន",
            options = listOf(
                "가 회사는 나 회사의 두 배를 팔았습니다.",
                "다 회사가 가장 많이 팔았습니다.",
                "라 회사는 가 회사보다 많이 팔았습니다.",
                "나 회사가 가장 적게 팔았습니다."
            ),
            explanation = "ក្រុមហ៊ុន 가 លក់បានពីរដងនៃក្រុមហ៊ុន 나។"
        )
    )

    private val set2Pictures: List<ExamQuestion> = listOf(
        pictureWordQuestion("b2_1", "🧻", "휴지|수건|필통|비누", "휴지 = ក្រដាសអនាម័យ"),
        pictureWordQuestion("b2_2", "🧼", "비누|치약|수건|휴지", "비누 = សាប៊ូ"),
        pictureWordQuestion("b2_3", "✂️", "가위|칼|자|풀", "가위 = កន្ត្រៃ"),
        pictureWordQuestion("b2_4", "☂️", "우산|모자|가방|장갑", "우산 = ឆ័ត្រ"),
        pictureWordQuestion("b2_5", "🔨", "망치|톱|못|삽", "망치 = ញញួរ"),
        pictureWordQuestion("b2_6", "🧤", "장갑|양말|신발|안경", "장갑 = ស្រោមដៃ"),
        pictureWordQuestion("b2_7", "🧯", "소화기|청소기|세탁기|선풍기", "소화기 = ប្រដាប់ពន្លត់អគ្គិភ័យ"),
        pictureWordQuestion("b2_8", "🛏️", "침대|책상|의자|옷장", "침대 = គ្រែ"),
        pictureWordQuestion("b2_9", "🪥", "칫솔|빗|숟가락|젓가락", "칫솔 = ច្រាសដុសធ្មេញ"),
        pictureWordQuestion("b2_10", "🧹", "청소를 합니다.|빨래를 합니다.|요리를 합니다.|운동을 합니다.", "청소를 합니다 = សម្អាត (បោសផ្ទះ)")
    )

    private val set3Sentences: List<ExamQuestion> = listOf(
        ExamQuestion(
            id = "b3_1",
            setNumber = 3,
            promptKo = "다음 그림을 보고 맞는 문장을 고르십시오.",
            translationKm = "មើលរូបភាព ហើយជ្រើសរើសប្រយោគដែលត្រឹមត្រូវ។",
            answerExplanationKm = "កំពុងវាស់ឈើ",
            options = listOf(
                "목재를 재고 있습니다.",
                "철근을 재고 있습니다.",
                "철근을 자르고 있습니다.",
                "목재를 자르고 있습니다."
            ),
            media = QuestionMedia.DrawableImage(R.drawable.img_q3_wood)
        ),
        pictureSentenceQuestion("b3_2", "🧑‍🍳", "요리를 하고 있습니다.|청소를 하고 있습니다.|빨래를 하고 있습니다.|운전을 하고 있습니다.", "កំពុងធ្វើម្ហូប"),
        pictureSentenceQuestion("b3_3", "🧑‍🏭", "용접을 하고 있습니다.|요리를 하고 있습니다.|수영을 하고 있습니다.|잠을 자고 있습니다.", "កំពុងផ្សារដែក"),
        pictureSentenceQuestion("b3_4", "🧑‍🌾", "농사를 짓고 있습니다.|낚시를 하고 있습니다.|용접을 하고 있습니다.|그림을 그리고 있습니다.", "កំពុងធ្វើកសិកម្ម"),
        pictureSentenceQuestion("b3_5", "🧑‍🎨", "그림을 그리고 있습니다.|사진을 찍고 있습니다.|노래를 부르고 있습니다.|편지를 쓰고 있습니다.", "កំពុងគូររូប"),
        pictureSentenceQuestion("b3_6", "🚴", "자전거를 타고 있습니다.|버스를 타고 있습니다.|걸어가고 있습니다.|운전을 하고 있습니다.", "កំពុងជិះកង់"),
        pictureSentenceQuestion("b3_7", "🏊", "수영을 하고 있습니다.|등산을 하고 있습니다.|축구를 하고 있습니다.|요리를 하고 있습니다.", "កំពុងហែលទឹក"),
        pictureSentenceQuestion("b3_8", "🏃", "달리고 있습니다.|앉아 있습니다.|누워 있습니다.|자고 있습니다.", "កំពុងរត់"),
        pictureSentenceQuestion("b3_9", "🛌", "잠을 자고 있습니다.|밥을 먹고 있습니다.|일을 하고 있습니다.|운동을 하고 있습니다.", "កំពុងគេង"),
        pictureSentenceQuestion("b3_10", "📖", "책을 읽고 있습니다.|전화를 하고 있습니다.|텔레비전을 보고 있습니다.|음악을 듣고 있습니다.", "កំពុងអានសៀវភៅ")
    )

    fun getBuiltInSet(setNumber: Int): List<ExamQuestion> = when (setNumber) {
        1 -> set1Graphs
        2 -> set2Pictures
        3 -> set3Sentences
        else -> emptyList()
    }

    private fun graphQuestion(
        id: String,
        title: String,
        items: List<GraphItem>,
        unit: String,
        maxValue: Int,
        vocab: String,
        options: List<String>,
        explanation: String
    ) = ExamQuestion(
        id = id,
        setNumber = 1,
        promptKo = "다음 그래프에 대한 설명으로 맞는 것은 무엇입니까?",
        translationKm = "តើការពន្យល់អំពីក្រាបខាងក្រោមមួយណាត្រឹមត្រូវ?\n$vocab",
        answerExplanationKm = explanation,
        options = options,
        media = QuestionMedia.BarGraph(GraphData(title, items, unit, maxValue))
    )

    private fun pictureWordQuestion(
        id: String,
        emoji: String,
        optionsPipe: String,
        explanation: String
    ) = ExamQuestion(
        id = id,
        setNumber = 2,
        promptKo = "다음 그림을 보고 맞는 단어나 문장을 고르십시오.",
        translationKm = "មើលរូបភាព ហើយជ្រើសរើសពាក្យ ឬប្រយោគដែលត្រឹមត្រូវ។",
        answerExplanationKm = explanation,
        options = optionsPipe.split("|"),
        media = QuestionMedia.Emoji(emoji)
    )

    private fun pictureSentenceQuestion(
        id: String,
        emoji: String,
        optionsPipe: String,
        explanation: String
    ) = ExamQuestion(
        id = id,
        setNumber = 3,
        promptKo = "다음 그림을 보고 맞는 문장을 고르십시오.",
        translationKm = "មើលរូបភាព ហើយជ្រើសរើសប្រយោគដែលត្រឹមត្រូវ។",
        answerExplanationKm = explanation,
        options = optionsPipe.split("|"),
        media = QuestionMedia.Emoji(emoji)
    )
}
