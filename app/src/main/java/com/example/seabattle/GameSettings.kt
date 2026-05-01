package com.example.seabattle

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/*Этапы передачи объекта через Intent / Bundle:
Создаёшь data class.
Добавляешь : Parcelable.
Ставишь аннотацию @Parcelize.
Создаёшь объект, например settings.
Создаёшь Intent.
Кладёшь объект в Intent через putExtra.
Запускаешь другую Activity через startActivity.
Android внутри упаковывает объект в Parcel.
В другой Activity достаёшь объект через getParcelableExtra.
Android внутри использует CREATOR.
CREATOR читает данные из Parcel.
Android собирает обратно объект.
Ты получаешь готовый settings и используешь его.

 */
enum class Difficulty {
    EASY,
    MEDIUM,
    HARD
}

enum class GameMode {
    CLASSIC,
    VS_AI,
    TRAINING
}
enum class FieldSize(val size:Int) {
    EIGHT(8),
    TEN(10)
}
@Parcelize // помогает избежать: Распаковку. Это когда Android берёт упакованные данные из Parcel и через CREATOR собирает обратно объект.
data class GameSettings(
    val difficulty: Difficulty,
    val gameMode: GameMode,
    val fieldSize: FieldSize
): Parcelable // Parcelable значит: объект умеет упаковываться для Android.

//используется для передачи данных между компонентами приложения
//Для Android это означает: объект GameSettings можно упаковать и передать через Intent / Bundle.
/*
1. Мы хотим положить в Intent эти данные, но без Parcel этого не сделать
 потому что андроид не может просто так передать этот объект.
 Ты даёшь мне GameSettings.
А я не знаю, как его записать внутрь Intent.
Что сначала писать? String? Int? Boolean?
Как потом обратно собрать объект?

2. Поэтому ему нужно объяснить: “Меня можно упаковывать и распаковывать.”

Parcelable — это как договор с Android.

Parcel — это такая внутренняя Android-коробка для передачи данных.
Примерно:
GameSettings("Hard", 5, true)
        ↓ упаковали
Parcel: ["Hard", 5, 1]
        ↓ передали
GameSettings("Hard", 5, true)

3 . @Parcelize - Сделай код упаковки и распаковки за меня.

1. Записать объект в Parcel.
2. Прочитать объект из Parcel обратно.

 */
