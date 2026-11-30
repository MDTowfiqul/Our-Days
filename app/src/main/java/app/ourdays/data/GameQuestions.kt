package app.ourdays.data

/**
 * Native question data for the Fun games, ported from docs/games/ (read-only source).
 * Would You Rather: docs/games/would-you-rather/questions.json (7 genres x 10).
 * (Many WYR questions are English-only in the source; bn falls back to en, as the web page does.)
 * Quiz: docs/games/quiz/questions.json (20, played in file order, 10 rounds).
 * Never Have I Ever: docs/games/never-have-i-ever/index.html PROMPTS (20, English only).
 * This or That: docs/games/this-or-that/index.html PAIRS (20, English only).
 * No Bengali was invented: NHIE / This-or-That have no Bengali source, so they
 * play in English (the web pages do the same: BN falls back to EN).
 */

data class WyrQuestion(val enA: String, val enB: String, val bnA: String, val bnB: String)

data class WyrGenre(val id: String, val icon: String, val nameEn: String, val questions: List<WyrQuestion>)

data class QuizQuestion(val enQ: String, val enOptions: List<String>, val bnQ: String, val bnOptions: List<String>)

object GameQuestions {
    val wyrGenres: List<WyrGenre> = listOf(
        WyrGenre("love", "💖", "Love & romance", listOf(
            WyrQuestion("Cook every meal together", "Have someone cook for you both", "প্রতিটি খাবার একসাথে রান্না করা", "কেউ তোমাদের দুজনের জন্য রান্না করে দেবে"),
            WyrQuestion("Watch the sunrise", "Watch the sunset", "সূর্যোদয় দেখা", "সূর্যাস্ত দেখা"),
            WyrQuestion("Always know the truth", "Always be happy", "সবসময় সত্য জানা", "সবসময় সুখী থাকা"),
            WyrQuestion("Watch a movie at home", "Watch a movie in the cinema", "বাড়িতে সিনেমা দেখা", "সিনেমা হলে সিনেমা দেখা"),
            WyrQuestion("Get a love letter every week", "Get a surprise date every month", "Get a love letter every week", "Get a surprise date every month"),
            WyrQuestion("Slow dance in the kitchen", "Watch the stars together all night", "Slow dance in the kitchen", "Watch the stars together all night"),
            WyrQuestion("Relive our first date", "Skip ahead to our 50th anniversary", "Relive our first date", "Skip ahead to our 50th anniversary"),
            WyrQuestion("Know what I thought when we first met", "Know what I think about you today", "Know what I thought when we first met", "Know what I think about you today"),
            WyrQuestion("Wake up to breakfast in bed every morning", "Come home to dinner already cooked every evening", "Wake up to breakfast in bed every morning", "Come home to dinner already cooked every evening"),
            WyrQuestion("Always make up before bed", "Always kiss goodbye, even mid-argument", "Always make up before bed", "Always kiss goodbye, even mid-argument"),
        )),
        WyrGenre("funny", "😂", "Funny & silly", listOf(
            WyrQuestion("Live without music", "Live without movies", "গান ছাড়া বাঁচা", "সিনেমা ছাড়া বাঁচা"),
            WyrQuestion("Know every joke", "Know every story", "সব রসিকতা জানা", "সব গল্প জানা"),
            WyrQuestion("Sing in front of everyone", "Dance in front of everyone", "সবার সামনে গান গাওয়া", "সবার সামনে নাচা"),
            WyrQuestion("Have a narrator describe your whole day", "Have to sing every sentence you say", "Have a narrator describe your whole day", "Have to sing every sentence you say"),
            WyrQuestion("Share one small blanket forever", "Share one flat pillow forever", "Share one small blanket forever", "Share one flat pillow forever"),
            WyrQuestion("Dance every time a song starts", "Sing along to every song you hear", "Dance every time a song starts", "Sing along to every song you hear"),
            WyrQuestion("Be followed everywhere by dramatic movie music", "Be followed everywhere by a laugh track", "Be followed everywhere by dramatic movie music", "Be followed everywhere by a laugh track"),
            WyrQuestion("Swap wardrobes with me for a week", "Swap playlists with me for a year", "Swap wardrobes with me for a week", "Swap playlists with me for a year"),
            WyrQuestion("Have hiccups on every date", "Sneeze every time I say your name", "Have hiccups on every date", "Sneeze every time I say your name"),
            WyrQuestion("Win a prize for terrible jokes", "Win a prize for terrible dancing", "Win a prize for terrible jokes", "Win a prize for terrible dancing"),
        )),
        WyrGenre("food", "🍜", "Food", listOf(
            WyrQuestion("Eat only sweet food", "Eat only spicy food", "শুধু মিষ্টি খাবার খাওয়া", "শুধু ঝাল খাবার খাওয়া"),
            WyrQuestion("Eat breakfast for dinner", "Eat dinner for breakfast", "রাতে নাশতা খাওয়া", "সকালে রাতের খাবার খাওয়া"),
            WyrQuestion("Always have good weather", "Always have good food", "সবসময় ভালো আবহাওয়া থাকা", "সবসময় ভালো খাবার থাকা"),
            WyrQuestion("Have unlimited tea", "Have unlimited mangoes", "অসীম চা থাকা", "অসীম আম থাকা"),
            WyrQuestion("Give up coffee forever", "Give up dessert forever", "Give up coffee forever", "Give up dessert forever"),
            WyrQuestion("Cook a new recipe together every week", "Perfect one signature dish together", "Cook a new recipe together every week", "Perfect one signature dish together"),
            WyrQuestion("Eat at a food festival every weekend", "Have a picnic somewhere new every weekend", "Eat at a food festival every weekend", "Have a picnic somewhere new every weekend"),
            WyrQuestion("Always eat food that is too spicy", "Always eat food that is too bland", "Always eat food that is too spicy", "Always eat food that is too bland"),
            WyrQuestion("Have unlimited biryani", "Have unlimited ice cream", "Have unlimited biryani", "Have unlimited ice cream"),
            WyrQuestion("Try every dish on the menu", "Order your favourite dish every time", "Try every dish on the menu", "Order your favourite dish every time"),
        )),
        WyrGenre("travel", "✈️", "Travel & adventure", listOf(
            WyrQuestion("Travel the world for free", "Eat at the best restaurants for free", "বিনা খরচে সারা বিশ্ব ঘোরা", "সেরা রেস্তোরাঁগুলোতে ফ্রি খাওয়া"),
            WyrQuestion("Have a beach house", "Have a mountain cabin", "সমুদ্রের পাশে বাড়ি থাকা", "পাহাড়ে কাঠের বাড়ি থাকা"),
            WyrQuestion("Have a picnic in the rain", "Have a picnic in the snow", "বৃষ্টিতে পিকনিক করা", "তুষারে পিকনিক করা"),
            WyrQuestion("Travel by train", "Travel by boat", "ট্রেনে ভ্রমণ করা", "নৌকায় ভ্রমণ করা"),
            WyrQuestion("Live on an island", "Live in a forest", "দ্বীপে থাকা", "জঙ্গলে থাকা"),
            WyrQuestion("Have a treehouse", "Have a boat", "গাছবাড়ি থাকা", "নৌকা থাকা"),
            WyrQuestion("Spend a day at the beach", "Spend a day in the hills", "সমুদ্র সৈকতে একদিন কাটানো", "পাহাড়ে একদিন কাটানো"),
            WyrQuestion("Travel somewhere new every year", "Return to your favourite place every year", "Travel somewhere new every year", "Return to your favourite place every year"),
            WyrQuestion("Explore one place slowly", "See five famous sights in one day", "Explore one place slowly", "See five famous sights in one day"),
            WyrQuestion("Travel with just one backpack", "Travel with every comfort packed", "Travel with just one backpack", "Travel with every comfort packed"),
        )),
        WyrGenre("superpowers", "✨", "Superpowers & fantasy", listOf(
            WyrQuestion("Read minds", "See the future", "মন পড়তে পারা", "ভবিষ্যৎ দেখতে পারা"),
            WyrQuestion("Never need sleep", "Never need to eat", "কখনো ঘুমের দরকার না হওয়া", "কখনো খাওয়ার দরকার না হওয়া"),
            WyrQuestion("Speak every language", "Play every instrument", "সব ভাষা বলতে পারা", "সব বাদ্যযন্ত্র বাজাতে পারা"),
            WyrQuestion("Time travel to the past", "Time travel to the future", "অতীতে সময় ভ্রমণ করা", "ভবিষ্যতে সময় ভ্রমণ করা"),
            WyrQuestion("Fly like a bird", "Swim like a fish", "পাখির মতো উড়তে পারা", "মাছের মতো সাঁতার কাটা"),
            WyrQuestion("Have a magic carpet", "Have a magic lamp", "জাদুর কার্পেট থাকা", "জাদুর প্রদীপ থাকা"),
            WyrQuestion("Have a robot helper", "Have a flying car", "রোবট সহকারী থাকা", "উড়ন্ত গাড়ি থাকা"),
            WyrQuestion("Live 100 years in the past", "Live 100 years in the future", "১০০ বছর অতীতে বাঁচা", "১০০ বছর ভবিষ্যতে বাঁচা"),
            WyrQuestion("Be able to teleport", "Be able to turn invisible", "টেলিপোর্ট করতে পারা", "অদৃশ্য হতে পারা"),
            WyrQuestion("Stop time for one hour a day", "Rewind your day by one hour", "Stop time for one hour a day", "Rewind your day by one hour"),
        )),
        WyrGenre("money", "💰", "Money & fame", listOf(
            WyrQuestion("Be famous", "Be rich", "বিখ্যাত হওয়া", "ধনী হওয়া"),
            WyrQuestion("Have dinner with a king", "Have dinner with a scientist", "রাজার সাথে রাতের খাবার খাওয়া", "বিজ্ঞানীর সাথে রাতের খাবার খাওয়া"),
            WyrQuestion("Be the funniest person", "Be the smartest person", "সবচেয়ে মজার মানুষ হওয়া", "সবচেয়ে বুদ্ধিমান মানুষ হওয়া"),
            WyrQuestion("Have more time", "Have more money", "Have more time", "Have more money"),
            WyrQuestion("Be famous for something kind", "Be quietly brilliant at something", "Be famous for something kind", "Be quietly brilliant at something"),
            WyrQuestion("Win a big lottery", "Earn the same amount through your own work", "Win a big lottery", "Earn the same amount through your own work"),
            WyrQuestion("Live in a mansion in the city", "Live in a small house by the sea", "Live in a mansion in the city", "Live in a small house by the sea"),
            WyrQuestion("Have a million followers", "Have ten true friends", "Have a million followers", "Have ten true friends"),
            WyrQuestion("Own a little bookshop", "Own a little café", "Own a little bookshop", "Own a little café"),
            WyrQuestion("Never have to work again", "Do work you love forever", "Never have to work again", "Do work you love forever"),
        )),
        WyrGenre("everyday", "🏠", "Everyday life", listOf(
            WyrQuestion("Always be 10 minutes early", "Always be 10 minutes late", "সবসময় ১০ মিনিট আগে পৌঁছানো", "সবসময় ১০ মিনিট দেরিতে পৌঁছানো"),
            WyrQuestion("Live in a big city", "Live in a quiet village", "বড় শহরে থাকা", "শান্ত গ্রামে থাকা"),
            WyrQuestion("Have a pet cat", "Have a pet dog", "পোষা বিড়াল থাকা", "পোষা কুকুর থাকা"),
            WyrQuestion("Always be warm", "Always be cool", "সবসময় গরম থাকা", "সবসময় ঠান্ডা থাকা"),
            WyrQuestion("Never use a phone again", "Never use a computer again", "আর কখনো ফোন ব্যবহার না করা", "আর কখনো কম্পিউটার ব্যবহার না করা"),
            WyrQuestion("Wake up early every day", "Stay up late every night", "প্রতিদিন ভোরে ওঠা", "প্রতিরাতে দেরিতে ঘুমানো"),
            WyrQuestion("Have a garden full of flowers", "Have a library full of books", "ফুলে ভরা বাগান থাকা", "বইয়ে ভরা লাইব্রেরি থাকা"),
            WyrQuestion("Always tell the truth", "Always be kind", "সবসময় সত্য বলা", "সবসময় দয়ালু হওয়া"),
            WyrQuestion("Walk everywhere", "Cycle everywhere", "সব জায়গায় হেঁটে যাওয়া", "সব জায়গায় সাইকেলে যাওয়া"),
            WyrQuestion("Read a book every week", "Watch a film every week", "প্রতি সপ্তাহে বই পড়া", "প্রতি সপ্তাহে সিনেমা দেখা"),
        )),
    )

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion("What is my favourite food?", listOf("Biryani", "Khichuri", "Fish curry", "Noodles"), "আমার প্রিয় খাবার কোনটি?", listOf("বিরিয়ানি", "খিচুড়ি", "মাছের ঝোল", "নুডলস")),
        QuizQuestion("What is my dream place to visit?", listOf("Cox's Bazar", "Sajek", "Makkah", "Sylhet"), "আমি স্বপ্নে কোথায় যেতে চাই?", listOf("কক্সবাজার", "সাজেক", "মক্কা", "সিলেট")),
        QuizQuestion("What is my favourite drink?", listOf("Tea", "Coffee", "Mango juice", "Lemonade"), "আমার প্রিয় পানীয় কোনটি?", listOf("চা", "কফি", "আমের জুস", "লেমনেড")),
        QuizQuestion("What is my favourite time of day?", listOf("Morning", "Afternoon", "Evening", "Night"), "দিনের কোন সময়টা আমার প্রিয়?", listOf("সকাল", "দুপুর", "সন্ধ্যা", "রাত")),
        QuizQuestion("What is my favourite season?", listOf("Summer", "Monsoon", "Winter", "Spring"), "আমার প্রিয় ঋতু কোনটি?", listOf("গ্রীষ্ম", "বর্ষা", "শীত", "বসন্ত")),
        QuizQuestion("What is my favourite colour?", listOf("Green", "Blue", "Pink", "Gold"), "আমার প্রিয় রং কোনটি?", listOf("সবুজ", "নীল", "গোলাপি", "সোনালি")),
        QuizQuestion("What is my ideal holiday?", listOf("Beach", "Hills", "City", "Village"), "আমার আদর্শ ছুটি কেমন?", listOf("সমুদ্র সৈকত", "পাহাড়", "শহর", "গ্রাম")),
        QuizQuestion("What is my favourite fruit?", listOf("Mango", "Banana", "Litchi", "Jackfruit"), "আমার প্রিয় ফল কোনটি?", listOf("আম", "কলা", "লিচু", "কাঁঠাল")),
        QuizQuestion("What is my favourite animal?", listOf("Cat", "Dog", "Bird", "Rabbit"), "আমার প্রিয় প্রাণী কোনটি?", listOf("বিড়াল", "কুকুর", "পাখি", "খরগোশ")),
        QuizQuestion("What is my favourite kind of movie?", listOf("Comedy", "Drama", "Adventure", "Documentary"), "আমার প্রিয় সিনেমার ধরন কোনটি?", listOf("কমেডি", "নাটক", "অ্যাডভেঞ্চার", "তথ্যচিত্র")),
        QuizQuestion("What is my favourite sport?", listOf("Cricket", "Football", "Badminton", "Swimming"), "আমার প্রিয় খেলা কোনটি?", listOf("ক্রিকেট", "ফুটবল", "ব্যাডমিন্টন", "সাঁতার")),
        QuizQuestion("When am I happiest?", listOf("Eating good food", "Travelling", "Resting at home", "Being with family"), "আমি কখন সবচেয়ে খুশি থাকি?", listOf("ভালো খাবার খেলে", "ভ্রমণ করলে", "বাড়িতে বিশ্রাম নিলে", "পরিবারের সাথে থাকলে")),
        QuizQuestion("What is my favourite dessert?", listOf("Mishti", "Ice cream", "Cake", "Payesh"), "আমার প্রিয় মিষ্টান্ন কোনটি?", listOf("মিষ্টি", "আইসক্রিম", "কেক", "পায়েস")),
        QuizQuestion("What is my favourite way to relax?", listOf("Reading", "Sleeping", "Walking", "Listening to nasheed"), "আমি কীভাবে বিশ্রাম নিতে ভালোবাসি?", listOf("বই পড়া", "ঘুমানো", "হাঁটা", "নাশিদ শোনা")),
        QuizQuestion("What did I want to be as a child?", listOf("Doctor", "Teacher", "Pilot", "Engineer"), "ছোটবেলায় আমি কী হতে চেয়েছিলাম?", listOf("ডাক্তার", "শিক্ষক", "পাইলট", "ইঞ্জিনিয়ার")),
        QuizQuestion("What is my favourite Eid food?", listOf("Biryani", "Polao", "Kebab", "Semai"), "ঈদে আমার প্রিয় খাবার কোনটি?", listOf("বিরিয়ানি", "পোলাও", "কাবাব", "সেমাই")),
        QuizQuestion("What is my favourite weather?", listOf("Sunny", "Rainy", "Cool breeze", "Cloudy"), "আমার প্রিয় আবহাওয়া কেমন?", listOf("রোদেলা", "বৃষ্টি", "ঠান্ডা হাওয়া", "মেঘলা")),
        QuizQuestion("What is my favourite place at home?", listOf("Bedroom", "Kitchen", "Balcony", "Rooftop"), "বাড়িতে আমার প্রিয় জায়গা কোনটি?", listOf("শোবার ঘর", "রান্নাঘর", "বারান্দা", "ছাদ")),
        QuizQuestion("What is my favourite gift?", listOf("Book", "Flowers", "Clothes", "Something handmade"), "আমার প্রিয় উপহার কোনটি?", listOf("বই", "ফুল", "জামাকাপড়", "হাতে বানানো কিছু")),
        QuizQuestion("What is my biggest dream?", listOf("Visiting Makkah", "Travelling the world", "Building a house", "Helping the poor"), "আমার সবচেয়ে বড় স্বপ্ন কী?", listOf("মক্কা যাওয়া", "সারা বিশ্ব ঘোরা", "বাড়ি বানানো", "গরিবদের সাহায্য করা")),
    )

    /** Never Have I Ever prompts (English only in the source). */
    val nhiePrompts: List<String> = listOf("fallen asleep during a film I picked", "eaten straight from the fridge in the middle of the night", "pretended to like a gift", "Googled myself", "talked to a pet like it was a person", "laughed at a joke I did not understand", "walked into a glass door", "watched a whole season in one day", "faked a phone call to avoid someone", "forgotten someone's name seconds after hearing it", "sung in the shower loud enough for the neighbours to hear", "re-read your messages more than three times", "changed outfits twice before seeing you", "rehearsed what to say before calling you", "kept a ticket or memento from our first date", "watched ahead on a show we were watching together", "stolen the covers on purpose", "ordered takeaway after promising to cook", "missed a flight or a train", "cried at a cartoon as an adult")

    /** This or That pairs (English only in the source). */
    val totPairs: List<Pair<String, String>> = listOf(
        "Coffee" to "Tea",
        "Beach day" to "Mountain hike",
        "Book" to "Film",
        "Early morning" to "Late night",
        "City break" to "Countryside escape",
        "Cooking at home" to "Eating out",
        "Rainy day in" to "Sunny day out",
        "Cats" to "Dogs",
        "Sweet" to "Spicy",
        "Train journey" to "Road trip",
        "Winter" to "Summer",
        "Texting" to "Calling",
        "Photo album" to "Playlist",
        "Picnic" to "Restaurant",
        "Football match" to "Movie night",
        "Biryani" to "Pizza",
        "Reading before bed" to "Watching before bed",
        "Surprise gift" to "Gift you asked for",
        "Big celebration" to "Quiet evening",
        "Planning everything" to "Going with the flow",
    )

    /**
     * Seeded shuffle, ported exactly from docs/games (FNV-1a hash of the seed
     * text + mulberry32). Both phones compute the same order from the room
     * code, so round N shows the same prompt/pair on both phones — the web
     * pages use the identical functions with seeds "<room>-nhie" / "<room>-tot".
     */
    fun <T> seededShuffle(items: List<T>, seedText: String, take: Int): List<T> {
        var h = 2166136261L
        for (ch in seedText) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        var a = h.toInt()
        fun next(): Double {
            a = a + 0x6D2B79F5
            var t = (a xor (a ushr 15)) * (1 or a)
            t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
            return (t xor (t ushr 14)).toUInt().toDouble() / 4294967296.0
        }
        val arr = items.toMutableList()
        for (i in arr.size - 1 downTo 1) {
            val j = (next() * (i + 1)).toInt()
            val tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp
        }
        return arr.take(take)
    }
}
